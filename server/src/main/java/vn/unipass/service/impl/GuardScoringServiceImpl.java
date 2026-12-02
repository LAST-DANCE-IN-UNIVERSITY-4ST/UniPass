package vn.unipass.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.AiGuardProperties;
import vn.unipass.domain.guard.GuardModel;
import vn.unipass.dto.request.guard.GuardRowRequest;
import vn.unipass.dto.response.guard.GuardScoreRemoteResponse;
import vn.unipass.dto.response.guard.GuardScoreRemoteResponse.GuardScoreResult;
import vn.unipass.dto.response.guard.ScoringRunResponse;
import vn.unipass.entity.AiModelRegistry;
import vn.unipass.entity.FraudAlert;
import vn.unipass.entity.FraudAlertRide;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AiFeatureSnapshotJdbcRepository;
import vn.unipass.repository.AiModelRegistryRepository;
import vn.unipass.repository.FraudAlertRepository;
import vn.unipass.repository.FraudAlertRideRepository;
import vn.unipass.service.AiLabelService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.FraudFeatureBuilder;
import vn.unipass.service.GuardScoringClient;
import vn.unipass.service.GuardScoringService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.AlertSeverityCalculator;
import vn.unipass.service.calculator.AlertThresholdCalculator;
import vn.unipass.service.calculator.AlertTypeCalculator;

