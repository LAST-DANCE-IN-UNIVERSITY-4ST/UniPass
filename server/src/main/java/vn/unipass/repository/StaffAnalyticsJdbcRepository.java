package vn.unipass.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.unipass.domain.ride.StaffAnalyticsFilter;
import vn.unipass.domain.ride.StaffExceptionColumnFilter;
import vn.unipass.domain.ride.StaffRouteColumnFilter;
import vn.unipass.dto.response.dashboard.StaffExceptionFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffRouteFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.FareTrendPoint;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.HeatCell;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.ModeShare;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.PassengerGroupShare;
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

    /** Recorded fare per hour (one day) or per business day, split by mode, on finished rides only. */
    public List<FareTrendPoint> fareTrend(StaffAnalyticsFilter f, boolean byHour) {
        Where ride = rideWhere(f);
        String bucket = byHour
                ? "to_char(r.BoardedAt at time zone '" + VIETNAM + "', 'YYYY-MM-DD\"T\"HH24')"
                : "to_char(r.BusinessDate, 'YYYY-MM-DD')";
        return jdbcTemplate.query(
                "select " + bucket + " as b, coalesce(m.ModeCode, 'UNKNOWN') as mode_code, coalesce(m.ModeName, 'Không rõ') as mode_name, "
                        + "coalesce(sum(r.FareAmountVnd), 0) as fare from tblRide r "
                        + "left join tblTransportMode m on m.ModeId = r.ModeId where " + ride.sql()
                        + " and r.Status in ('COMPLETED', 'EXIT_INFERRED') group by 1, m.ModeCode, m.ModeName having sum(r.FareAmountVnd) > 0 "
                        + "order by 1, m.ModeCode",
                (rs, i) -> new FareTrendPoint(rs.getString("b"), rs.getString("mode_code"), rs.getString("mode_name"),
                        rs.getLong("fare")),
                ride.args().toArray());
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

    /**
     * Finished rides by service-user category only (not ticket product): approved {@code tblPassengerEntitlement} on the business date
     * (docs/database/03 §4.5), else age on {@code tblPassenger.DateOfBirth} (≥ 60 → {@code FREE_ELDERLY}; docs/database/03 §6.1), else {@code REGULAR}.
     * Trẻ em dưới 6 tuổi ngoài phạm vi P0 — không tách slice. Vé thời gian, miễn vùng và các {@code CoverageType} khác không tách slice riêng.
     */
    public List<PassengerGroupShare> byPassengerGroup(StaffAnalyticsFilter f) {
        Where ride = rideWhere(f);
        return jdbcTemplate.query(
                """
                        select grp.code, grp.name, count(*) as rides
                        from tblRide r
                        left join tblTransitAccount ta on ta.TransitAccountId = r.TransitAccountId
                        left join tblPassenger p on p.PassengerId = coalesce(r.PassengerId, ta.PassengerId)
                        left join lateral (
                            select et.EntitlementCode as code, et.EntitlementName as name
                            from tblPassengerEntitlement pe
                            join tblEntitlementType et on et.EntitlementTypeId = pe.EntitlementTypeId
                            where p.PassengerId is not null
                              and pe.PassengerId = p.PassengerId
                              and pe.ApprovalStatus = 'APPROVED'
                              and r.BusinessDate >= pe.ValidFrom
                              and (pe.ValidTo is null or r.BusinessDate <= pe.ValidTo)
                            order by case et.EntitlementClass when 'FREE' then 0 when 'PRIORITY' then 1 else 2 end,
                                     et.EntitlementCode
                            limit 1
                        ) ent on true
                        cross join lateral (
                            select case
                                when ent.code is not null then ent.code
                                when p.DateOfBirth is not null
                                     and date_part('year', age(r.BusinessDate, p.DateOfBirth)) >= 60 then 'FREE_ELDERLY'
                                else 'REGULAR'
                            end as code
                        ) picked
                        left join tblEntitlementType et_label on et_label.EntitlementCode = picked.code
                        cross join lateral (
                            select picked.code,
                                   coalesce(ent.name, et_label.EntitlementName, 'Khách thường') as name
                        ) grp
                        where """
                        + " "
                        + ride.sql()
                        + " and r.Status in ('COMPLETED', 'EXIT_INFERRED') group by grp.code, grp.name "
                        + "having count(*) > 0 order by rides desc, grp.code",
                (rs, i) -> new PassengerGroupShare(rs.getString("code"), rs.getString("name"), rs.getLong("rides")),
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

    // Same passenger category as byPassengerGroup (docs/database/03 §4.5, §6.1); only appended when filtering journeys by group.
    private static final String PASSENGER_GROUP_JOIN =
            " left join tblTransitAccount ta_pg on ta_pg.TransitAccountId = r.TransitAccountId "
                    + "left join tblPassenger p_pg on p_pg.PassengerId = coalesce(r.PassengerId, ta_pg.PassengerId) "
                    + "left join lateral ( "
                    + "    select et.EntitlementCode as code from tblPassengerEntitlement pe "
                    + "    join tblEntitlementType et on et.EntitlementTypeId = pe.EntitlementTypeId "
                    + "    where p_pg.PassengerId is not null and pe.PassengerId = p_pg.PassengerId and pe.ApprovalStatus = 'APPROVED' "
                    + "      and r.BusinessDate >= pe.ValidFrom and (pe.ValidTo is null or r.BusinessDate <= pe.ValidTo) "
                    + "    order by case et.EntitlementClass when 'FREE' then 0 when 'PRIORITY' then 1 else 2 end, et.EntitlementCode limit 1 "
                    + ") ent_pg on true cross join lateral (select case when ent_pg.code is not null then ent_pg.code "
                    + "when p_pg.DateOfBirth is not null and date_part('year', age(r.BusinessDate, p_pg.DateOfBirth)) >= 60 then 'FREE_ELDERLY' "
                    + "else 'REGULAR' end as pg_code) pg_pick ";

    private record PassengerGroupFilter(String joinSql, String whereSql) {
        static PassengerGroupFilter none() {
            return new PassengerGroupFilter("", "");
        }
    }

    private static PassengerGroupFilter passengerGroupFilter(String passengerGroupCode, List<Object> args) {
        if (passengerGroupCode == null || passengerGroupCode.isBlank()) {
            return PassengerGroupFilter.none();
        }
        args.add(passengerGroupCode.trim().toUpperCase(Locale.ROOT));
        return new PassengerGroupFilter(PASSENGER_GROUP_JOIN,
                " and pg_pick.pg_code = ? and r.Status in ('COMPLETED', 'EXIT_INFERRED')");
    }

    private static String journeyColumnSql(List<String> routeCodes, List<String> coverageTypes, List<Object> args) {
        StringBuilder sql = new StringBuilder();
        if (routeCodes != null && !routeCodes.isEmpty()) {
            sql.append(" and rt.RouteCode in (").append(placeholders(routeCodes.size())).append(")");
            args.addAll(routeCodes);
        }
        if (coverageTypes != null && !coverageTypes.isEmpty()) {
            sql.append(" and r.CoverageType in (").append(placeholders(coverageTypes.size())).append(")");
            args.addAll(coverageTypes);
        }
        return sql.toString();
    }

    /** Distinct route codes for journey list column filters within the dashboard filter and optional passenger group. */
    public List<String> journeyRouteCodes(StaffAnalyticsFilter f, String passengerGroupCode) {
        Where ride = rideWhere(f);
        List<Object> args = new ArrayList<>(ride.args());
        PassengerGroupFilter group = passengerGroupFilter(passengerGroupCode, args);
        return jdbcTemplate.queryForList(
                "select distinct rt.RouteCode from tblRide r join tblRoute rt on rt.RouteId = r.RouteId " + group.joinSql()
                        + "where " + ride.sql() + group.whereSql() + " order by rt.RouteCode",
                String.class, args.toArray());
    }

    /** Rides of the period and filter, newest boarding first. */
    public List<RideRow> rides(StaffAnalyticsFilter f, String status, OffsetDateTime overdueBefore, String passengerGroupCode,
            List<String> routeCodes, List<String> coverageTypes, int limit, int offset) {
        Where ride = rideWhere(f);
        List<Object> args = new ArrayList<>(ride.args());
        if (needsCutoff(status)) {
            args.add(overdueBefore);
        }
        PassengerGroupFilter group = passengerGroupFilter(passengerGroupCode, args);
        String columnSql = journeyColumnSql(routeCodes, coverageTypes, args);
        args.add(limit);
        args.add(offset);
        return jdbcTemplate.query(
                RIDE_SELECT + group.joinSql() + "where " + ride.sql() + group.whereSql() + statusSql(status) + columnSql
                        + " order by r.BoardedAt desc, r.RideId desc limit ? offset ?",
                (rs, i) -> rideRow(rs), args.toArray());
    }

    /** How many rides match the same filter. */
    public long countRides(StaffAnalyticsFilter f, String status, OffsetDateTime overdueBefore, String passengerGroupCode,
            List<String> routeCodes, List<String> coverageTypes) {
        Where ride = rideWhere(f);
        List<Object> args = new ArrayList<>(ride.args());
        if (needsCutoff(status)) {
            args.add(overdueBefore);
        }
        PassengerGroupFilter group = passengerGroupFilter(passengerGroupCode, args);
        String columnSql = journeyColumnSql(routeCodes, coverageTypes, args);
        boolean needsRouteJoin = routeCodes != null && !routeCodes.isEmpty();
        String from = needsRouteJoin ? "from tblRide r join tblRoute rt on rt.RouteId = r.RouteId " : "from tblRide r ";
        Long count = jdbcTemplate.queryForObject(
                "select count(*) " + from + group.joinSql() + "where " + ride.sql() + group.whereSql() + statusSql(status) + columnSql,
                Long.class, args.toArray());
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

    /** One merged row of the staff exceptions list before API mapping. */
    public record ExceptionRow(String kind, OffsetDateTime occurredAt, Long rideId, String routeCode, String stopName, String deviceSerial,
            String detail) {
    }

    private record SqlParts(String sql, List<Object> args) {
    }

    private static final int EXCEPTION_FILTER_OPTIONS_LIMIT = 200;

    private SqlParts exceptionUnion(StaffAnalyticsFilter f, boolean includeFraud, OffsetDateTime overdueBefore) {
        List<Object> args = new ArrayList<>();
        StringBuilder union = new StringBuilder();
        Where tap = tapWhere(f);
        union.append("select 'TAP_DENIED' as kind, t.TappedAt as occurred_at, cast(null as bigint) as ride_id, rt.RouteCode as route_code, "
                + "s.StopName as stop_name, d.DeviceSerial as device_serial, coalesce(nullif(trim(t.DenyReason), ''), t.ResultCode) as detail "
                + "from tblTapEvent t left join tblRouteVariant rv on rv.RouteVariantId = t.RouteVariantId "
                + "left join tblRoute rt on rt.RouteId = rv.RouteId left join tblStop s on s.StopId = t.StopId "
                + "left join tblAfcDevice d on d.DeviceId = t.DeviceId where ").append(tap.sql()).append(" and t.ResultCode <> 'ALLOW'");
        args.addAll(tap.args());

        Where attempt = attemptWhere(f);
        union.append(" union all select 'TAP_DENIED' as kind, a.AttemptedAt as occurred_at, cast(null as bigint) as ride_id, rt.RouteCode as route_code, "
                + "s.StopName as stop_name, d.DeviceSerial as device_serial, coalesce(nullif(trim(a.DenyReason), ''), a.ResultCode) as detail "
                + "from tblTapAttempt a left join tblRoute rt on rt.RouteId = a.RouteId left join tblStop s on s.StopId = a.StopId "
                + "left join tblAfcDevice d on d.DeviceId = a.DeviceId where ").append(attempt.sql());
        args.addAll(attempt.args());

        Where ride = rideWhere(f);
        union.append(" union all select 'RIDE_OVERDUE' as kind, r.BoardedAt as occurred_at, r.RideId as ride_id, rt.RouteCode as route_code, "
                + "os.StopName as stop_name, cast(null as varchar) as device_serial, cast(null as varchar) as detail from tblRide r "
                + "join tblRoute rt on rt.RouteId = r.RouteId left join tblStop os on os.StopId = r.OriginStopId where ")
                .append(ride.sql()).append(" and r.Status = 'OPEN' and r.BoardedAt < ?");
        args.addAll(ride.args());
        args.add(overdueBefore);

        union.append(" union all select 'RIDE_EXIT_INFERRED' as kind, r.BoardedAt as occurred_at, r.RideId as ride_id, rt.RouteCode as route_code, "
                + "os.StopName as stop_name, cast(null as varchar) as device_serial, cast(null as varchar) as detail from tblRide r "
                + "join tblRoute rt on rt.RouteId = r.RouteId left join tblStop os on os.StopId = r.OriginStopId where ")
                .append(ride.sql()).append(" and r.Status = 'EXIT_INFERRED'");
        args.addAll(ride.args());

        if (includeFraud) {
            union.append(" union all select 'FRAUD_ALERT' as kind, fa.CreatedAt as occurred_at, cast(null as bigint) as ride_id, "
                    + "cast(null as varchar) as route_code, cast(null as varchar) as stop_name, cast(null as varchar) as device_serial, "
                    + "(fa.AlertType || ' · ' || fa.Severity) as detail from tblFraudAlert fa where (fa.CreatedAt at time zone '")
                    .append(VIETNAM).append("')::date between ? and ?");
            args.add(f.from());
            args.add(f.to());
        }
        return new SqlParts(union.toString(), args);
    }

    private static void appendExceptionColumnFilter(StringBuilder sql, List<Object> args, StaffExceptionColumnFilter filter) {
        if (filter == null) {
            return;
        }
        if (filter.kinds() != null && !filter.kinds().isEmpty()) {
            sql.append(" and ex.kind in (").append(placeholders(filter.kinds().size())).append(")");
            args.addAll(filter.kinds());
        }
        appendNullableIn(sql, args, "ex.route_code", filter.routeCodes());
        appendNullableIn(sql, args, "ex.stop_name", filter.stopNames());
        appendNullableIn(sql, args, "ex.detail", filter.details());
        if (filter.businessDates() != null && !filter.businessDates().isEmpty()) {
            sql.append(" and (ex.occurred_at at time zone '").append(VIETNAM).append("')::date in (")
                    .append(placeholders(filter.businessDates().size())).append(")");
            args.addAll(filter.businessDates());
        }
        if (filter.occurredFrom() != null) {
            sql.append(" and (ex.occurred_at at time zone '").append(VIETNAM).append("')::date >= ?");
            args.add(filter.occurredFrom());
        }
        if (filter.occurredTo() != null) {
            sql.append(" and (ex.occurred_at at time zone '").append(VIETNAM).append("')::date <= ?");
            args.add(filter.occurredTo());
        }
    }

    private static void appendNullableIn(StringBuilder sql, List<Object> args, String column, List<String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        boolean wantEmpty = values.contains(StaffExceptionColumnFilter.EMPTY_VALUE);
        List<String> concrete = values.stream().filter(v -> !StaffExceptionColumnFilter.EMPTY_VALUE.equals(v)).toList();
        sql.append(" and (");
        boolean first = true;
        if (!concrete.isEmpty()) {
            sql.append(column).append(" in (").append(placeholders(concrete.size())).append(")");
            args.addAll(concrete);
            first = false;
        }
        if (wantEmpty) {
            if (!first) {
                sql.append(" or ");
            }
            sql.append("(").append(column).append(" is null or trim(coalesce(").append(column).append(", '')) = '')");
        }
        sql.append(")");
    }

    private static String exceptionOrderBy(String sortBy, String sortDir) {
        String column = exceptionSortColumn(sortBy);
        String direction = "asc".equalsIgnoreCase(sortDir) ? "asc" : "desc";
        return column + " " + direction + " nulls last, ex.occurred_at desc, ex.kind asc";
    }

    /** Accepts camelCase query params from the dashboard (occurredAt, routeCode, …). */
    private static String exceptionSortColumn(String sortBy) {
        if (sortBy == null || sortBy.isBlank()) {
            return "ex.occurred_at";
        }
        return switch (sortBy.strip()) {
            case "kind" -> "ex.kind";
            case "occurredAt" -> "ex.occurred_at";
            case "routeCode" -> "ex.route_code";
            case "stopName" -> "ex.stop_name";
            case "detail" -> "ex.detail";
            default -> "ex.occurred_at";
        };
    }

    private static ExceptionRow exceptionRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new ExceptionRow(rs.getString("kind"), rs.getObject("occurred_at", OffsetDateTime.class),
                (Long) rs.getObject("ride_id"), rs.getString("route_code"), rs.getString("stop_name"),
                rs.getString("device_serial"), rs.getString("detail"));
    }

    /** Paged exceptions with column filters and sort. */
    public List<ExceptionRow> exceptions(StaffAnalyticsFilter f, StaffExceptionColumnFilter columnFilter, boolean includeFraud,
            OffsetDateTime overdueBefore, String sortBy, String sortDir, int limit, int offset) {
        SqlParts union = exceptionUnion(f, includeFraud, overdueBefore);
        List<Object> args = new ArrayList<>(union.args());
        StringBuilder sql = new StringBuilder("select ex.kind, ex.occurred_at, ex.ride_id, ex.route_code, ex.stop_name, ex.device_serial, ex.detail from (")
                .append(union.sql()).append(") ex where 1=1");
        appendExceptionColumnFilter(sql, args, columnFilter);
        sql.append(" order by ").append(exceptionOrderBy(sortBy, sortDir)).append(" limit ? offset ?");
        args.add(limit);
        args.add(offset);
        return jdbcTemplate.query(sql.toString(), (rs, i) -> exceptionRow(rs), args.toArray());
    }

    /** How many exceptions match the dashboard filter, column filters and fraud scope. */
    public long countExceptions(StaffAnalyticsFilter f, StaffExceptionColumnFilter columnFilter, boolean includeFraud,
            OffsetDateTime overdueBefore) {
        SqlParts union = exceptionUnion(f, includeFraud, overdueBefore);
        List<Object> args = new ArrayList<>(union.args());
        StringBuilder sql = new StringBuilder("select count(*) from (").append(union.sql()).append(") ex where 1=1");
        appendExceptionColumnFilter(sql, args, columnFilter);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    /** Distinct column values for multi-select filters (dashboard period only, not column-filtered). */
    public StaffExceptionFilterOptionsResponse exceptionFilterOptions(StaffAnalyticsFilter f, boolean includeFraud,
            OffsetDateTime overdueBefore) {
        SqlParts union = exceptionUnion(f, includeFraud, overdueBefore);
        Object[] baseArgs = union.args().toArray();
        List<String> kinds = distinctStrings("kind", union.sql(), baseArgs, false);
        List<String> routeCodes = distinctStrings("route_code", union.sql(), baseArgs, true);
        List<String> stopNames = distinctStrings("stop_name", union.sql(), baseArgs, true);
        List<String> details = distinctStrings("detail", union.sql(), baseArgs, true);
        List<String> businessDates = distinctBusinessDates(union.sql(), baseArgs);
        return new StaffExceptionFilterOptionsResponse(kinds, routeCodes, stopNames, details, businessDates);
    }

    private List<String> distinctStrings(String column, String unionSql, Object[] unionArgs, boolean includeEmptySentinel) {
        List<Object> args = new ArrayList<>(Arrays.asList(unionArgs));
        args.add(EXCEPTION_FILTER_OPTIONS_LIMIT);
        String sql = "select distinct " + column + " as v from (" + unionSql + ") ex order by v nulls last limit ?";
        List<String> values = jdbcTemplate.query(sql, (rs, i) -> rs.getString("v"), args.toArray());
        List<String> out = new ArrayList<>();
        boolean sawEmpty = false;
        for (String value : values) {
            if (value == null || value.isBlank()) {
                sawEmpty = true;
            } else {
                out.add(value);
            }
        }
        if (includeEmptySentinel && sawEmpty) {
            out.add(StaffExceptionColumnFilter.EMPTY_VALUE);
        }
        return out;
    }

    private List<String> distinctBusinessDates(String unionSql, Object[] unionArgs) {
        List<Object> args = new ArrayList<>(Arrays.asList(unionArgs));
        args.add(EXCEPTION_FILTER_OPTIONS_LIMIT);
        String sql = "select distinct to_char((ex.occurred_at at time zone '" + VIETNAM + "')::date, 'YYYY-MM-DD') as v from (" + unionSql
                + ") ex where ex.occurred_at is not null order by v desc limit ?";
        return jdbcTemplate.query(sql, (rs, i) -> rs.getString("v"), args.toArray());
    }

    private static final int ROUTE_FILTER_OPTIONS_LIMIT = 200;

    private static StaffAnalyticsFilter routeStatsRideFilter(StaffAnalyticsFilter f, StaffRouteColumnFilter columnFilter) {
        if (columnFilter == null) {
            return f;
        }
        if (columnFilter.businessDates() != null && !columnFilter.businessDates().isEmpty()) {
            return f;
        }
        LocalDate from = columnFilter.businessDateFrom() != null ? columnFilter.businessDateFrom() : f.from();
        LocalDate to = columnFilter.businessDateTo() != null ? columnFilter.businessDateTo() : f.to();
        return f.withPeriod(from, to);
    }

    private SqlParts routeStatsSubquery(StaffAnalyticsFilter f, StaffRouteColumnFilter columnFilter) {
        Where ride = rideWhere(routeStatsRideFilter(f, columnFilter));
        List<Object> rideArgs = new ArrayList<>(ride.args());
        String rideSql = ride.sql();
        if (columnFilter != null && columnFilter.businessDates() != null && !columnFilter.businessDates().isEmpty()) {
            rideSql = rideSql + " and r.BusinessDate in (" + placeholders(columnFilter.businessDates().size()) + ")";
            rideArgs.addAll(columnFilter.businessDates());
        }
        String sql = "select rt.RouteId as route_id, rt.RouteCode as route_code, rt.RouteName as route_name, "
                + "coalesce(m.ModeCode, 'UNKNOWN') as mode_code, "
                + "count(*) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')) as rides, "
                + "coalesce(sum(r.FareAmountVnd) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')), 0) as fare "
                + "from tblRide r join tblRoute rt on rt.RouteId = r.RouteId left join tblTransportMode m on m.ModeId = r.ModeId "
                + "where " + rideSql
                + " group by rt.RouteId, rt.RouteCode, rt.RouteName, m.ModeCode "
                + "having count(*) filter (where r.Status in ('COMPLETED', 'EXIT_INFERRED')) > 0";
        return new SqlParts(sql, rideArgs);
    }

    private static void appendRouteColumnFilter(StringBuilder sql, List<Object> args, StaffRouteColumnFilter filter) {
        if (filter == null) {
            return;
        }
        appendStringIn(sql, args, "ex.mode_code", filter.modeCodes());
        appendStringIn(sql, args, "ex.route_code", filter.routeCodes());
        appendStringIn(sql, args, "ex.route_name", filter.routeNames());
    }

    private static void appendStringIn(StringBuilder sql, List<Object> args, String column, List<String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        sql.append(" and ").append(column).append(" in (").append(placeholders(values.size())).append(")");
        args.addAll(values);
    }

    private static String routeOrderBy(String sortBy, String sortDir) {
        String column = switch (sortBy == null ? "" : sortBy.strip()) {
            case "routeCode" -> "ex.route_code";
            case "routeName" -> "ex.route_name";
            case "modeCode" -> "ex.mode_code";
            case "rides" -> "ex.rides";
            case "fareVnd" -> "ex.fare";
            default -> "ex.rides";
        };
        String direction = "asc".equalsIgnoreCase(sortDir) ? "asc" : "desc";
        return column + " " + direction + " nulls last, ex.route_code asc";
    }

    private static RouteShare routeShareRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new RouteShare(rs.getInt("route_id"), rs.getString("route_code"), rs.getString("route_name"),
                rs.getString("mode_code"), rs.getLong("rides"), rs.getLong("fare"));
    }

    public List<RouteShare> routeStats(StaffAnalyticsFilter f, StaffRouteColumnFilter columnFilter, String sortBy, String sortDir,
            int limit, int offset) {
        SqlParts base = routeStatsSubquery(f, columnFilter);
        List<Object> args = new ArrayList<>(base.args());
        StringBuilder sql = new StringBuilder("select ex.route_id, ex.route_code, ex.route_name, ex.mode_code, ex.rides, ex.fare from (")
                .append(base.sql()).append(") ex where 1=1");
        appendRouteColumnFilter(sql, args, columnFilter);
        sql.append(" order by ").append(routeOrderBy(sortBy, sortDir)).append(" limit ? offset ?");
        args.add(limit);
        args.add(offset);
        return jdbcTemplate.query(sql.toString(), (rs, i) -> routeShareRow(rs), args.toArray());
    }

    public long countRouteStats(StaffAnalyticsFilter f, StaffRouteColumnFilter columnFilter) {
        SqlParts base = routeStatsSubquery(f, columnFilter);
        List<Object> args = new ArrayList<>(base.args());
        StringBuilder sql = new StringBuilder("select count(*) from (").append(base.sql()).append(") ex where 1=1");
        appendRouteColumnFilter(sql, args, columnFilter);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    public StaffRouteFilterOptionsResponse routeFilterOptions(StaffAnalyticsFilter f) {
        SqlParts base = routeStatsSubquery(f, StaffRouteColumnFilter.empty());
        Object[] baseArgs = base.args().toArray();
        return new StaffRouteFilterOptionsResponse(
                distinctStrings("mode_code", base.sql(), baseArgs, false),
                distinctStrings("route_code", base.sql(), baseArgs, false),
                distinctStrings("route_name", base.sql(), baseArgs, false),
                distinctRideBusinessDates(f));
    }

    private List<String> distinctRideBusinessDates(StaffAnalyticsFilter f) {
        Where ride = rideWhere(f);
        List<Object> args = new ArrayList<>(ride.args());
        args.add(ROUTE_FILTER_OPTIONS_LIMIT);
        String sql = "select distinct to_char(r.BusinessDate, 'YYYY-MM-DD') as v from tblRide r where " + ride.sql()
                + " and r.Status in ('COMPLETED', 'EXIT_INFERRED') order by v desc limit ?";
        return jdbcTemplate.query(sql, (rs, i) -> rs.getString("v"), args.toArray());
    }

    /** Busiest stops by total accepted taps (IN + OUT). */
    public List<StopCount> topBusiestStops(StaffAnalyticsFilter f, int limit) {
        Where tap = tapWhere(f);
        List<Object> args = join(tap.args(), limit);
        return jdbcTemplate.query(
                "select s.StopId, s.StopCode, s.StopName, count(*) as c from tblTapEvent t join tblStop s on s.StopId = t.StopId "
                        + "where " + tap.sql() + " and t.ResultCode = 'ALLOW' and t.TapType in ('IN', 'OUT') "
                        + "group by s.StopId, s.StopCode, s.StopName order by c desc, s.StopCode limit ?",
                (rs, i) -> new StopCount(rs.getInt("StopId"), rs.getString("StopCode"), rs.getString("StopName"), rs.getLong("c")),
                args.toArray());
    }

    private static String tapTypeSql(List<String> tapTypes) {
        List<String> normalized = normalizeTapTypes(tapTypes);
        if (normalized.isEmpty()) {
            return " and t.TapType in ('IN', 'OUT')";
        }
        if (normalized.size() == 1) {
            return " and t.TapType = '" + normalized.getFirst() + "'";
        }
        return " and t.TapType in ('IN', 'OUT')";
    }

    private static String tapBusinessDatesSql(List<java.time.LocalDate> dates, List<Object> args) {
        if (dates == null || dates.isEmpty()) {
            return "";
        }
        args.addAll(dates);
        return " and t.BusinessDate in (" + placeholders(dates.size()) + ")";
    }

    public List<String> stopTapBusinessDates(StaffAnalyticsFilter f, int stopId) {
        StaffAnalyticsFilter scoped = new StaffAnalyticsFilter(f.from(), f.to(), f.modeId(), f.routeIds(), List.of(stopId), List.of());
        Where tap = tapWhere(scoped);
        List<Object> args = new ArrayList<>(tap.args());
        args.add(ROUTE_FILTER_OPTIONS_LIMIT);
        return jdbcTemplate.query(
                "select distinct to_char(t.BusinessDate, 'YYYY-MM-DD') as v from tblTapEvent t where " + tap.sql()
                        + " and t.ResultCode = 'ALLOW' and t.TapType in ('IN', 'OUT') order by v desc limit ?",
                (rs, i) -> rs.getString("v"), args.toArray());
    }

  /** Accepted tap-in and tap-out per bucket for one stop. */
    public List<TrendPoint> stopTapTrend(StaffAnalyticsFilter f, int stopId, List<String> tapTypes, List<java.time.LocalDate> businessDates,
            boolean byHour) {
        StaffAnalyticsFilter scoped = new StaffAnalyticsFilter(f.from(), f.to(), f.modeId(), f.routeIds(), List.of(stopId), List.of());
        Where tap = tapWhere(scoped);
        List<Object> args = new ArrayList<>(tap.args());
        String extra = tapTypeSql(tapTypes) + tapBusinessDatesSql(businessDates, args);
        String bucket = byHour
                ? "to_char(t.TappedAt at time zone '" + VIETNAM + "', 'YYYY-MM-DD\"T\"HH24')"
                : "to_char(t.BusinessDate, 'YYYY-MM-DD')";
        return jdbcTemplate.query(
                "select " + bucket + " as b, count(*) filter (where t.TapType = 'IN') as tap_in, "
                        + "count(*) filter (where t.TapType = 'OUT') as tap_out from tblTapEvent t where " + tap.sql()
                        + extra + " and t.ResultCode = 'ALLOW' group by 1 order by 1",
                (rs, i) -> new TrendPoint(rs.getString("b"), rs.getLong("tap_in"), rs.getLong("tap_out")), args.toArray());
    }

    public long[] stopTapTotals(StaffAnalyticsFilter f, int stopId, List<String> tapTypes, List<java.time.LocalDate> businessDates) {
        StaffAnalyticsFilter scoped = new StaffAnalyticsFilter(f.from(), f.to(), f.modeId(), f.routeIds(), List.of(stopId), List.of());
        Where tap = tapWhere(scoped);
        List<Object> args = new ArrayList<>(tap.args());
        String extra = tapTypeSql(tapTypes) + tapBusinessDatesSql(businessDates, args);
        return jdbcTemplate.queryForObject(
                "select count(*) filter (where t.TapType = 'IN'), count(*) filter (where t.TapType = 'OUT') from tblTapEvent t where "
                        + tap.sql() + extra + " and t.ResultCode = 'ALLOW'",
                (rs, i) -> new long[] {rs.getLong(1), rs.getLong(2)}, args.toArray());
    }

    public Optional<StopCount> stopSummary(StaffAnalyticsFilter f, int stopId) {
        StaffAnalyticsFilter scoped = new StaffAnalyticsFilter(f.from(), f.to(), f.modeId(), f.routeIds(), List.of(stopId), List.of());
        Where tap = tapWhere(scoped);
        List<StopCount> rows = jdbcTemplate.query(
                "select s.StopId, s.StopCode, s.StopName, count(*) as c from tblTapEvent t join tblStop s on s.StopId = t.StopId where "
                        + tap.sql() + " and t.ResultCode = 'ALLOW' and t.TapType in ('IN', 'OUT') "
                        + "group by s.StopId, s.StopCode, s.StopName",
                (rs, i) -> new StopCount(rs.getInt("StopId"), rs.getString("StopCode"), rs.getString("StopName"), rs.getLong("c")),
                tap.args().toArray());
        return rows.stream().findFirst();
    }
}
