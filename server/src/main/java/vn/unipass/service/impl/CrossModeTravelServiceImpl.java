package vn.unipass.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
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
import vn.unipass.domain.guard.CrossModeHit;
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.domain.guard.GuardModel;
import vn.unipass.domain.guard.GuardStopPoint;
import vn.unipass.domain.guard.GuardTapPoint;
import vn.unipass.entity.AiModelRegistry;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AiModelRegistryRepository;
import vn.unipass.repository.FraudAlertRepository;
import vn.unipass.service.CrossModeTravelService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.AlertSeverityCalculator;
import vn.unipass.service.calculator.CrossModeTravelCalculator;

/**
 * Cross-mode impossible travel rule. The alert goes to the operator of the second tap (the PRIMARY operator of its route on that day), with
 * the registry row IMPOSSIBLE_TRAVEL_RULE, RiskScore 1.00000 and MEDIUM (demo values). Source: SPECS Q55, Q61, Q69; PLAN D19, D20.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CrossModeTravelServiceImpl implements CrossModeTravelService {

    private static final List<String> OPEN_STATUSES = List.of("NEW", "UNDER_REVIEW");
    private static final String ALERT_TYPE = "IMPOSSIBLE_TRAVEL";

    JdbcTemplate jdbcTemplate;
    AiModelRegistryRepository registryRepository;
    FraudAlertRepository fraudAlertRepository;
    FraudAlertWriter alertWriter;
    SystemLogService systemLogService;
    AiGuardProperties properties;
    ObjectMapper objectMapper;

    // Pairs of consecutive taps on two modes whose speed is above the ceiling become one alert per card, unless the card already has one open.
    @Override
    @Transactional
    public Result run(OffsetDateTime asOf, UUID actor) {
        log.info("[CrossModeTravelService.run] asOf={} by={}", asOf, actor);
        AiModelRegistry rule = registryRepository.findByModelCodeOrderByModelIdDesc(GuardModel.CROSS_MODE_RULE_CODE).stream().findFirst()
                .orElseThrow(() -> new AppException(ErrorCode.AI_MODEL_UNAVAILABLE));
        IdentityHashMap<GuardTapPoint, Integer> organizationOf = new IdentityHashMap<>();
        Map<UUID, List<GuardTapPoint>> taps = loadTaps(asOf.minusHours(24), asOf, organizationOf);
        List<UUID> cardsWithOpenAlert = fraudAlertRepository.findByFareMediumIdInAndStatusIn(taps.keySet(), OPEN_STATUSES).stream()
                .filter(a -> rule.getModelId().equals(a.getModelId())).map(a -> a.getFareMediumId()).toList();
        int alerts = 0;
        for (Map.Entry<UUID, List<GuardTapPoint>> entry : taps.entrySet()) {
            UUID card = entry.getKey();
            List<CrossModeHit> hits = CrossModeTravelCalculator.impossiblePairs(entry.getValue(), properties.busCeilingKmh(),
                    properties.metroCeilingKmh());
            if (hits.isEmpty() || cardsWithOpenAlert.contains(card)) {
                continue;
            }
            CrossModeHit worst = hits.stream().max(java.util.Comparator.comparingDouble(CrossModeHit::speedKmh)).orElseThrow();
            Integer organization = organizationOf.get(worst.second());
            alertWriter.save(new FraudAlertWriter.NewAlert(rule.getModelId(), ALERT_TYPE, AlertSeverityCalculator.MEDIUM,
                    new BigDecimal("1.00000"), card, json(explanation(rule, worst, asOf)), (short) worst.second().stop().mode().modeId(),
                    organization), alertWriter.newestRides(card, null, asOf.minusHours(24), asOf), actor);
            alerts++;
        }
        systemLogService.log("CrossModeTravelService", "run", "INFO", "checked " + taps.size() + " cards, " + alerts + " alerts");
        return new Result(taps.size(), alerts, rule.getModelVersion());
    }

    // Why the rule fired: the two stops, the modes, the speed and the ceiling.
    private Map<String, Object> explanation(AiModelRegistry rule, CrossModeHit hit, OffsetDateTime asOf) {
        Map<String, Object> explanation = new LinkedHashMap<>();
        explanation.put("rule", rule.getModelCode());
        explanation.put("ruleVersion", rule.getModelVersion());
        explanation.put("asOf", asOf.toString());
        explanation.put("firstTapAt", hit.first().tappedAt().toString());
        explanation.put("secondTapAt", hit.second().tappedAt().toString());
        explanation.put("firstMode", hit.first().stop().mode().name());
        explanation.put("secondMode", hit.second().stop().mode().name());
        explanation.put("speedKmh", hit.speedKmh());
        explanation.put("ceilingKmh", hit.ceilingKmh());
        return explanation;
    }

    // ALLOW taps with a stop, the mode of their route and the PRIMARY operator of that route on the tap's business date. Source: docs 07 §4.2, 02 §4.7.
    private Map<UUID, List<GuardTapPoint>> loadTaps(OffsetDateTime from, OffsetDateTime to, IdentityHashMap<GuardTapPoint, Integer> organizationOf) {
        String sql = "select t.FareMediumId, t.TappedAt, t.DeviceId, t.RouteVariantId, s.StopId, s.Latitude, s.Longitude, rvs.CumulativeDistanceM, "
                + "m.ModeCode, (select ro.OrganizationId from tblRouteOperator ro where ro.RouteId = r.RouteId and ro.OperatorRole = 'PRIMARY' "
                + "  and ro.ValidFrom <= t.BusinessDate and (ro.ValidTo is null or ro.ValidTo >= t.BusinessDate) order by ro.ValidFrom desc limit 1) as OperatorId "
                + "from tblTapEvent t "
                + "join tblStop s on s.StopId = t.StopId "
                + "left join lateral (select v.CumulativeDistanceM from tblRouteVariantStop v "
                + "    where v.RouteVariantId = t.RouteVariantId and v.StopId = t.StopId order by v.SeqNo limit 1) rvs on true "
                + "join tblRouteVariant rv on rv.RouteVariantId = t.RouteVariantId "
                + "join tblRoute r on r.RouteId = rv.RouteId "
                + "join tblTransportMode m on m.ModeId = r.ModeId "
                + "where t.ResultCode = 'ALLOW' and t.TappedAt >= ? and t.TappedAt <= ? order by t.FareMediumId, t.TappedAt";
        Map<UUID, List<GuardTapPoint>> result = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            GuardTapPoint point = pointOf(rs);
            result.computeIfAbsent(rs.getObject("FareMediumId", UUID.class), key -> new ArrayList<>()).add(point);
            organizationOf.put(point, (Integer) rs.getObject("OperatorId"));
        }, from, to);
        return result;
    }

    private GuardTapPoint pointOf(ResultSet rs) throws SQLException {
        GuardStopPoint stop = new GuardStopPoint(rs.getInt("StopId"), rs.getDouble("Latitude"), rs.getDouble("Longitude"),
                (Integer) rs.getObject("RouteVariantId"), (Integer) rs.getObject("CumulativeDistanceM"),
                GuardMode.fromModeCode(rs.getString("ModeCode")));
        return new GuardTapPoint(rs.getObject("TappedAt", OffsetDateTime.class), rs.getInt("DeviceId"), stop);
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new AppException(ErrorCode.AI_SCORER_UNAVAILABLE);
        }
    }
}