/**
 * One batch run: features from the one feature builder, scores from the AI service, alerts above the threshold (at most k, never twice for a
 * card that already has an open alert), evidence rides, feature snapshots, random samples below the threshold, and a best-effort pass of every
 * SHADOW version. Source: .vibe/UNI-97/SPECS.md Q7, Q8, Q9, Q16, Q27 (b), Q29 (a), Q35, Q36 (a); PLAN sections 1, 5.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class GuardScoringServiceImpl implements GuardScoringService {

    private static final int MAX_EVIDENCE_RIDES = 5;
    private static final List<String> OPEN_STATUSES = List.of("NEW", "UNDER_REVIEW");

    FraudFeatureBuilder featureBuilder;
    GuardScoringClient scoringClient;
    AiModelRegistryRepository registryRepository;
    FraudAlertRepository fraudAlertRepository;
    FraudAlertRideRepository fraudAlertRideRepository;
    AiFeatureSnapshotJdbcRepository snapshotRepository;
    AiLabelService aiLabelService;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    AiGuardProperties properties;
    JdbcTemplate jdbcTemplate;
    ObjectMapper objectMapper;
    Clock clock;

    // Scores every card active in the last 24 hours with the ACTIVE model and raises the alerts. Source: SPECS Q9, Q16, Q27 (b).
    @Override
    @Transactional
    public ScoringRunResponse run() {
        OffsetDateTime asOf = OffsetDateTime.now(clock);
        UUID actor = currentUserService.currentUserId();
        AiModelRegistry active = registryRepository.findByModelCodeAndStatus(GuardModel.CODE, GuardModel.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.AI_GUARD_NO_ACTIVE_MODEL));
        log.info("[GuardScoringService.run] asOf={} model={} by={}", asOf, active.getModelVersion(), actor);

        Map<UUID, Map<String, Double>> features = featureBuilder.build(asOf, null);
        int scored = features.size();
        if (scored == 0) {
            systemLogService.log("GuardScoringService", "run", "INFO", "no card active in the last 24 hours, nothing scored");
            return new ScoringRunResponse(active.getModelVersion(), 0, BigDecimal.ZERO, 0, 0, false);
        }
        List<GuardRowRequest> rows = features.entrySet().stream()
                .map(e -> new GuardRowRequest(e.getKey().toString(), e.getValue(), null, null)).toList();
        GuardScoreRemoteResponse response = scoringClient.score(active.getModelVersion(), active.getArtifactSha256(), rows);

        BigDecimal threshold = thresholdOf(active, scored);
        List<GuardScoreResult> above = response.results().stream()
                .filter(r -> BigDecimal.valueOf(r.score()).compareTo(threshold) >= 0)
                .sorted(Comparator.comparingDouble(GuardScoreResult::score).reversed())
                .toList();
        Set<UUID> alreadyOpen = openAlertCards(above);
        int alerts = 0;
        Set<UUID> alerted = new HashSet<>();
        for (GuardScoreResult result : above) {
            if (alerts >= properties.alertsPerRun()) {
                break;
            }
            UUID card = UUID.fromString(result.key());
            if (alreadyOpen.contains(card)) {
                continue;
            }
            raiseAlert(active, result, features.get(card), threshold, asOf, actor);
            alerted.add(card);
            alerts++;
        }

        List<UUID> samples = pickRandomSamples(response.results(), alerted, asOf);
        int created = aiLabelService.createPendingSamples(samples, actor);
        for (UUID card : samples) {
            Map<String, Object> vector = vectorOf(features.get(card), scoreOf(response, card), asOf, threshold);
            snapshotRepository.insert(asOf.atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDate(),
                    "FARE_MEDIUM", card.toString(), json(vector), active.getModelId(), actor);
        }
        boolean shadow = scoreShadows(rows, features, asOf, actor);
        systemLogService.log("GuardScoringService", "run", "INFO", "model " + active.getModelVersion() + " scored " + scored
                + " cards, threshold " + threshold + ", " + alerts + " alerts, " + created + " random samples");
        return new ScoringRunResponse(active.getModelVersion(), scored, threshold, alerts, created, shadow);
    }

    // PERCENTILE: tau = 1 - k / N per run (SPECS Q27 b). PROBABILITY: the threshold saved with the model at training.
    private BigDecimal thresholdOf(AiModelRegistry model, int scored) {
        if (GuardModel.PERCENTILE.equals(model.getScoreType())) {
            return AlertThresholdCalculator.tau(properties.alertsPerRun(), scored);
        }
        if (model.getThreshold() == null) {
            throw new AppException(ErrorCode.AI_MODEL_UNAVAILABLE);
        }
        return model.getThreshold();
    }

    // Cards in the list that already have an alert still being worked (NEW or UNDER_REVIEW), so a second run does not repeat it.
    private Set<UUID> openAlertCards(List<GuardScoreResult> above) {
        List<UUID> cards = above.stream().map(r -> UUID.fromString(r.key())).toList();
        if (cards.isEmpty()) {
            return Set.of();
        }
        Set<UUID> open = new HashSet<>();
        fraudAlertRepository.findByFareMediumIdInAndStatusIn(cards, OPEN_STATUSES).forEach(a -> open.add(a.getFareMediumId()));
        return open;
    }

    // Writes the alert (severity from Q8, type from the strongest reason), its evidence rides and the snapshot of its features.
    private void raiseAlert(AiModelRegistry model, GuardScoreResult result, Map<String, Double> features, BigDecimal threshold,
            OffsetDateTime asOf, UUID actor) {
        UUID card = UUID.fromString(result.key());
        BigDecimal score = BigDecimal.valueOf(result.score()).setScale(5, RoundingMode.HALF_UP);
        String severity = AlertSeverityCalculator.severity(BigDecimal.valueOf(result.score()), threshold, properties.highScore())
                .orElse(AlertSeverityCalculator.MEDIUM);
        Map<String, Object> explanation = new LinkedHashMap<>();
        explanation.put("modelVersion", model.getModelVersion());
        explanation.put("scoreType", model.getScoreType());
        explanation.put("score", score);
        explanation.put("rawScore", result.rawScore());
        explanation.put("threshold", threshold);
        explanation.put("asOf", asOf.toString());
        explanation.put("reasons", result.reasons());
        explanation.put("features", features);
        FraudAlert alert = fraudAlertRepository.save(FraudAlert.builder()
                .modelId(model.getModelId())
                .alertType(AlertTypeCalculator.alertType(result.reasons()))
                .severity(severity)
                .riskScore(score)
                .fareMediumId(card)
                .transitAccountId(accountOf(card))
                .explanation(json(explanation))
                .status("NEW")
                .createdBy(actor)
                .updatedBy(actor)
                .build());
        writeEvidenceRides(alert.getFraudAlertId(), card, asOf, actor);
        snapshotRepository.insert(asOf.atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDate(), "FARE_MEDIUM", card.toString(),
                json(vectorOf(features, result.score(), asOf, threshold)), model.getModelId(), actor);
    }

    // The newest rides of the card in the window are the evidence (the first one PRIMARY). Source: docs/database/10-ai.md §4.4.
    private void writeEvidenceRides(UUID alertId, UUID card, OffsetDateTime asOf, UUID actor) {
        List<Map<String, Object>> rides = jdbcTemplate.queryForList(
                "select RideId, BusinessDate from tblRide where FareMediumId = ? and BoardedAt >= ? and BoardedAt <= ? "
                        + "order by BoardedAt desc limit " + MAX_EVIDENCE_RIDES, card, asOf.minusHours(24), asOf);
        boolean first = true;
        for (Map<String, Object> ride : rides) {
            fraudAlertRideRepository.save(FraudAlertRide.builder()
                    .fraudAlertId(alertId)
                    .rideId(((Number) ride.get("RideId")).longValue())
                    .rideBusinessDate(((java.sql.Date) ride.get("BusinessDate")).toLocalDate())
                    .roleInAlert(first ? "PRIMARY" : "EVIDENCE")
                    .createdBy(actor)
                    .updatedBy(actor)
                    .build());
            first = false;
        }
    }

    // The account behind a card, null for an anonymous ticket (tblFareMedium.TransitAccountId may be null).
    private UUID accountOf(UUID card) {
        List<UUID> accounts = jdbcTemplate.query("select TransitAccountId from tblFareMedium where FareMediumId = ?",
                (rs, n) -> rs.getObject(1, UUID.class), card);
        return accounts.isEmpty() ? null : accounts.get(0);
    }

    // Up to the configured number of random cards below the threshold, repeatable for the same moment. Source: SPECS Q35.
    private List<UUID> pickRandomSamples(List<GuardScoreResult> results, Set<UUID> alerted, OffsetDateTime asOf) {
        List<UUID> candidates = new ArrayList<>(results.stream().map(r -> UUID.fromString(r.key())).filter(c -> !alerted.contains(c))
                .sorted(Comparator.comparing(UUID::toString)).toList());
        Collections.shuffle(candidates, new Random(asOf.toEpochSecond()));
        return candidates.stream().limit(properties.randomSamplesPerRun()).toList();
    }

    // Scores the same rows with every SHADOW version and keeps the top-k as snapshots; a failure is logged and never stops the run.
    private boolean scoreShadows(List<GuardRowRequest> rows, Map<UUID, Map<String, Double>> features, OffsetDateTime asOf, UUID actor) {
        boolean any = false;
        for (AiModelRegistry shadow : registryRepository.findByModelCodeAndStatusOrderByModelIdAsc(GuardModel.CODE, GuardModel.SHADOW)) {
            try {
                GuardScoreRemoteResponse response = scoringClient.score(shadow.getModelVersion(), shadow.getArtifactSha256(), rows);
                response.results().stream().sorted(Comparator.comparingDouble(GuardScoreResult::score).reversed())
                        .limit(properties.alertsPerRun()).forEach(r -> snapshotRepository.insert(
                                asOf.atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDate(), "FARE_MEDIUM", r.key(),
                                json(vectorOf(features.get(UUID.fromString(r.key())), r.score(), asOf, null)), shadow.getModelId(), actor));
                any = true;
            } catch (AppException e) {
                systemLogService.log("GuardScoringService", "scoreShadows", "ERROR",
                        "shadow " + shadow.getModelVersion() + " failed: " + e.getErrorCode());
            }
        }
        return any;
    }

    private static double scoreOf(GuardScoreRemoteResponse response, UUID card) {
        return response.results().stream().filter(r -> r.key().equals(card.toString())).mapToDouble(GuardScoreResult::score).findFirst().orElse(0);
    }

    private static Map<String, Object> vectorOf(Map<String, Double> features, double score, OffsetDateTime asOf, BigDecimal threshold) {
        Map<String, Object> vector = new HashMap<>();
        vector.put("features", features);
        vector.put("score", score);
        vector.put("asOf", asOf.toString());
        vector.put("threshold", threshold);
        return vector;
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new AppException(ErrorCode.AI_SCORER_UNAVAILABLE);
        }
    }
}
