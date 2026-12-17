package vn.unipass.service.impl;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalLong;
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
import vn.unipass.domain.guard.GuardFeatureNames;
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.domain.guard.GuardRideInterval;
import vn.unipass.domain.guard.GuardStopPoint;
import vn.unipass.domain.guard.GuardTapPoint;
import vn.unipass.service.FraudFeatureBuilder;
import vn.unipass.service.calculator.GuardFeatureCalculator;

/**
 * Builds the seven AI Guard features by reading tblTapEvent, tblTapAttempt, tblRide, tblStop and tblRouteVariantStop; the formulas live in
 * {@link GuardFeatureCalculator}. Source: .vibe/UNI-97/SPECS.md Q34 (a), Q36 (a), Q10 (a), Q30 (a), Q42 (a); docs/database/07-afc-events-rides.md.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudFeatureBuilderImpl implements FraudFeatureBuilder {

    private static final int WINDOW_HOURS = 24;

    JdbcTemplate jdbcTemplate;
    AiGuardProperties properties;

    // Reads the last 24 hours of taps, refused taps and rides of one mode, then applies the pure formulas card by card. Source: SPECS Q34 (a), Q53, Q56.
    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Map<String, Double>> build(OffsetDateTime asOf, GuardMode mode, Collection<UUID> onlyCards) {
        OffsetDateTime from = asOf.minusHours(WINDOW_HOURS);
        log.info("[FraudFeatureBuilder.build] asOf={} from={} mode={} restricted={}", asOf, from, mode, onlyCards != null);
        Set<UUID> restrict = onlyCards == null ? null : Set.copyOf(onlyCards);
        short modeId = mode.modeId();

        Map<UUID, List<GuardTapPoint>> taps = loadTaps(from, asOf, modeId, restrict);
        Map<UUID, Integer> qrExpired = countAttempts(from, asOf, modeId, "and a.ResultCode = 'QR_CODE_EXPIRED'", restrict);
        Map<UUID, Integer> denied = countAttempts(from, asOf, modeId, "", restrict);
        Map<UUID, Integer> duplicates = countDuplicateTapAttempts(from, asOf, modeId, restrict);
        Map<UUID, List<GuardRideInterval>> rides = loadRides(from, asOf, modeId, restrict);

        Set<UUID> cards = new LinkedHashSet<>(taps.keySet());
        cards.addAll(qrExpired.keySet());
        cards.addAll(denied.keySet());
        cards.addAll(duplicates.keySet());

        Map<UUID, Map<String, Double>> result = new LinkedHashMap<>();
        for (UUID card : cards) {
            List<GuardTapPoint> cardTaps = taps.getOrDefault(card, List.of());
            OptionalLong gap = GuardFeatureCalculator.minInterTapSeconds(cardTaps);
            OptionalDouble speed = GuardFeatureCalculator.maxImpliedSpeedKmh(cardTaps);
            Map<String, Double> features = new LinkedHashMap<>();
            features.put(GuardFeatureNames.DISTINCT_DEVICES_10M_MAX, (double) GuardFeatureCalculator.distinctDevices10mMax(cardTaps));
            features.put(GuardFeatureNames.MIN_INTER_TAP_SECONDS, gap.isPresent() ? (double) gap.getAsLong() : null);
            features.put(GuardFeatureNames.MAX_IMPLIED_SPEED_KMH, speed.isPresent() ? speed.getAsDouble() : null);
            features.put(GuardFeatureNames.OVERLAPPING_OPEN_RIDES,
                    (double) GuardFeatureCalculator.overlappingRidePairs(rides.getOrDefault(card, List.of())));
            features.put(GuardFeatureNames.QR_EXPIRED_ATTEMPTS_24H, (double) qrExpired.getOrDefault(card, 0));
            features.put(GuardFeatureNames.DENY_ATTEMPTS_24H, (double) denied.getOrDefault(card, 0));
            features.put(GuardFeatureNames.DUPLICATE_TAP_ATTEMPTS_24H, (double) duplicates.getOrDefault(card, 0));
            result.put(card, features);
        }
        log.info("[FraudFeatureBuilder.build] built features for {} cards", result.size());
        return result;
    }

    // ALLOW taps with the stop, its coordinates, the cumulative distance on the route variant and the mode. Source: docs 07 §4.2, 02 §4.7, §4.8.
    private Map<UUID, List<GuardTapPoint>> loadTaps(OffsetDateTime from, OffsetDateTime to, short modeId, Set<UUID> restrict) {
        String sql = "select t.FareMediumId, t.TappedAt, t.DeviceId, t.RouteVariantId, s.StopId, s.Latitude, s.Longitude, rvs.CumulativeDistanceM, m.ModeCode "
                + "from tblTapEvent t "
                + "left join tblStop s on s.StopId = t.StopId "
                + "left join lateral (select v.CumulativeDistanceM from tblRouteVariantStop v "
                + "    where v.RouteVariantId = t.RouteVariantId and v.StopId = t.StopId order by v.SeqNo limit 1) rvs on true "
                + "left join tblRouteVariant rv on rv.RouteVariantId = t.RouteVariantId "
                + "left join tblRoute r on r.RouteId = rv.RouteId "
                + "left join tblTransportMode m on m.ModeId = r.ModeId "
                + "where t.ResultCode = 'ALLOW' and r.ModeId = ? and t.TappedAt >= ? and t.TappedAt <= ? "
                + "order by t.FareMediumId, t.TappedAt";
        Map<UUID, List<GuardTapPoint>> result = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            UUID card = rs.getObject("FareMediumId", UUID.class);
            if (restrict != null && !restrict.contains(card)) {
                return;
            }
            result.computeIfAbsent(card, key -> new ArrayList<>()).add(new GuardTapPoint(
                    rs.getObject("TappedAt", OffsetDateTime.class), rs.getInt("DeviceId"), stopOf(rs)));
        }, modeId, from, to);
        return result;
    }

    // A stop point when the tap has a stop, otherwise null (SPECS Q10 a: that tap is skipped for F4).
    private GuardStopPoint stopOf(ResultSet rs) throws SQLException {
        int stopId = rs.getInt("StopId");
        if (rs.wasNull()) {
            return null;
        }
        Integer variant = (Integer) rs.getObject("RouteVariantId");
        Integer cumulative = (Integer) rs.getObject("CumulativeDistanceM");
        return new GuardStopPoint(stopId, rs.getDouble("Latitude"), rs.getDouble("Longitude"), variant, cumulative,
                GuardMode.fromModeCode(rs.getString("ModeCode")));
    }

    // Refused taps per card in the window (all, or only the kind in the extra condition). Source: docs 07 §4.2b.
    // The mode of a refused tap is the mode of its route; a refused tap with RouteId NULL is not counted here (SPECS Q56, Q67).
    private Map<UUID, Integer> countAttempts(OffsetDateTime from, OffsetDateTime to, short modeId, String extra, Set<UUID> restrict) {
        String sql = "select a.FareMediumId, count(*) as n from tblTapAttempt a join tblRoute r on r.RouteId = a.RouteId "
                + "where a.FareMediumId is not null and r.ModeId = ? and a.AttemptedAt >= ? and a.AttemptedAt <= ? " + extra
                + " group by a.FareMediumId";
        return collectCounts(sql, restrict, modeId, from, to);
    }

    // A second tap-in refused with TAP_ALREADY_IN on the same device within the duplicate seconds of an ALLOW tap-in. Source: SPECS Q30 (a), Q42 (a).
    private Map<UUID, Integer> countDuplicateTapAttempts(OffsetDateTime from, OffsetDateTime to, short modeId, Set<UUID> restrict) {
        String sql = "select a.FareMediumId, count(*) as n from tblTapAttempt a join tblRoute r on r.RouteId = a.RouteId "
                + "where a.FareMediumId is not null and r.ModeId = ? and a.ResultCode = 'TAP_ALREADY_IN' and a.AttemptedAt >= ? and a.AttemptedAt <= ? "
                + "and exists (select 1 from tblTapEvent t where t.FareMediumId = a.FareMediumId and t.DeviceId = a.DeviceId "
                + "  and t.TapType = 'IN' and t.ResultCode = 'ALLOW' and t.TappedAt <= a.AttemptedAt "
                + "  and t.TappedAt >= a.AttemptedAt - make_interval(secs => ?)) "
                + "group by a.FareMediumId";
        Map<UUID, Integer> result = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            UUID card = rs.getObject("FareMediumId", UUID.class);
            if (restrict == null || restrict.contains(card)) {
                result.put(card, rs.getInt("n"));
            }
        }, modeId, from, to, properties.duplicateTapSeconds());
        return result;
    }

    private Map<UUID, Integer> collectCounts(String sql, Set<UUID> restrict, Object... args) {
        Map<UUID, Integer> result = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            UUID card = rs.getObject("FareMediumId", UUID.class);
            if (restrict == null || restrict.contains(card)) {
                result.put(card, rs.getInt("n"));
            }
        }, args);
        return result;
    }

    // Rides that were open at some time in the window; a ride still open is open until asOf. Source: docs 07 §4.3.
    private Map<UUID, List<GuardRideInterval>> loadRides(OffsetDateTime from, OffsetDateTime to, short modeId, Set<UUID> restrict) {
        String sql = "select r.FareMediumId, r.BoardedAt, r.AlightedAt from tblRide r "
                + "where r.ModeId = ? and r.BoardedAt <= ? and coalesce(r.AlightedAt, ?) >= ? order by r.FareMediumId, r.BoardedAt";
        Map<UUID, List<GuardRideInterval>> result = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            UUID card = rs.getObject("FareMediumId", UUID.class);
            if (restrict != null && !restrict.contains(card)) {
                return;
            }
            OffsetDateTime end = rs.getObject("AlightedAt", OffsetDateTime.class);
            result.computeIfAbsent(card, key -> new ArrayList<>())
                    .add(new GuardRideInterval(rs.getObject("BoardedAt", OffsetDateTime.class), end == null ? to : end));
        }, modeId, to, to, from);
        return result;
    }
}
