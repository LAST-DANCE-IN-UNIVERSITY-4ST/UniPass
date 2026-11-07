package vn.unipass.repository;

import java.time.LocalDate;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.DailyPoint;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.HourPoint;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.ModePoint;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.RoutePoint;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse.TodayKpi;

/**
 * Aggregates tblTapEvent / tblRide for the staff dashboard.
 * Optional {@code modeId} scopes operator staff to BUS or METRO only.
 * Source: docs/database/07-afc-events-rides.md; docs/database/01-iam-rbac.md DataScope.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffTapDashboardJdbcRepository {

    JdbcTemplate jdbcTemplate;

    public TodayKpi loadPeriodKpi(LocalDate fromInclusive, LocalDate toInclusive, Short modeId) {
        Long tapIn = jdbcTemplate.queryForObject(
                """
                select count(*) from tblTapEvent t
                where t.BusinessDate between ? and ? and t.TapType = 'IN' and t.ResultCode = 'ALLOW'
                  and (cast(? as smallint) is null or exists (
                    select 1 from tblRouteVariant rv
                    join tblRoute rt on rt.RouteId = rv.RouteId
                    where rv.RouteVariantId = t.RouteVariantId and rt.ModeId = cast(? as smallint)
                  ))
                """,
                Long.class, fromInclusive, toInclusive, modeId, modeId);
        Long tapOut = jdbcTemplate.queryForObject(
                """
                select count(*) from tblTapEvent t
                where t.BusinessDate between ? and ? and t.TapType = 'OUT' and t.ResultCode = 'ALLOW'
                  and (cast(? as smallint) is null or exists (
                    select 1 from tblRouteVariant rv
                    join tblRoute rt on rt.RouteId = rv.RouteId
                    where rv.RouteVariantId = t.RouteVariantId and rt.ModeId = cast(? as smallint)
                  ))
                """,
                Long.class, fromInclusive, toInclusive, modeId, modeId);
        Long tapDenied = jdbcTemplate.queryForObject(
                """
                select count(*) from tblTapEvent t
                where t.BusinessDate between ? and ? and t.ResultCode <> 'ALLOW'
                  and (cast(? as smallint) is null or exists (
                    select 1 from tblRouteVariant rv
                    join tblRoute rt on rt.RouteId = rv.RouteId
                    where rv.RouteVariantId = t.RouteVariantId and rt.ModeId = cast(? as smallint)
                  ))
                """,
                Long.class, fromInclusive, toInclusive, modeId, modeId);
        Long open = jdbcTemplate.queryForObject(
                """
                select count(*) from tblRide
                where BusinessDate between ? and ? and Status = 'OPEN'
                  and (cast(? as smallint) is null or ModeId = cast(? as smallint))
                """,
                Long.class, fromInclusive, toInclusive, modeId, modeId);
        Long completed = jdbcTemplate.queryForObject(
                """
                select count(*) from tblRide
                where BusinessDate between ? and ? and Status in ('COMPLETED', 'EXIT_INFERRED')
                  and (cast(? as smallint) is null or ModeId = cast(? as smallint))
                """,
                Long.class, fromInclusive, toInclusive, modeId, modeId);
        Long total = jdbcTemplate.queryForObject(
                """
                select count(*) from tblRide
                where BusinessDate between ? and ?
                  and (cast(? as smallint) is null or ModeId = cast(? as smallint))
                """,
                Long.class, fromInclusive, toInclusive, modeId, modeId);
        return TodayKpi.builder()
                .tapIn(nz(tapIn))
                .tapOut(nz(tapOut))
                .tapDenied(nz(tapDenied))
                .ridesOpen(nz(open))
                .ridesCompleted(nz(completed))
                .ridesTotal(nz(total))
                .build();
    }

    public List<DailyPoint> loadDaily(LocalDate fromInclusive, LocalDate toInclusive, Short modeId) {
        return jdbcTemplate.query(
                """
                with days as (
                  select generate_series(?::date, ?::date, interval '1 day')::date as d
                ),
                taps as (
                  select t.BusinessDate,
                         count(*) filter (where t.TapType = 'IN' and t.ResultCode = 'ALLOW') as tap_in,
                         count(*) filter (where t.TapType = 'OUT' and t.ResultCode = 'ALLOW') as tap_out
                  from tblTapEvent t
                  where t.BusinessDate between ? and ?
                    and (cast(? as smallint) is null or exists (
                      select 1 from tblRouteVariant rv
                      join tblRoute rt on rt.RouteId = rv.RouteId
                      where rv.RouteVariantId = t.RouteVariantId and rt.ModeId = cast(? as smallint)
                    ))
                  group by t.BusinessDate
                ),
                rides as (
                  select BusinessDate, count(*) as ride_count
                  from tblRide
                  where BusinessDate between ? and ?
                    and (cast(? as smallint) is null or ModeId = cast(? as smallint))
                  group by BusinessDate
                )
                select d.d as business_date,
                       coalesce(t.tap_in, 0) as tap_in,
                       coalesce(t.tap_out, 0) as tap_out,
                       coalesce(r.ride_count, 0) as rides
                from days d
                left join taps t on t.BusinessDate = d.d
                left join rides r on r.BusinessDate = d.d
                order by d.d
                """,
                (rs, i) -> DailyPoint.builder()
                        .date(rs.getObject("business_date", LocalDate.class))
                        .tapIn(rs.getLong("tap_in"))
                        .tapOut(rs.getLong("tap_out"))
                        .rides(rs.getLong("rides"))
                        .build(),
                fromInclusive, toInclusive,
                fromInclusive, toInclusive, modeId, modeId,
                fromInclusive, toInclusive, modeId, modeId);
    }

    public List<RoutePoint> loadTopRoutes(LocalDate fromInclusive, LocalDate toInclusive, int limit, Short modeId) {
        return jdbcTemplate.query(
                """
                select r.RouteId, rt.RouteCode, rt.RouteName, count(*) as ride_count
                from tblRide r
                join tblRoute rt on rt.RouteId = r.RouteId
                where r.BusinessDate between ? and ?
                  and (cast(? as smallint) is null or r.ModeId = cast(? as smallint))
                group by r.RouteId, rt.RouteCode, rt.RouteName
                order by ride_count desc, rt.RouteCode
                limit ?
                """,
                (rs, i) -> RoutePoint.builder()
                        .routeId(rs.getInt("RouteId"))
                        .routeCode(rs.getString("RouteCode"))
                        .routeName(rs.getString("RouteName"))
                        .rideCount(rs.getLong("ride_count"))
                        .build(),
                fromInclusive, toInclusive, modeId, modeId, limit);
    }

    public List<HourPoint> loadHourlyTaps(LocalDate fromInclusive, LocalDate toInclusive, Short modeId) {
        return jdbcTemplate.query(
                """
                with hours as (
                  select generate_series(0, 23) as h
                ),
                taps as (
                  select extract(hour from t.TappedAt at time zone 'Asia/Ho_Chi_Minh')::int as h,
                         count(*) as tap_count
                  from tblTapEvent t
                  where t.BusinessDate between ? and ?
                    and t.ResultCode = 'ALLOW' and t.TapType in ('IN', 'OUT')
                    and (cast(? as smallint) is null or exists (
                      select 1 from tblRouteVariant rv
                      join tblRoute rt on rt.RouteId = rv.RouteId
                      where rv.RouteVariantId = t.RouteVariantId and rt.ModeId = cast(? as smallint)
                    ))
                  group by 1
                )
                select hours.h as hour, coalesce(taps.tap_count, 0) as tap_count
                from hours
                left join taps on taps.h = hours.h
                order by hours.h
                """,
                (rs, i) -> HourPoint.builder()
                        .hour(rs.getInt("hour"))
                        .tapCount(rs.getLong("tap_count"))
                        .build(),
                fromInclusive, toInclusive, modeId, modeId);
    }

    public List<ModePoint> loadByMode(LocalDate fromInclusive, LocalDate toInclusive, Short modeId) {
        return jdbcTemplate.query(
                """
                select coalesce(m.ModeCode, 'UNKNOWN') as mode_code,
                       coalesce(m.ModeName, 'Không rõ') as mode_name,
                       count(*) as ride_count
                from tblRide r
                left join tblTransportMode m on m.ModeId = r.ModeId
                where r.BusinessDate between ? and ?
                  and (cast(? as smallint) is null or r.ModeId = cast(? as smallint))
                group by m.ModeCode, m.ModeName
                order by ride_count desc
                """,
                (rs, i) -> ModePoint.builder()
                        .modeCode(rs.getString("mode_code"))
                        .modeName(rs.getString("mode_name"))
                        .rideCount(rs.getLong("ride_count"))
                        .build(),
                fromInclusive, toInclusive, modeId, modeId);
    }

    private static long nz(Long v) {
        return v == null ? 0L : v;
    }
}
