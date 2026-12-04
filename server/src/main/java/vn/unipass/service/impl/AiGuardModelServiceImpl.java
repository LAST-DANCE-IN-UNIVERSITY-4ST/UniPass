package vn.unipass.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.AiGuardProperties;
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.domain.guard.GuardModel;
import vn.unipass.domain.guard.QualityGateInput;
import vn.unipass.domain.guard.QualityGateResult;
import vn.unipass.dto.request.guard.GuardConfigRequest;
import vn.unipass.dto.request.guard.GuardRowRequest;
import vn.unipass.dto.response.guard.AiGuardModelResponse;
import vn.unipass.dto.response.guard.RetrainSuggestionResponse;
import vn.unipass.dto.response.guard.DataSummaryResponse;
import vn.unipass.dto.response.guard.GateCheckResponse;
import vn.unipass.entity.AiLabel;
import vn.unipass.entity.AiModelRegistry;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.AiGuardModelMapper;
import vn.unipass.repository.AiFeatureSnapshotJdbcRepository;
import vn.unipass.repository.AiLabelRepository;
import vn.unipass.repository.AiModelRegistryRepository;
import vn.unipass.service.AiGuardModelService;
import vn.unipass.service.AiLabelService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.FraudFeatureBuilder;
import vn.unipass.service.GuardScoringClient;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.QualityGateCalculator;

