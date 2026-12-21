package vn.unipass.repository;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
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
    NamedParameterJdbcTemplate namedJdbcTemplate;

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

    public record IntermodalCounts(long current, long previous) {}

    /**
     * Count each bus–metro change on the second ride's business date (docs/database/07-afc-events-rides.md §4.3).
     * Sequence all rides first. Filtering out an intermediate ride would make unrelated legs look consecutive.
     */
    public IntermodalCounts intermodalCounts(StaffAnalyticsFilter current, LocalDate previousFrom, int windowMinutes) {
        Where ride = rideWhere(current.withPeriod(previousFrom, current.to()));
        // Include the preceding day for a connection across midnight at the start of the comparison period.
        LocalDate contextFrom = previousFrom.atStartOfDay().minusMinutes(windowMinutes).toLocalDate();
        String sql = """
                with sequenced as (
                    select r.BusinessDate, r.RouteId, r.OriginStopId, r.DestinationStopId,
                           r.ModeId, r.BoardedAt, r.AlightedAt, r.Status,
                           lag(r.ModeId) over passenger_rides as previous_mode,
                           lag(case when r.Status = 'COMPLETED' and r.AlightedAt >= r.BoardedAt
                                    then r.AlightedAt end) over passenger_rides as previous_exit
                    from tblRide r
                    left join tblTransitAccount ta on r.PassengerId is null and ta.TransitAccountId = r.TransitAccountId
                    where r.BusinessDate between ? and ?
                      and coalesce(r.PassengerId, ta.PassengerId) is not null
                    window passenger_rides as (
                        partition by coalesce(r.PassengerId, ta.PassengerId)
                        order by r.BoardedAt, r.RideId
                    )
                )
                select count(*) filter (where r.BusinessDate >= ?) as current_count,
                       count(*) filter (where r.BusinessDate < ?) as previous_count
                from sequenced r
                where %s
                  and r.Status = 'COMPLETED' and r.AlightedAt >= r.BoardedAt
                  and (r.previous_mode, r.ModeId) in ((1, 2), (2, 1))
                  and r.BoardedAt between r.previous_exit and r.previous_exit + make_interval(mins => ?)
                """.formatted(ride.sql());
        List<Object> args = new ArrayList<>(List.of(contextFrom, current.to(), current.from(), current.from()));
        args.addAll(ride.args());
        args.add(windowMinutes);
        return jdbcTemplate.queryForObject(sql, (rs, i) -> new IntermodalCounts(
                rs.getLong("current_count"), rs.getLong("previous_count")), args.toArray());
    }

    /** Key figures of one period. {@code overdueBefore}: an open ride boarded before this instant is overdue. */
    public Totals totals(StaffAnalyticsFilter f, OffsetDateTime overdueBefore, long intermodalRides) {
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
        return new Totals(taps[0], taps[1], denied, rides[0], intermodalRides, rides[1], rides[2], rides[3],
                rides[0] + rides[2] + rides[3], rides[4]);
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

    private static final DataClassRowMapper<RideRow> RIDE_MAPPER = DataClassRowMapper.newInstance(RideRow.class);

    // Both the list and its route-code dropdown use the passenger category on the ride's business date.
    private static final String PASSENGER_GROUP_JOIN = """
            left join tblTransitAccount ta on ta.TransitAccountId = r.TransitAccountId
            left join tblPassenger p on p.PassengerId = coalesce(r.PassengerId, ta.PassengerId)
            left join lateral (
                select et.EntitlementCode as code
                from tblPassengerEntitlement pe
                join tblEntitlementType et on et.EntitlementTypeId = pe.EntitlementTypeId
                where pe.PassengerId = p.PassengerId and pe.ApprovalStatus = 'APPROVED'
                  and r.BusinessDate >= pe.ValidFrom and (pe.ValidTo is null or r.BusinessDate <= pe.ValidTo)
                order by case et.EntitlementClass when 'FREE' then 0 when 'PRIORITY' then 1 else 2 end,
                         et.EntitlementCode
                limit 1
            ) ent on true
            cross join lateral (
                select case
                    when ent.code is not null then ent.code
                    when date_part('year', age(r.BusinessDate, p.DateOfBirth)) >= 60 then 'FREE_ELDERLY'
                    else 'REGULAR'
                end as group_code
            ) passenger_group
            """;

    public record RidePage(List<RideRow> items, long total) {}

    /** All matching journeys and the requested page share one set of filters and one database snapshot. */
    public RidePage rides(StaffAnalyticsFilter filter, String status, OffsetDateTime overdueBefore, String passengerGroupCode,
            List<String> routeCodes, List<String> coverageTypes, int limit, int offset) {
        var params = new MapSqlParameterSource()
                .addValue("from", filter.from()).addValue("to", filter.to())
                .addValue("limit", limit).addValue("offset", offset);
        List<String> conditions = new ArrayList<>();
        conditions.add("r.BusinessDate between :from and :to");
        if (filter.modeId() != null) {
            conditions.add("r.ModeId = :modeId");
            params.addValue("modeId", filter.modeId());
        }
        if (!filter.routeIds().isEmpty()) {
            conditions.add("r.RouteId in (:routeIds)");
            params.addValue("routeIds", filter.routeIds());
        }
        if (!filter.stopIds().isEmpty()) {
            conditions.add("(r.OriginStopId in (:stopIds) or r.DestinationStopId in (:stopIds))");
            params.addValue("stopIds", filter.stopIds());
        }
        if (routeCodes != null && !routeCodes.isEmpty()) {
            conditions.add("rt.RouteCode in (:routeCodes)");
            params.addValue("routeCodes", routeCodes);
        }
        if (coverageTypes != null && !coverageTypes.isEmpty()) {
            conditions.add("r.CoverageType in (:coverageTypes)");
            params.addValue("coverageTypes", coverageTypes);
        }

        switch (status) {
            case "COMPLETED" -> conditions.add("r.Status = 'COMPLETED'");
            case "INFERRED" -> conditions.add("r.Status = 'EXIT_INFERRED'");
            case "IN_PROGRESS", "OVERDUE" -> {
                conditions.add("r.Status = 'OPEN'");
                conditions.add("OVERDUE".equals(status) ? "r.BoardedAt < :cutoff" : "r.BoardedAt >= :cutoff");
                params.addValue("cutoff", overdueBefore);
            }
            case "OTHER" -> conditions.add("r.Status in ('CANCELLED', 'DISPUTED', 'FARE_FAILED')");
            case null, default -> { /* All statuses. */ }
        }

        String groupJoin = "";
        if (passengerGroupCode != null && !passengerGroupCode.isBlank()) {
            groupJoin = PASSENGER_GROUP_JOIN;
            conditions.add("r.Status in ('COMPLETED', 'EXIT_INFERRED')");
            conditions.add("passenger_group.group_code = :passengerGroup");
            params.addValue("passengerGroup", passengerGroupCode.trim().toUpperCase(Locale.ROOT));
        }

        String sql = """
                with filtered as (
                    select r.RideId, r.BusinessDate, r.PassengerId, r.ModeId, rt.RouteCode, rt.RouteName,
                           r.OriginStopId, r.DestinationStopId, r.BoardedAt, r.AlightedAt,
                           r.FareAmountVnd, r.HeldAmountVnd, r.ReleasedAmountVnd, r.DistanceM, r.CoverageType, r.Status,
                           r.TapInId, r.TapInBusinessDate, r.TapOutId, r.TapOutBusinessDate
                    from tblRide r
                    join tblRoute rt on rt.RouteId = r.RouteId
                    %s
                    where %s
                ), ride_page as (
                    select * from filtered
                    order by BoardedAt desc, RideId desc
                    limit :limit offset :offset
                )
                select totals.total, rp.*, os.StopName as originStopName, ds.StopName as destinationStopName
                from (select count(*) as total from filtered) totals
                left join ride_page rp on true
                left join tblStop os on os.StopId = rp.OriginStopId
                left join tblStop ds on ds.StopId = rp.DestinationStopId
                order by rp.BoardedAt desc, rp.RideId desc
                """.formatted(groupJoin, String.join(" and ", conditions));

        List<RideRow> items = new ArrayList<>();
        AtomicLong total = new AtomicLong();
        namedJdbcTemplate.query(sql, params, rs -> {
            total.set(rs.getLong("total"));
            if (rs.getObject("RideId") != null) {
                items.add(RIDE_MAPPER.mapRow(rs, items.size()));
            }
        });
        return new RidePage(items, total.get());
    }

    /** Distinct route codes for journey list column filters within the dashboard filter and optional passenger group. */
    public List<String> journeyRouteCodes(StaffAnalyticsFilter f, String passengerGroupCode) {
        Where ride = rideWhere(f);
        List<Object> args = new ArrayList<>(ride.args());
        String groupJoin = "";
        String where = ride.sql();
        if (passengerGroupCode != null && !passengerGroupCode.isBlank()) {
            groupJoin = PASSENGER_GROUP_JOIN;
            where += " and passenger_group.group_code = ? and r.Status in ('COMPLETED', 'EXIT_INFERRED')";
            args.add(passengerGroupCode.trim().toUpperCase(Locale.ROOT));
        }
        return jdbcTemplate.queryForList(
                "select distinct rt.RouteCode from tblRide r join tblRoute rt on rt.RouteId = r.RouteId " + groupJoin
                        + "where " + where + " order by rt.RouteCode",
                String.class, args.toArray());
    }

    /** One ride by id, only when it is inside the mode the staff member may see (null = any mode). */
    public Optional<RideRow> rideById(long rideId, Short modeId) {
        List<Object> args = new ArrayList<>(List.of(rideId));
        String modeSql = "";
        if (modeId != null) {
            modeSql = " and r.ModeId = ?";
            args.add(modeId);
        }
        String sql = """
                select r.RideId, r.BusinessDate, r.PassengerId, r.ModeId, rt.RouteCode, rt.RouteName,
                       os.StopName as originStopName, ds.StopName as destinationStopName, r.BoardedAt, r.AlightedAt,
                       r.FareAmountVnd, r.HeldAmountVnd, r.ReleasedAmountVnd, r.DistanceM, r.CoverageType, r.Status,
                       r.TapInId, r.TapInBusinessDate, r.TapOutId, r.TapOutBusinessDate
                from tblRide r
                join tblRoute rt on rt.RouteId = r.RouteId
                left join tblStop os on os.StopId = r.OriginStopId
                left join tblStop ds on ds.StopId = r.DestinationStopId
                where r.RideId = ?%s
                limit 1
                """.formatted(modeSql);
        return jdbcTemplate.query(sql, RIDE_MAPPER, args.toArray()).stream().findFirst();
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

    /** The table, total and chart apply the same conditions to the same exception sources. */
    private SqlParts filteredExceptions(StaffAnalyticsFilter f, StaffExceptionColumnFilter columnFilter, boolean includeFraud,
            OffsetDateTime overdueBefore) {
        SqlParts union = exceptionUnion(f, includeFraud, overdueBefore);
        List<Object> args = new ArrayList<>(union.args());
        StringBuilder sql = new StringBuilder(" from (").append(union.sql()).append(") ex where 1=1");
        appendExceptionColumnFilter(sql, args, columnFilter);
        return new SqlParts(sql.toString(), args);
    }

    /** Paged exceptions with column filters and sort. */
    public List<ExceptionRow> exceptions(StaffAnalyticsFilter f, StaffExceptionColumnFilter columnFilter, boolean includeFraud,
            OffsetDateTime overdueBefore, String sortBy, String sortDir, int limit, int offset) {
        Where attempt = attemptWhere(f);
        Where ride = rideWhere(f);
        List<Object> args = new ArrayList<>(attempt.args());
        args.addAll(ride.args());
        args.add(overdueBefore);
        args.addAll(List.of(includeFraud, VIETNAM, f.from(), f.to()));
        StringBuilder columns = new StringBuilder("1=1");
        appendExceptionColumnFilter(columns, args, columnFilter);
        args.add(limit);
        args.add(offset);

        String sql = """
                select ex.kind, ex.occurred_at, ex.ride_id, ex.route_code, ex.stop_name, ex.device_serial, ex.detail
                from (
                    select 'TAP_DENIED', a.AttemptedAt, null, rt.RouteCode, s.StopName, d.DeviceSerial,
                           coalesce(nullif(trim(a.DenyReason), ''), a.ResultCode)
                    from tblTapAttempt a
                    left join tblRoute rt on rt.RouteId = a.RouteId
                    left join tblStop s on s.StopId = a.StopId
                    left join tblAfcDevice d on d.DeviceId = a.DeviceId
                    where %s

                    union all
                    select case when r.Status = 'OPEN' then 'RIDE_OVERDUE' else 'RIDE_EXIT_INFERRED' end,
                           r.BoardedAt, r.RideId, rt.RouteCode, os.StopName, null, null
                    from tblRide r
                    join tblRoute rt on rt.RouteId = r.RouteId
                    left join tblStop os on os.StopId = r.OriginStopId
                    where %s and (r.Status = 'EXIT_INFERRED' or (r.Status = 'OPEN' and r.BoardedAt < ?))

                    union all
                    select 'FRAUD_ALERT', fa.CreatedAt, null, null, null, null, fa.AlertType || ' · ' || fa.Severity
                    from tblFraudAlert fa
                    where ? and (fa.CreatedAt at time zone ?)::date between ? and ?
                ) ex(kind, occurred_at, ride_id, route_code, stop_name, device_serial, detail)
                where %s
                order by %s
                limit ? offset ?
                """.formatted(attempt.sql(), ride.sql(), columns, exceptionOrderBy(sortBy, sortDir));
        return jdbcTemplate.query(sql, (rs, i) -> exceptionRow(rs), args.toArray());
    }

    /** How many exceptions match the dashboard filter, column filters and fraud scope. */
    public long countExceptions(StaffAnalyticsFilter f, StaffExceptionColumnFilter columnFilter, boolean includeFraud,
            OffsetDateTime overdueBefore) {
        SqlParts filtered = filteredExceptions(f, columnFilter, includeFraud, overdueBefore);
        Long count = jdbcTemplate.queryForObject("select count(*)" + filtered.sql(), Long.class, filtered.args().toArray());
        return count == null ? 0L : count;
    }

    /** Count exceptions by kind for the staff dashboard. Source: UNI-89 SPECS §4.11. */
    public Map<String, Long> countExceptionsByKind(StaffAnalyticsFilter f, StaffExceptionColumnFilter columnFilter, boolean includeFraud,
            OffsetDateTime overdueBefore) {
        Where tap = tapWhere(f);
        Where attempt = attemptWhere(f);
        Where ride = rideWhere(f);
        List<Object> args = new ArrayList<>(tap.args());
        args.addAll(attempt.args());
        args.addAll(ride.args());
        args.add(overdueBefore);
        args.addAll(List.of(includeFraud, VIETNAM, f.from(), f.to()));
        StringBuilder columns = new StringBuilder("1=1");
        appendExceptionColumnFilter(columns, args, columnFilter);

        String sql = """
                select ex.kind, count(*) as total
                from (
                    select 'TAP_DENIED', t.TappedAt, rt.RouteCode, s.StopName,
                           coalesce(nullif(trim(t.DenyReason), ''), t.ResultCode)
                    from tblTapEvent t
                    left join tblRouteVariant rv on rv.RouteVariantId = t.RouteVariantId
                    left join tblRoute rt on rt.RouteId = rv.RouteId
                    left join tblStop s on s.StopId = t.StopId
                    where %s and t.ResultCode <> 'ALLOW'

                    union all
                    select 'TAP_DENIED', a.AttemptedAt, rt.RouteCode, s.StopName,
                           coalesce(nullif(trim(a.DenyReason), ''), a.ResultCode)
                    from tblTapAttempt a
                    left join tblRoute rt on rt.RouteId = a.RouteId
                    left join tblStop s on s.StopId = a.StopId
                    where %s

                    union all
                    select case when r.Status = 'OPEN' then 'RIDE_OVERDUE' else 'RIDE_EXIT_INFERRED' end,
                           r.BoardedAt, rt.RouteCode, os.StopName, null
                    from tblRide r
                    join tblRoute rt on rt.RouteId = r.RouteId
                    left join tblStop os on os.StopId = r.OriginStopId
                    where %s and (r.Status = 'EXIT_INFERRED' or (r.Status = 'OPEN' and r.BoardedAt < ?))

                    union all
                    select 'FRAUD_ALERT', fa.CreatedAt, null, null, fa.AlertType || ' · ' || fa.Severity
                    from tblFraudAlert fa
                    where ? and (fa.CreatedAt at time zone ?)::date between ? and ?
                ) ex(kind, occurred_at, route_code, stop_name, detail)
                where %s
                group by ex.kind
                """.formatted(tap.sql(), attempt.sql(), ride.sql(), columns);
        return jdbcTemplate.query(sql, (rs, i) -> Map.entry(rs.getString("kind"), rs.getLong("total")), args.toArray())
                .stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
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

    public record RouteStatsPage(List<RouteShare> items, long total) {}

    /** One row per route and mode, plus the number of groups before pagination. */
    public RouteStatsPage routeStats(StaffAnalyticsFilter filter, StaffRouteColumnFilter columns, String sortField, String sortDir,
            int limit, int offset) {
        var params = new MapSqlParameterSource()
                .addValue("from", filter.from()).addValue("to", filter.to())
                .addValue("firstRow", offset + 1).addValue("lastRow", offset + limit);
        List<String> conditions = new ArrayList<>();
        conditions.add("r.BusinessDate between :from and :to");
        conditions.add("r.Status in ('COMPLETED', 'EXIT_INFERRED')");
        if (filter.modeId() != null) {
            conditions.add("r.ModeId = :modeId");
            params.addValue("modeId", filter.modeId());
        }
        if (!filter.routeIds().isEmpty()) {
            conditions.add("r.RouteId in (:routeIds)");
            params.addValue("routeIds", filter.routeIds());
        }
        if (!filter.stopIds().isEmpty()) {
            conditions.add("(r.OriginStopId in (:stopIds) or r.DestinationStopId in (:stopIds))");
            params.addValue("stopIds", filter.stopIds());
        }
        if (!columns.businessDates().isEmpty()) {
            conditions.add("r.BusinessDate in (:dates)");
            params.addValue("dates", columns.businessDates());
        }
        if (!columns.modeCodes().isEmpty()) {
            conditions.add("coalesce(m.ModeCode, 'UNKNOWN') in (:modeCodes)");
            params.addValue("modeCodes", columns.modeCodes());
        }
        if (!columns.routeCodes().isEmpty()) {
            conditions.add("rt.RouteCode in (:routeCodes)");
            params.addValue("routeCodes", columns.routeCodes());
        }
        if (!columns.routeNames().isEmpty()) {
            conditions.add("rt.RouteName in (:routeNames)");
            params.addValue("routeNames", columns.routeNames());
        }

        String sortColumn = switch (sortField) {
            case "ROUTECODE" -> "route_code";
            case "ROUTENAME" -> "route_name";
            case "MODECODE" -> "mode_code";
            case "FAREVND" -> "fare";
            case null, default -> "rides";
        };
        String direction = "asc".equals(sortDir) ? "asc" : "desc";

        // Keep the total even when the requested page is empty.
        String sql = """
                with route_stats as (
                    select rt.RouteId as route_id, rt.RouteCode as route_code, rt.RouteName as route_name,
                           coalesce(m.ModeCode, 'UNKNOWN') as mode_code,
                           count(*) as rides, coalesce(sum(r.FareAmountVnd), 0) as fare
                    from tblRide r
                    join tblRoute rt on rt.RouteId = r.RouteId
                    left join tblTransportMode m on m.ModeId = r.ModeId
                    where %s
                    group by rt.RouteId, rt.RouteCode, rt.RouteName, m.ModeCode
                ), ranked as (
                    select route_stats.*, row_number() over (order by %s %s nulls last, route_code asc) as row_num
                    from route_stats
                )
                select totals.total, ranked.*
                from (select count(*) as total from route_stats) totals
                left join ranked on ranked.row_num between :firstRow and :lastRow
                order by ranked.row_num
                """.formatted(String.join(" and ", conditions), sortColumn, direction);

        // The row callback also lets DebugJdbcTemplate trace the prepared statement and its rows.
        List<RouteShare> items = new ArrayList<>();
        AtomicLong total = new AtomicLong();
        namedJdbcTemplate.query(sql, params, rs -> {
            total.set(rs.getLong("total"));
            Integer routeId = rs.getObject("route_id", Integer.class);
            if (routeId != null) {
                items.add(new RouteShare(routeId, rs.getString("route_code"), rs.getString("route_name"),
                        rs.getString("mode_code"), rs.getLong("rides"), rs.getLong("fare")));
            }
        });
        return new RouteStatsPage(items, total.get());
    }

    public StaffRouteFilterOptionsResponse routeFilterOptions(StaffAnalyticsFilter f) {
        Where ride = rideWhere(f);
        String sql = """
                select coalesce(m.ModeCode, 'UNKNOWN') as mode_code, rt.RouteCode as route_code, rt.RouteName as route_name
                from tblRide r
                join tblRoute rt on rt.RouteId = r.RouteId
                left join tblTransportMode m on m.ModeId = r.ModeId
                where %s and r.Status in ('COMPLETED', 'EXIT_INFERRED')
                """.formatted(ride.sql());
        Object[] args = ride.args().toArray();
        return new StaffRouteFilterOptionsResponse(
                distinctStrings("mode_code", sql, args, false),
                distinctStrings("route_code", sql, args, false),
                distinctStrings("route_name", sql, args, false),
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
