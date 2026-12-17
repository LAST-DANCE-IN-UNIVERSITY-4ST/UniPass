package vn.unipass.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.AiGuardProperties;
import vn.unipass.domain.guard.CardVelocityHit;
import vn.unipass.domain.guard.GuardModel;
import vn.unipass.entity.AiModelRegistry;
import vn.unipass.entity.Organization;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AiModelRegistryRepository;
import vn.unipass.repository.FraudAlertRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.service.CardVelocityService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.AlertScopeCalculator;
import vn.unipass.service.calculator.AlertSeverityCalculator;
import vn.unipass.service.calculator.CardVelocityCalculator;

/**
 * Card rule for refused taps without a route. The alert is VELOCITY for the REGULATOR, with the registry row CARD_VELOCITY_RULE, RiskScore 1.00000
 * and MEDIUM (demo values), and has no evidence ride because a refused tap opens no ride. Source: SPECS Q56, Q60, Q67, Q69, Q73; PLAN D19, D20.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CardVelocityServiceImpl implements CardVelocityService {

    private static final List<String> OPEN_STATUSES = List.of("NEW", "UNDER_REVIEW");
    private static final String ALERT_TYPE = "VELOCITY";

    JdbcTemplate jdbcTemplate;
    AiModelRegistryRepository registryRepository;
    OrganizationRepository organizationRepository;
    FraudAlertRepository fraudAlertRepository;
    FraudAlertWriter alertWriter;
    SystemLogService systemLogService;
    AiGuardProperties properties;
    ObjectMapper objectMapper;

    // Each card whose refused taps with RouteId NULL reach the short or the long rule gets one alert, unless one of its VELOCITY alerts is open.
    @Override
    @Transactional
    public Result run(OffsetDateTime asOf, UUID actor) {
        log.info("[CardVelocityService.run] asOf={} by={}", asOf, actor);
        AiModelRegistry rule = registryRepository.findByModelCodeOrderByModelIdDesc(GuardModel.CARD_VELOCITY_RULE_CODE).stream().findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.AI_MODEL_UNAVAILABLE));
        Integer regulator = organizationRepository.findFirstByOrganizationTypeOrderByOrganizationId(AlertScopeCalculator.REGULATOR)
                .map(Organization::getOrganizationId).orElse(null);
        Map<UUID, List<OffsetDateTime>> refused = loadRefusedWithoutRoute(asOf.minusHours(24), asOf);
        List<UUID> cardsWithOpenAlert = fraudAlertRepository.findByFareMediumIdInAndStatusIn(refused.keySet(), OPEN_STATUSES).stream()
                .filter(a -> ALERT_TYPE.equals(a.getAlertType())).map(a -> a.getFareMediumId()).toList();
        int alerts = 0;
        for (Map.Entry<UUID, List<OffsetDateTime>> entry : refused.entrySet()) {
            Optional<CardVelocityHit> hit = CardVelocityCalculator.firstBreach(entry.getValue(), properties.cardRuleFailShort(),
                    properties.cardRuleShortMinutes(), properties.cardRuleFailLong(), properties.cardRuleLongMinutes());
            if (hit.isEmpty() || cardsWithOpenAlert.contains(entry.getKey())) {
                continue;
            }
            alertWriter.save(new FraudAlertWriter.NewAlert(rule.getModelId(), ALERT_TYPE, AlertSeverityCalculator.MEDIUM,
                    new BigDecimal("1.00000"), entry.getKey(), json(explanation(rule, hit.get(), asOf)), null, regulator), List.of(), actor);
            alerts++;
        }
        systemLogService.log("CardVelocityService", "run", "INFO", "checked " + refused.size() + " cards, " + alerts + " alerts");
        return new Result(refused.size(), alerts, rule.getModelVersion());
    }

    // Why the rule fired: how many refused taps in how many minutes, and from when.
    private Map<String, Object> explanation(AiModelRegistry rule, CardVelocityHit hit, OffsetDateTime asOf) {
        Map<String, Object> explanation = new LinkedHashMap<>();
        explanation.put("rule", rule.getModelCode());
        explanation.put("ruleVersion", rule.getModelVersion());
        explanation.put("asOf", asOf.toString());
        explanation.put("refusedTaps", hit.refusedCount());
        explanation.put("windowMinutes", hit.windowMinutes());
        explanation.put("firstAt", hit.firstAt().toString());
        explanation.put("lastAt", hit.lastAt().toString());
        return explanation;
    }

    // Refused taps with no route, per card, oldest first. Source: SPECS Q56, Q67; docs 07 §4.2b.
    private Map<UUID, List<OffsetDateTime>> loadRefusedWithoutRoute(OffsetDateTime from, OffsetDateTime to) {
        Map<UUID, List<OffsetDateTime>> result = new HashMap<>();
        jdbcTemplate.query("select a.FareMediumId, a.AttemptedAt from tblTapAttempt a "
                + "where a.FareMediumId is not null and a.RouteId is null and a.AttemptedAt >= ? and a.AttemptedAt <= ? order by a.AttemptedAt",
                rs -> {
                    result.computeIfAbsent(rs.getObject("FareMediumId", UUID.class), key -> new ArrayList<>())
                            .add(rs.getObject("AttemptedAt", OffsetDateTime.class));
                }, from, to);
        return result;
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new AppException(ErrorCode.AI_SCORER_UNAVAILABLE);
        }
    }
}