/**
 * Train, retrain, promote and rollback of AI Guard versions. The registry (not the AI service) decides which version is ACTIVE or SHADOW and
 * who trained and approved it. Source: .vibe/UNI-97/SPECS.md Q9, Q13 (c), Q14 (a), Q33 (a), Q37 (b), Q39 (a), D4, D7; docs/database/10-ai.md §4.1.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AiGuardModelServiceImpl implements AiGuardModelService {

    private static final long SEED = 42;
    private static final int MIN_ROWS = 10;

    AiModelRegistryRepository registryRepository;
    AiLabelRepository aiLabelRepository;
    AiFeatureSnapshotJdbcRepository snapshotRepository;
    AiLabelService aiLabelService;
    FraudFeatureBuilder featureBuilder;
    GuardScoringClient scoringClient;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    AiGuardModelMapper modelMapper;
    AiGuardProperties properties;
    JdbcTemplate jdbcTemplate;
    ObjectMapper objectMapper;
    Clock clock;

    // Newest first. Source: docs/database/10-ai.md §4.1.
    @Override
    @Transactional(readOnly = true)
    public List<AiGuardModelResponse> listModels(GuardMode mode) {
        log.info("[AiGuardModelService.listModels] listing versions of {}", mode);
        List<String> codes = mode == null ? List.of(GuardModel.BUS_CODE, GuardModel.METRO_CODE, GuardModel.CODE) : List.of(GuardModel.codeOf(mode));
        return codes.stream().flatMap(code -> registryRepository.findByModelCodeOrderByModelIdDesc(code).stream())
                .sorted(Comparator.comparing(AiModelRegistry::getModelId).reversed()).map(modelMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AiGuardModelResponse getModel(int modelId) {
        return modelMapper.toResponse(find(modelId));
    }

    // Trains with the labels that exist, saves the new version as SHADOW and records who trained it. Source: SPECS Q13 (c), Q14 (a), Q33 (a).
    @Override
    @Transactional
    public AiGuardModelResponse train(GuardMode mode, String algorithm) {
        UUID trainer = currentUserService.currentUserId();
        log.info("[AiGuardModelService.train] mode={} algorithm={} by={}", mode, algorithm, trainer);
        List<GuardRowRequest> rows = trainingRows(mode);
        Map<String, Object> card = scoringClient.train(algorithm, rows, config(mode), SEED);
        AiModelRegistry saved = saveShadow(GuardModel.codeOf(mode), card, "TRAIN", null, trainer);
        systemLogService.log("AiGuardModelService", "train", "INFO",
                "trained " + saved.getModelVersion() + " (" + mode + ", " + algorithm + ") on " + rows.size() + " labelled cards by " + trainer);
        return modelMapper.toResponse(saved);
    }

    // Same algorithm and config as the parent, the labels that exist now, and metrics against the parent on the same test part. Source: SPECS Q14 (a).
    @Override
    @Transactional
    public AiGuardModelResponse retrain(int parentModelId) {
        UUID trainer = currentUserService.currentUserId();
        AiModelRegistry parent = find(parentModelId);
        GuardMode mode = modeOf(parent);
        log.info("[AiGuardModelService.retrain] parent={} mode={} by={}", parent.getModelVersion(), mode, trainer);
        List<GuardRowRequest> rows = trainingRows(mode);
        Map<String, Object> card = scoringClient.retrain(parent.getModelVersion(), rows, SEED);
        AiModelRegistry saved = saveShadow(parent.getModelCode(), card, "RETRAIN", parent.getModelId(), trainer);
        systemLogService.log("AiGuardModelService", "retrain", "INFO",
                "retrained " + saved.getModelVersion() + " from " + parent.getModelVersion() + " by " + trainer);
        return modelMapper.toResponse(saved);
    }

    // QG6 first (same person), then QG1 to QG5; the old ACTIVE is retired before the new one is activated (one ACTIVE per code). Source: SPECS Q9, Q39 (a), D4.
    @Override
    @Transactional
    public AiGuardModelResponse promote(int modelId) {
        UUID approver = currentUserService.currentUserId();
        AiModelRegistry model = find(modelId);
        log.info("[AiGuardModelService.promote] model={} by={}", model.getModelVersion(), approver);
        if (!GuardModel.SHADOW.equals(model.getStatus())) {
            throw new AppException(ErrorCode.AI_MODEL_NOT_SHADOW);
        }
        if (approver.equals(model.getTrainedBy())) {
            systemLogService.log("AiGuardModelService", "promote", "WARN", approver + " tried to promote the version they trained: " + model.getModelVersion());
            throw new AppException(ErrorCode.AI_MODEL_SAME_PERSON);
        }
        AiModelRegistry current = registryRepository.findByModelCodeAndStatus(model.getModelCode(), GuardModel.ACTIVE).orElse(null);
        QualityGateResult gates = QualityGateCalculator.evaluate(gateInput(model, current, approver), properties.recallMin(),
                properties.precisionAtKMin(), properties.groupRatioMax(), properties.shadowMinDays());
        if (!gates.passed()) {
            systemLogService.log("AiGuardModelService", "promote", "WARN", "gates failed for " + model.getModelVersion() + ": " + gates.failedGates());
            throw new AppException(ErrorCode.AI_MODEL_GATE_FAILED, "Chưa đạt cổng chất lượng: " + String.join(", ", gates.failedGates()),
                    gates.failedGates());
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (current != null) {
            retire(current, now, approver);
        }
        activate(model, now, approver);
        retireLegacyWhenBothModesActive(now, approver);
        systemLogService.log("AiGuardModelService", "promote", "INFO", model.getModelVersion() + " is ACTIVE, approved by " + approver
                + (current == null ? "" : ", " + current.getModelVersion() + " retired"));
        return modelMapper.toResponse(model);
    }

    // Passes the AI service's progress through to the screen while Train or Retrain runs.
    @Override
    public Map<String, Object> trainProgress() {
        return scoringClient.trainProgress();
    }

    // Preview of QG1 to QG6 for the caller, so the approver sees what holds before pressing Promote. Source: SPECS Q9, Q39 (a), D4, D17.
    @Override
    @Transactional(readOnly = true)
    public List<GateCheckResponse> gates(int modelId) {
        UUID viewer = currentUserService.currentUserId();
        AiModelRegistry model = find(modelId);
        AiModelRegistry current = registryRepository.findByModelCodeAndStatus(model.getModelCode(), GuardModel.ACTIVE).orElse(null);
        QualityGateInput input = gateInput(model, current, viewer);
        List<String> failed = QualityGateCalculator.evaluate(input, properties.recallMin(), properties.precisionAtKMin(),
                properties.groupRatioMax(), properties.shadowMinDays()).failedGates();
        boolean first = input.f2Active() == null;
        List<GateCheckResponse> rows = new ArrayList<>();
        rows.add(new GateCheckResponse("QG1", "F2 không thấp hơn model đang chạy", !failed.contains("QG1"),
                fmt(input.f2New()), first ? "bỏ qua (chưa có model đang chạy)" : "≥ " + fmt(input.f2Active())));
        rows.add(new GateCheckResponse("QG2", "Recall", !failed.contains("QG2"), fmt(input.recall()), "≥ " + properties.recallMin()));
        rows.add(new GateCheckResponse("QG3", "Precision@k", !failed.contains("QG3"), fmt(input.precisionAtK()), "≥ " + properties.precisionAtKMin()));
        rows.add(new GateCheckResponse("QG4", "Chênh lệch tỷ lệ cảnh báo giữa các nhóm", !failed.contains("QG4"),
                input.groupRatio() == null ? "chỉ một nhóm" : fmt(input.groupRatio()),
                input.groupRatio() == null ? "bỏ qua" : "≤ " + properties.groupRatioMax()));
        rows.add(new GateCheckResponse("QG5", "Số ngày chạy song song (shadow), không lỗi", !failed.contains("QG5"),
                input.shadowDays() + " ngày" + (input.shadowHadErrors() ? ", có lỗi" : ""),
                first ? "bỏ qua số ngày (phiên bản đầu)" : "≥ " + properties.shadowMinDays() + " ngày"));
        rows.add(new GateCheckResponse("QG6", "Người duyệt khác người huấn luyện", !failed.contains("QG6"),
                failed.contains("QG6") ? "bạn là người huấn luyện" : "khác người", "khác người"));
        return rows;
    }

    // Counts of the labelled cards the next Train would learn from. Source: SPECS Q33 (a).
    @Override
    @Transactional(readOnly = true)
    public DataSummaryResponse dataSummary(GuardMode mode) {
        short modeId = mode.modeId();
        long fraud = aiLabelRepository.countByLabelSourceAndModeIdAndLabel("SIMULATED", modeId, (short) 1);
        long normal = aiLabelRepository.countByLabelSourceAndModeIdAndLabel("SIMULATED", modeId, (short) 0);
        long staff = aiLabelRepository.countByLabelSourceAndModeIdAndLabel("ALERT_REVIEW", modeId, (short) 0)
                + aiLabelRepository.countByLabelSourceAndModeIdAndLabel("ALERT_REVIEW", modeId, (short) 1)
                + aiLabelRepository.countByLabelSourceAndModeIdAndLabel("RANDOM_SAMPLE", modeId, (short) 0)
                + aiLabelRepository.countByLabelSourceAndModeIdAndLabel("RANDOM_SAMPLE", modeId, (short) 1);
        return new DataSummaryResponse(normal, fraud, staff);
    }

    private static String fmt(Double value) {
        return value == null ? "—" : String.format(java.util.Locale.ROOT, "%.3f", value);
    }

    // The old ACTIVE becomes RETIRED, the chosen RETIRED becomes ACTIVE. Source: docs/database/10-ai.md §7.1 (rollback); PLAN D7.
    @Override
    @Transactional
    public AiGuardModelResponse rollback(int modelId) {
        UUID approver = currentUserService.currentUserId();
        AiModelRegistry model = find(modelId);
        log.info("[AiGuardModelService.rollback] model={} by={}", model.getModelVersion(), approver);
        if (!GuardModel.RETIRED.equals(model.getStatus())) {
            throw new AppException(ErrorCode.AI_MODEL_NOT_RETIRED);
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        registryRepository.findByModelCodeAndStatus(model.getModelCode(), GuardModel.ACTIVE).ifPresent(current -> retire(current, now, approver));
        model.setRetiredAt(null);
        activate(model, now, approver);
        systemLogService.log("AiGuardModelService", "rollback", "INFO", model.getModelVersion() + " is ACTIVE again, by " + approver);
        return modelMapper.toResponse(model);
    }

    // At least M staff labels since the newest version was trained; a suggestion for the screen. Source: SPECS Q9 (M), Q14 (a).
    @Override
    @Transactional(readOnly = true)
    public RetrainSuggestionResponse retrainSuggestion(GuardMode mode) {
        OffsetDateTime since = registryRepository.findByModelCodeOrderByModelIdDesc(GuardModel.codeOf(mode)).stream().findFirst()
                .map(AiModelRegistry::getCreatedAt).orElse(OffsetDateTime.of(2000, 1, 1, 0, 0, 0, 0, java.time.ZoneOffset.UTC));
        long labels = aiLabelService.countStaffLabelsSince(mode, since);
        return new RetrainSuggestionResponse(labels, properties.minNewLabels(), labels >= properties.minNewLabels());
    }

    // A version of a Guard model code (BUS, METRO, or the old FRAUD_GUARD); the two rule rows are not versions to train or promote.
    private AiModelRegistry find(int modelId) {
        return registryRepository.findById(modelId)
                .filter(m -> GuardModel.CODE.equals(m.getModelCode()) || GuardModel.modeOfCode(m.getModelCode()).isPresent())
                .orElseThrow(() -> new AppException(ErrorCode.AI_MODEL_NOT_FOUND));
    }

    // The mode of a version; the old FRAUD_GUARD has none and cannot be retrained (SPECS Q63, Q70).
    private static GuardMode modeOf(AiModelRegistry model) {
        return GuardModel.modeOfCode(model.getModelCode()).orElseThrow(() -> new AppException(ErrorCode.AI_GUARD_MODE_INVALID));
    }

    // k and speed ceiling of the mode, so each model is judged against its own team's numbers. Source: SPECS Q57, Q71, Q32.
    private GuardConfigRequest config(GuardMode mode) {
        int ceiling = mode == GuardMode.METRO ? properties.metroCeilingKmh() : properties.busCeilingKmh();
        return new GuardConfigRequest(properties.alertsPerRun(mode), properties.costFn(), properties.costFp(), ceiling,
                properties.duplicateTapSeconds());
    }

    // The old FRAUD_GUARD becomes RETIRED once both mode models are ACTIVE (done in promote, PLAN D22). Source: SPECS Q63.
    private void retireLegacyWhenBothModesActive(OffsetDateTime now, UUID approver) {
        boolean both = registryRepository.findByModelCodeAndStatus(GuardModel.BUS_CODE, GuardModel.ACTIVE).isPresent()
                && registryRepository.findByModelCodeAndStatus(GuardModel.METRO_CODE, GuardModel.ACTIVE).isPresent();
        if (both) {
            registryRepository.findByModelCodeAndStatus(GuardModel.CODE, GuardModel.ACTIVE).ifPresent(legacy -> {
                retire(legacy, now, approver);
                systemLogService.log("AiGuardModelService", "promote", "INFO", "old FRAUD_GUARD " + legacy.getModelVersion() + " retired");
            });
        }
    }

    // Writes the version as SHADOW with its trainer, hash, score type and, for a probability score, the cheapest threshold. Source: SPECS Q33 (a).
    private AiModelRegistry saveShadow(String modelCode, Map<String, Object> card, String trainType, Integer parentModelId, UUID trainer) {
        String versionId = String.valueOf(card.get("versionId"));
        String algorithm = String.valueOf(card.get("algorithm"));
        String scoreType = String.valueOf(card.get("scoreType"));
        BigDecimal threshold = null;
        if (GuardModel.PROBABILITY.equals(scoreType)) {
            threshold = BigDecimal.valueOf(number(metrics(card).get("tauStar"))).setScale(6, RoundingMode.HALF_UP)
                    .max(BigDecimal.ZERO).min(BigDecimal.ONE);
        }
        return registryRepository.save(AiModelRegistry.builder()
                .modelId((int) registryRepository.nextModelId())
                .modelCode(modelCode)
                .modelVersion(versionId)
                .modelPurpose(GuardModel.PURPOSE)
                .algorithm(algorithm)
                .artifactUri("models/guard/versions/" + versionId + "/model.joblib")
                .metrics(json(card))
                .status(GuardModel.SHADOW)
                .trainType(trainType)
                .parentModelId(parentModelId)
                .trainedBy(trainer)
                .artifactSha256(String.valueOf(card.get("artifactSha256")))
                .scoreType(scoreType)
                .threshold(threshold)
                .createdBy(trainer)
                .updatedBy(trainer)
                .build());
    }

    // The numbers a promotion is judged on, read from the metrics cards of the model and of the current ACTIVE one. Source: QualityGateInput.
    private QualityGateInput gateInput(AiModelRegistry model, AiModelRegistry current, UUID approver) {
        Map<String, Object> metrics = metrics(cardOf(model));
        Double f2Active = current == null ? null : number(metrics(cardOf(current)).get("f2"));
        Object ratio = metrics.get("groupRatio");
        int shadowDays = snapshotRepository.distinctDaysScoredBy(model.getModelId());
        Integer errors = jdbcTemplate.queryForObject(
                "select count(*) from tblSystemLog where ServiceName = 'GuardScoringService' and MethodName = 'scoreShadows' "
                        + "and LogLevel = 'ERROR' and Message like ?", Integer.class, "shadow " + model.getModelVersion() + " failed%");
        return new QualityGateInput(number(metrics.get("f2")), f2Active, number(metrics.get("recall")), number(metrics.get("precisionAtK")),
                ratio == null ? null : number(ratio), shadowDays, errors != null && errors > 0, model.getTrainedBy(), approver);
    }

    private void retire(AiModelRegistry model, OffsetDateTime now, UUID actor) {
        model.setStatus(GuardModel.RETIRED);
        model.setRetiredAt(now);
        model.setUpdatedBy(actor);
        registryRepository.saveAndFlush(model);
    }

    private void activate(AiModelRegistry model, OffsetDateTime now, UUID approver) {
        model.setStatus(GuardModel.ACTIVE);
        model.setActivatedAt(now);
        model.setApprovedBy(approver);
        model.setApprovedAt(now);
        model.setUpdatedBy(approver);
        registryRepository.saveAndFlush(model);
    }

    // Labelled cards as rows: simulated cards get features from the one feature builder, staff-labelled cards use the features stored when they were scored.
    private List<GuardRowRequest> trainingRows(GuardMode mode) {
        List<AiLabel> labels = aiLabelRepository.findByModeIdAndLabelIsNotNullOrderByLabelIdAsc(mode.modeId());
        List<AiLabel> simulated = labels.stream().filter(l -> "SIMULATED".equals(l.getLabelSource())).toList();
        Map<String, GuardRowRequest> byCard = new LinkedHashMap<>();
        if (!simulated.isEmpty()) {
            OffsetDateTime asOf = simulated.stream().map(AiLabel::getCreatedAt).max(Comparator.naturalOrder()).orElseThrow();
            List<UUID> cards = simulated.stream().map(l -> UUID.fromString(l.getSubjectId())).toList();
            Map<UUID, Map<String, Double>> features = featureBuilder.build(asOf, mode, cards);
            Map<UUID, String> groups = groupsOf(cards);
            for (AiLabel label : simulated) {
                Map<String, Double> vector = features.get(UUID.fromString(label.getSubjectId()));
                if (vector != null) {
                    byCard.put(label.getSubjectId(), new GuardRowRequest(label.getSubjectId(), vector, (int) label.getLabel(),
                            groups.getOrDefault(UUID.fromString(label.getSubjectId()), "NONE")));
                }
            }
        }
        for (AiLabel label : labels) {
            if ("SIMULATED".equals(label.getLabelSource())) {
                continue;
            }
            snapshotRepository.latestFeatureVector(label.getSubjectId(), GuardModel.codeOf(mode)).ifPresent(vectorJson -> {
                Map<String, Double> vector = featuresFrom(vectorJson);
                if (!vector.isEmpty()) {
                    byCard.put(label.getSubjectId(), new GuardRowRequest(label.getSubjectId(), vector, (int) label.getLabel(),
                            groupsOf(List.of(UUID.fromString(label.getSubjectId()))).getOrDefault(UUID.fromString(label.getSubjectId()), "NONE")));
                }
            });
        }
        if (byCard.size() < MIN_ROWS) {
            throw new AppException(ErrorCode.AI_GUARD_NO_TRAINING_DATA);
        }
        return new ArrayList<>(byCard.values());
    }

    // CoverageType of the latest ride of each card, used only for the group ratio gate (QG4); NONE when a card has no ride.
    private Map<UUID, String> groupsOf(List<UUID> cards) {
        Map<UUID, String> result = new HashMap<>();
        if (cards.isEmpty()) {
            return result;
        }
        String ids = String.join(",", cards.stream().map(c -> "'" + c + "'").toList());
        jdbcTemplate.query("select distinct on (FareMediumId) FareMediumId, CoverageType from tblRide where FareMediumId in (" + ids
                + ") order by FareMediumId, BoardedAt desc", rs -> {
                    result.put(rs.getObject("FareMediumId", UUID.class), rs.getString("CoverageType"));
                });
        return result;
    }

    private Map<String, Double> featuresFrom(String vectorJson) {
        try {
            Map<String, Object> vector = objectMapper.readValue(vectorJson, new TypeReference<Map<String, Object>>() { });
            Object features = vector.get("features");
            if (!(features instanceof Map<?, ?> map)) {
                return Map.of();
            }
            Map<String, Double> result = new LinkedHashMap<>();
            map.forEach((k, v) -> result.put(String.valueOf(k), v == null ? null : ((Number) v).doubleValue()));
            return result;
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }

    private Map<String, Object> cardOf(AiModelRegistry model) {
        try {
            return objectMapper.readValue(model.getMetrics(), new TypeReference<Map<String, Object>>() { });
        } catch (JsonProcessingException e) {
            throw new AppException(ErrorCode.AI_MODEL_UNAVAILABLE);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> metrics(Map<String, Object> card) {
        Object metrics = card.get("metrics");
        return metrics instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private static Double number(Object value) {
        return value == null ? null : ((Number) value).doubleValue();
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new AppException(ErrorCode.AI_MODEL_UNAVAILABLE);
        }
    }
}
