package vn.unipass.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.unipass.domain.ride.StaffAnalyticsFilter;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.HeatCell;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.ModeShare;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.PairCount;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.RouteShare;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.StopCount;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.Totals;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.TrendPoint;

/**
 * Read-only aggregates of tblTapEvent and tblRide for the staff analytics page (UNI-89 SPECS 4.11). Counts are by ride, never
 * taps in minus taps out. Fares are the integer FareAmountVnd of the finished rides. Nothing here rounds or divides.
 * Source: docs/database/07-afc-events-rides.md §4.2, §4.3.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffAnalyticsJdbcRepository {

    private static final String VIETNAM = "Asia/Ho_Chi_Minh";

    JdbcTemplate jdbcTemplate;

    /** A where clause with its arguments, built once per call. */
    private record Where(String sql, List<Object> args) {
    }

    // Rides: the period, the mode, the routes and one stop (boarding or alighting).
    private static Where rideWhere(StaffAnalyticsFilter f) {
        List<Object> args = new ArrayList<>(List.of(f.from(), f.to()));
        StringBuilder sql = new StringBuilder("r.BusinessDate between ? and ?");
        if (f.modeId() != null) {
            sql.append(" and r.ModeId = ?");
            args.add(f.modeId());
        }
        if (!f.routeIds().isEmpty()) {
            sql.append(" and r.RouteId in (").append(placeholders(f.routeIds().size())).append(")");
            args.addAll(f.routeIds());
        }
        if (!f.stopIds().isEmpty()) {
            sql.append(" and (r.OriginStopId in (").append(placeholders(f.stopIds().size())).append(")")
                    .append(" or r.DestinationStopId in (").append(placeholders(f.stopIds().size())).append("))");
            args.addAll(f.stopIds());
            args.addAll(f.stopIds());
        }
        return new Where(sql.toString(), args);
    }

    // Taps: the period, then the mode and routes through the route variant, then stops / devices.
    private static Where tapWhere(StaffAnalyticsFilter f) {
        List<Object> args = new ArrayList<>(List.of(f.from(), f.to()));
        StringBuilder sql = new StringBuilder("t.BusinessDate between ? and ?");
        if (f.modeId() != null || !f.routeIds().isEmpty()) {
            sql.append(" and exists (select 1 from tblRouteVariant rv join tblRoute rt on rt.RouteId = rv.RouteId "
                    + "where rv.RouteVariantId = t.RouteVariantId");
            if (f.modeId() != null) {
                sql.append(" and rt.ModeId = ?");
                args.add(f.modeId());
            }
            if (!f.routeIds().isEmpty()) {
                sql.append(" and rt.RouteId in (").append(placeholders(f.routeIds().size())).append(")");
                args.addAll(f.routeIds());
            }
            sql.append(")");
        }
        if (!f.stopIds().isEmpty()) {
            sql.append(" and t.StopId in (").append(placeholders(f.stopIds().size())).append(")");
            args.addAll(f.stopIds());
        }
        if (!f.deviceIds().isEmpty()) {
            sql.append(" and t.DeviceId in (").append(placeholders(f.deviceIds().size())).append(")");
            args.addAll(f.deviceIds());
        }
        return new Where(sql.toString(), args);
    }

    // Refused taps: the period, then the mode and routes on the route itself, then stops / devices.
    private static Where attemptWhere(StaffAnalyticsFilter f) {
        List<Object> args = new ArrayList<>(List.of(f.from(), f.to()));
        StringBuilder sql = new StringBuilder("a.BusinessDate between ? and ?");
        if (f.modeId() != null) {
            sql.append(" and exists (select 1 from tblRoute rt where rt.RouteId = a.RouteId and rt.ModeId = ?)");
            args.add(f.modeId());
        }
        if (!f.routeIds().isEmpty()) {
            sql.append(" and a.RouteId in (").append(placeholders(f.routeIds().size())).append(")");
            args.addAll(f.routeIds());
        }
        if (!f.stopIds().isEmpty()) {
            sql.append(" and a.StopId in (").append(placeholders(f.stopIds().size())).append(")");
            args.addAll(f.stopIds());
        }
        if (!f.deviceIds().isEmpty()) {
            sql.append(" and a.DeviceId in (").append(placeholders(f.deviceIds().size())).append(")");
            args.addAll(f.deviceIds());
        }
        return new Where(sql.toString(), args);
    }

    private static String placeholders(int count) {
        return String.join(", ", java.util.Collections.nCopies(count, "?"));
    }

    private static List<Object> join(List<Object> first, Object... more) {
        List<Object> all = new ArrayList<>(first);
        all.addAll(List.of(more));
        return all;
    }

    /** Key figures of one period. {@code overdueBefore}: an open ride boarded before this instant is overdue. */
    public Totals totals(StaffAnalyticsFilter f, OffsetDateTime overdueBefore) {
        Where tap = tapWhere(f);
        Where ride = rideWhere(f);
        long[] taps = jdbcTemplate.queryForObject(
                "select count(*) filter (where t.TapType = 'IN' and t.ResultCode = 'ALLOW'), "
                        + "count(*) filter (where t.TapType = 'OUT' and t.ResultCode = 'ALLOW'), "
                        + "count(*) filter (where t.ResultCode <> 'ALLOW') from tblTapEvent t where " + tap.sql(),
                (rs, i) -> new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3)}, tap.args().toArray());
        List<Object> rideArgs = join(List.of(overdueBefore, overdueBefore), ride.args().toArray());
        long[] rides = jdbcTemplate.queryForObject(
                "select count(*) filter (where r.Status = 'COMPLETED'), "
                        + "count(*) filter (where r.Status = 'OPEN' and r.BoardedAt >= ?), "
                        + "count(*) filter (where r.Status = 'OPEN' and r.BoardedAt < ?), "
                        + "count(*) filter (where r.Status = 'EXIT_INFERRED'), "
                        + "coalesce(sum(r.FareAmountVnd) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')), 0) "
                        + "from tblRide r where " + ride.sql(),
                (rs, i) -> new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getLong(5)},
                rideArgs.toArray());
        Where attempt = attemptWhere(f);
        Long refused = jdbcTemplate.queryForObject("select count(*) from tblTapAttempt a where " + attempt.sql(), Long.class, attempt.args().toArray());
        long denied = taps[2] + (refused == null ? 0L : refused);
        return new Totals(taps[0], taps[1], denied, rides[0], rides[1], rides[2], rides[3], rides[0] + rides[2] + rides[3], rides[4]);
    }

    /** Accepted taps per hour (one day) or per day. */
    public List<TrendPoint> trend(StaffAnalyticsFilter f, boolean byHour) {
        Where tap = tapWhere(f);
        String bucket = byHour
                ? "to_char(t.TappedAt at time zone '" + VIETNAM + "', 'YYYY-MM-DD\"T\"HH24')"
                : "to_char(t.BusinessDate, 'YYYY-MM-DD')";
        return jdbcTemplate.query(
                "select " + bucket + " as b, count(*) filter (where t.TapType = 'IN') as tap_in, "
                        + "count(*) filter (where t.TapType = 'OUT') as tap_out from tblTapEvent t where " + tap.sql()
                        + " and t.ResultCode = 'ALLOW' and t.TapType in ('IN', 'OUT') group by 1 order by 1",
                (rs, i) -> new TrendPoint(rs.getString("b"), rs.getLong("tap_in"), rs.getLong("tap_out")), tap.args().toArray());
    }

    /** Accepted taps by weekday (1 = Monday) and hour, Vietnam time. Only cells with taps. */
    public List<HeatCell> heatmap(StaffAnalyticsFilter f) {
        Where tap = tapWhere(f);
        return jdbcTemplate.query(
                "select extract(isodow from t.TappedAt at time zone '" + VIETNAM + "')::int as wd, "
                        + "extract(hour from t.TappedAt at time zone '" + VIETNAM + "')::int as h, count(*) as c "
                        + "from tblTapEvent t where " + tap.sql() + " and t.ResultCode = 'ALLOW' and t.TapType in ('IN', 'OUT') "
                        + "group by 1, 2 order by 1, 2",
                (rs, i) -> new HeatCell(rs.getInt("wd"), rs.getInt("h"), rs.getLong("c")), tap.args().toArray());
    }

    /** The busiest stops for one tap type ('IN' or 'OUT'), at most {@code limit}. */
    public List<StopCount> topStops(StaffAnalyticsFilter f, String tapType, int limit) {
        Where tap = tapWhere(f);
        List<Object> args = join(tap.args(), tapType, limit);
        return jdbcTemplate.query(
                "select s.StopId, s.StopCode, s.StopName, count(*) as c from tblTapEvent t join tblStop s on s.StopId = t.StopId "
                        + "where " + tap.sql() + " and t.ResultCode = 'ALLOW' and t.TapType = ? "
                        + "group by s.StopId, s.StopCode, s.StopName order by c desc, s.StopCode limit ?",
                (rs, i) -> new StopCount(rs.getInt("StopId"), rs.getString("StopCode"), rs.getString("StopName"), rs.getLong("c")),
                args.toArray());
    }

    /** Finished rides (COMPLETED and EXIT_INFERRED) and their fares per mode, so the count and the fare describe the same rides. */
    public List<ModeShare> byMode(StaffAnalyticsFilter f) {
        Where ride = rideWhere(f);
        return jdbcTemplate.query(
                "select coalesce(m.ModeCode, 'UNKNOWN') as code, coalesce(m.ModeName, 'Không rõ') as name, "
                        + "count(*) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')) as rides, "
                        + "coalesce(sum(r.FareAmountVnd) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')), 0) as fare "
                        + "from tblRide r left join tblTransportMode m on m.ModeId = r.ModeId where " + ride.sql()
                        + " group by m.ModeCode, m.ModeName having count(*) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')) > 0 "
                        + "order by rides desc, m.ModeCode",
                (rs, i) -> new ModeShare(rs.getString("code"), rs.getString("name"), rs.getLong("rides"), rs.getLong("fare")),
                ride.args().toArray());
    }

    /** Finished rides and their fares per route, busiest first, at most {@code limit}. */
    public List<RouteShare> topRoutes(StaffAnalyticsFilter f, int limit) {
        Where ride = rideWhere(f);
        List<Object> args = join(ride.args(), limit);
        return jdbcTemplate.query(
                "select rt.RouteId, rt.RouteCode, rt.RouteName, coalesce(m.ModeCode, 'UNKNOWN') as mode_code, "
                        + "count(*) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')) as rides, "
                        + "coalesce(sum(r.FareAmountVnd) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')), 0) as fare "
                        + "from tblRide r join tblRoute rt on rt.RouteId = r.RouteId left join tblTransportMode m on m.ModeId = r.ModeId "
                        + "where " + ride.sql() + " group by rt.RouteId, rt.RouteCode, rt.RouteName, m.ModeCode "
                        + "having count(*) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')) > 0 "
                        + "order by rides desc, rt.RouteCode limit ?",
                (rs, i) -> new RouteShare(rs.getInt("RouteId"), rs.getString("RouteCode"), rs.getString("RouteName"),
                        rs.getString("mode_code"), rs.getLong("rides"), rs.getLong("fare")),
                args.toArray());
    }

    /** The origin-destination pairs of completed rides with the most rides, at most {@code limit}. */
    public List<PairCount> topPairs(StaffAnalyticsFilter f, int limit) {
        Where ride = rideWhere(f);
        List<Object> args = join(ride.args(), limit);
        return jdbcTemplate.query(
                "select os.StopName as origin, ds.StopName as destination, count(*) as c from tblRide r "
                        + "join tblStop os on os.StopId = r.OriginStopId join tblStop ds on ds.StopId = r.DestinationStopId "
                        + "where " + ride.sql() + " and r.Status = 'COMPLETED' and r.OriginStopId <> r.DestinationStopId "
                        + "group by os.StopName, ds.StopName order by c desc, os.StopName, ds.StopName limit ?",
                (rs, i) -> new PairCount(rs.getString("origin"), rs.getString("destination"), rs.getLong("c")), args.toArray());
    }

    /** One row of the journey list. */
    public record RideRow(long rideId, LocalDate businessDate, UUID passengerId, short modeId, String routeCode, String routeName,
            String originStopName, String destinationStopName, OffsetDateTime boardedAt, OffsetDateTime alightedAt,
            Long fareAmountVnd, Long heldAmountVnd, Long releasedAmountVnd, Integer distanceM, String coverageType, String status,
            Long tapInId, LocalDate tapInBusinessDate, Long tapOutId, LocalDate tapOutBusinessDate) {
    }

    private static final String RIDE_SELECT = "select r.RideId, r.BusinessDate, r.PassengerId, r.ModeId, rt.RouteCode, rt.RouteName, "
            + "os.StopName as origin, ds.StopName as destination, r.BoardedAt, r.AlightedAt, r.FareAmountVnd, r.HeldAmountVnd, "
            + "r.ReleasedAmountVnd, r.DistanceM, r.CoverageType, r.Status, r.TapInId, r.TapInBusinessDate, r.TapOutId, r.TapOutBusinessDate "
            + "from tblRide r join tblRoute rt on rt.RouteId = r.RouteId left join tblStop os on os.StopId = r.OriginStopId "
            + "left join tblStop ds on ds.StopId = r.DestinationStopId ";

    private static RideRow rideRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new RideRow(rs.getLong("RideId"), rs.getObject("BusinessDate", LocalDate.class), rs.getObject("PassengerId", UUID.class),
                rs.getShort("ModeId"), rs.getString("RouteCode"), rs.getString("RouteName"), rs.getString("origin"),
                rs.getString("destination"), rs.getObject("BoardedAt", OffsetDateTime.class), rs.getObject("AlightedAt", OffsetDateTime.class),
                (Long) rs.getObject("FareAmountVnd"), (Long) rs.getObject("HeldAmountVnd"), (Long) rs.getObject("ReleasedAmountVnd"),
                (Integer) rs.getObject("DistanceM"), rs.getString("CoverageType"), rs.getString("Status"),
                (Long) rs.getObject("TapInId"), rs.getObject("TapInBusinessDate", LocalDate.class),
                (Long) rs.getObject("TapOutId"), rs.getObject("TapOutBusinessDate", LocalDate.class));
    }

    // The journey status filter as SQL: COMPLETED, IN_PROGRESS, OVERDUE, INFERRED or OTHER; null keeps every ride.
    private static String statusSql(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case "COMPLETED" -> " and r.Status = 'COMPLETED'";
            case "IN_PROGRESS" -> " and r.Status = 'OPEN' and r.BoardedAt >= ?";
            case "OVERDUE" -> " and r.Status = 'OPEN' and r.BoardedAt < ?";
            case "INFERRED" -> " and r.Status = 'EXIT_INFERRED'";
            case "OTHER" -> " and r.Status in ('CANCELLED', 'DISPUTED', 'FARE_FAILED')";
            default -> "";
        };
    }

    private static boolean needsCutoff(String status) {
        return "IN_PROGRESS".equals(status) || "OVERDUE".equals(status);
    }

    /** Rides of the period and filter, newest boarding first. */
    public List<RideRow> rides(StaffAnalyticsFilter f, String status, OffsetDateTime overdueBefore, int limit, int offset) {
        Where ride = rideWhere(f);
        List<Object> args = new ArrayList<>(ride.args());
        if (needsCutoff(status)) {
            args.add(overdueBefore);
        }
        args.add(limit);
        args.add(offset);
        return jdbcTemplate.query(RIDE_SELECT + "where " + ride.sql() + statusSql(status)
                + " order by r.BoardedAt desc, r.RideId desc limit ? offset ?", (rs, i) -> rideRow(rs), args.toArray());
    }

    /** How many rides match the same filter. */
    public long countRides(StaffAnalyticsFilter f, String status, OffsetDateTime overdueBefore) {
        Where ride = rideWhere(f);
        List<Object> args = new ArrayList<>(ride.args());
        if (needsCutoff(status)) {
            args.add(overdueBefore);
        }
        Long count = jdbcTemplate.queryForObject("select count(*) from tblRide r where " + ride.sql() + statusSql(status), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    /** One ride by id, only when it is inside the mode the staff member may see (null = any mode). */
    public Optional<RideRow> rideById(long rideId, Short modeId) {
        List<Object> args = new ArrayList<>(List.of(rideId));
        String modeSql = "";
        if (modeId != null) {
            modeSql = " and r.ModeId = ?";
            args.add(modeId);
        }
        return jdbcTemplate.query(RIDE_SELECT + "where r.RideId = ?" + modeSql + " limit 1", (rs, i) -> rideRow(rs), args.toArray())
                .stream().findFirst();
    }

    /** One tap of the list or of a ride. */
    public record TapRow(String source, long tapEventId, String tapType, OffsetDateTime tappedAt, String resultCode, String denyReason, boolean offline,
            String routeCode, String stopName, String deviceSerial) {
    }

    private static final String TAP_SELECT = "select 'EVENT' as src, t.TapEventId, t.TapType, t.TappedAt, t.ResultCode, t.DenyReason, t.IsOffline, "
            + "rt.RouteCode, s.StopName, d.DeviceSerial from tblTapEvent t "
            + "left join tblRouteVariant rv on rv.RouteVariantId = t.RouteVariantId left join tblRoute rt on rt.RouteId = rv.RouteId "
            + "left join tblStop s on s.StopId = t.StopId left join tblAfcDevice d on d.DeviceId = t.DeviceId ";

    private static TapRow tapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new TapRow(rs.getString("src"), rs.getLong("TapEventId"), rs.getString("TapType"), rs.getObject("TappedAt", OffsetDateTime.class),
                rs.getString("ResultCode"), rs.getString("DenyReason"), rs.getBoolean("IsOffline"), rs.getString("RouteCode"),
                rs.getString("StopName"), rs.getString("DeviceSerial"));
    }

    // The tap type and result filters: types IN/OUT; results ALLOW/DENIED (every refusal). Empty list = no filter.
    private static String tapExtraSql(List<String> types, List<String> results) {
        StringBuilder sql = new StringBuilder(" and t.TapType in ('IN', 'OUT')");
        List<String> typeFilter = normalizeTapTypes(types);
        if (typeFilter.size() == 1) {
            sql.append(" and t.TapType = '").append(typeFilter.getFirst()).append("'");
        } else if (typeFilter.size() > 1) {
            sql.append(" and t.TapType in ('").append(String.join("','", typeFilter)).append("')");
        }
        List<String> resultFilter = normalizeTapResults(results);
        if (resultFilter.size() == 1 && "ALLOW".equals(resultFilter.getFirst())) {
            sql.append(" and t.ResultCode = 'ALLOW'");
        } else if (resultFilter.size() == 1 && "DENIED".equals(resultFilter.getFirst())) {
            sql.append(" and t.ResultCode <> 'ALLOW'");
        }
        return sql.toString();
    }

    // The refused taps as rows shaped like tap events: the id is the attempt id, the time is the attempt time, never offline.
    private static final String ATTEMPT_SELECT = "select 'ATTEMPT' as src, a.TapAttemptId as TapEventId, a.TapType, a.AttemptedAt as TappedAt, "
            + "a.ResultCode, a.DenyReason, false as IsOffline, rt.RouteCode, s.StopName, d.DeviceSerial from tblTapAttempt a "
            + "left join tblRoute rt on rt.RouteId = a.RouteId left join tblStop s on s.StopId = a.StopId "
            + "left join tblAfcDevice d on d.DeviceId = a.DeviceId ";

    private static String attemptTypeSql(List<String> types) {
        List<String> typeFilter = normalizeTapTypes(types);
        if (typeFilter.size() == 1) {
            return " and a.TapType = '" + typeFilter.getFirst() + "'";
        }
        if (typeFilter.size() > 1) {
            return " and a.TapType in ('" + String.join("','", typeFilter) + "')";
        }
        return "";
    }

    private static boolean includeAttempts(List<String> results) {
        List<String> resultFilter = normalizeTapResults(results);
        return resultFilter.isEmpty() || resultFilter.contains("DENIED");
    }

    private static List<String> normalizeTapTypes(List<String> types) {
        if (types == null || types.isEmpty()) {
            return List.of();
        }
        return types.stream().filter(v -> "IN".equals(v) || "OUT".equals(v)).distinct().toList();
    }

    private static List<String> normalizeTapResults(List<String> results) {
        if (results == null || results.isEmpty()) {
            return List.of();
        }
        return results.stream().filter(v -> "ALLOW".equals(v) || "DENIED".equals(v)).distinct().toList();
    }

    /**
     * Taps of the period and filter, newest first: the accepted ones from tblTapEvent and the refused ones from tblTapAttempt (and
     * any refusal stored in tblTapEvent). Empty {@code types}/{@code results} keep all.
     */
    public List<TapRow> taps(StaffAnalyticsFilter f, List<String> types, List<String> results, int limit, int offset) {
        Where tap = tapWhere(f);
        List<Object> args = new ArrayList<>(tap.args());
        StringBuilder sql = new StringBuilder("select * from (" + TAP_SELECT + "where " + tap.sql() + tapExtraSql(types, results));
        if (includeAttempts(results)) {
            Where attempt = attemptWhere(f);
            sql.append(" union all ").append(ATTEMPT_SELECT).append("where ").append(attempt.sql()).append(attemptTypeSql(types));
            args.addAll(attempt.args());
        }
        sql.append(") x order by x.TappedAt desc, x.src, x.TapEventId desc limit ? offset ?");
        args.add(limit);
        args.add(offset);
        return jdbcTemplate.query(sql.toString(), (rs, i) -> tapRow(rs), args.toArray());
    }

    /** How many taps match the same filter, accepted and refused together. */
    public long countTaps(StaffAnalyticsFilter f, List<String> types, List<String> results) {
        Where tap = tapWhere(f);
        List<Object> args = new ArrayList<>(tap.args());
        StringBuilder sql = new StringBuilder("select (select count(*) from tblTapEvent t where " + tap.sql() + tapExtraSql(types, results) + ")");
        if (includeAttempts(results)) {
            Where attempt = attemptWhere(f);
            sql.append(" + (select count(*) from tblTapAttempt a where ").append(attempt.sql()).append(attemptTypeSql(types)).append(")");
            args.addAll(attempt.args());
        }
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    /** The two taps of a ride, in time order. */
    public List<TapRow> tapsOfRide(RideRow ride) {
        List<TapRow> rows = new ArrayList<>();
        if (ride.tapInId() != null && ride.tapInBusinessDate() != null) {
            rows.addAll(jdbcTemplate.query(TAP_SELECT + "where t.TapEventId = ? and t.BusinessDate = ?", (rs, i) -> tapRow(rs),
                    ride.tapInId(), ride.tapInBusinessDate()));
        }
        if (ride.tapOutId() != null && ride.tapOutBusinessDate() != null) {
            rows.addAll(jdbcTemplate.query(TAP_SELECT + "where t.TapEventId = ? and t.BusinessDate = ?", (rs, i) -> tapRow(rs),
                    ride.tapOutId(), ride.tapOutBusinessDate()));
        }
        return rows;
    }

    /** One fraud alert for the "to check" list. */
    public record AlertRow(OffsetDateTime createdAt, String alertType, String severity) {
    }

    /** Fraud alerts created in the period, newest first, at most {@code limit}. Alerts carry no route, so only staff of the whole network read them. */
    public List<AlertRow> fraudAlerts(LocalDate from, LocalDate to, int limit) {
        return jdbcTemplate.query(
                "select CreatedAt, AlertType, Severity from tblFraudAlert where (CreatedAt at time zone '" + VIETNAM + "')::date between ? and ? "
                        + "order by CreatedAt desc limit ?",
                (rs, i) -> new AlertRow(rs.getObject("CreatedAt", OffsetDateTime.class), rs.getString("AlertType"), rs.getString("Severity")),
                from, to, limit);
    }
}
