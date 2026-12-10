package vn.unipass.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.unipass.domain.clearing.Ring1RideFare;
import vn.unipass.domain.clearing.SubsidyRiderTotals;
import vn.unipass.domain.clearing.SubsidyRouteGroup;
import vn.unipass.service.calculator.Ring1WaiverCalculator;

/**
 * Reads of tblRide, tblTicketPrice and tblRoute for the state-paid revenue of one month. Only finished rides count (a ride still OPEN
 * or closed as EXIT_INFERRED is left out, UNI-99 A1). A rider with a free entitlement and a ride waived in Ring 1 never appear in both
 * groups: the free group is COVERED_BY_FREE, the Ring 1 group is WAIVED.
 * Source: .vibe/UNI-99/SPECS.md Q3–Q6a, Q8, Q9; docs/database/07-afc-events-rides.md §4.3.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SubsidyJdbcRepository {

    // Metro is mode 2; everything else is a bus (the same split TapServiceImpl uses).
    private static final int METRO_MODE_ID = 2;

    // Finished rides that rode on a free entitlement (not the Ring 1 waiver), identified rider, with a distance.
    private static final String FREE_RIDE_FILTER = "from tblRide where BusinessDate between ? and ? "
            + "and CoverageType = 'FREE_ENTITLEMENT' and FareStatus = 'COVERED_BY_FREE' and Status = 'COMPLETED' "
            + "and PassengerId is not null and DistanceM is not null ";

    JdbcTemplate jdbcTemplate;

    /** Persons and metres of the finished free-entitlement rides of the period (Q5, Q8). */
    public SubsidyRiderTotals freeRiderTotals(LocalDate from, LocalDate to) {
        return jdbcTemplate.queryForObject("select count(distinct PassengerId), coalesce(sum(DistanceM), 0) " + FREE_RIDE_FILTER,
                (rs, rowNum) -> new SubsidyRiderTotals(rs.getInt(1), rs.getLong(2)), from, to);
    }

    /** The names of the free-card holders counted for the month: the same riders as {@link #freeRiderTotals} (UNI-99-ui §1J). */
    public List<String> freeCardHolderNames(LocalDate from, LocalDate to) {
        return jdbcTemplate.query(
                "select psg.FullName from tblPassenger psg where psg.PassengerId in (select distinct PassengerId " + FREE_RIDE_FILTER
                        + ") and psg.FullName is not null order by psg.FullName",
                (rs, rowNum) -> rs.getString(1), from, to);
    }

    /** A free-card holder who rode a route in the period, counted the same way as {@link #freeRiderTotals} (UNI-99-ui §1J). */
    public record RouteHolder(int routeId, String fullName) {}

    /** The free-card holders per route for the period: each person once per route, names in order (UNI-99-ui §1J). */
    public List<RouteHolder> freeCardHoldersByRoute(LocalDate from, LocalDate to) {
        return jdbcTemplate.query(
                "select x.RouteId, psg.FullName from (select distinct RouteId, PassengerId " + FREE_RIDE_FILTER
                        + ") x join tblPassenger psg on psg.PassengerId = x.PassengerId where psg.FullName is not null "
                        + "order by x.RouteId, psg.FullName",
                (rs, rowNum) -> new RouteHolder(rs.getInt(1), rs.getString(2)), from, to);
    }

    /** Persons and metres of the finished month-pass rides of the period; any MULTI_MONTH ticket, standard or priority (Q4 a, Q5). */
    public SubsidyRiderTotals monthPassRiderTotals(LocalDate from, LocalDate to) {
        return jdbcTemplate.queryForObject(
                "select count(distinct coalesce(r.PassengerId, t.PassengerId)), coalesce(sum(r.DistanceM), 0) "
                        + "from tblRide r join tblPassengerTicket t on t.PassengerTicketId = r.PassengerTicketId "
                        + "join tblTicketProduct p on p.TicketProductId = t.TicketProductId "
                        + "where r.BusinessDate between ? and ? and r.CoverageType = 'TIME_PASS' and r.Status = 'COMPLETED' "
                        + "and r.DistanceM is not null and p.ProductCode = 'MULTI_MONTH' "
                        + "and coalesce(r.PassengerId, t.PassengerId) is not null",
                (rs, rowNum) -> new SubsidyRiderTotals(rs.getInt(1), rs.getLong(2)), from, to);
    }

    /** The priority price of the MULTI_MONTH pass valid on that day, read from the price table (Q6a b). */
    public Optional<Long> priorityMonthPriceVnd(LocalDate onDay) {
        return jdbcTemplate.query(
                "select pr.PriceVnd from tblTicketPrice pr join tblTicketProduct p on p.TicketProductId = pr.TicketProductId "
                        + "where p.ProductCode = 'MULTI_MONTH' and pr.RiderClass = 'PRIORITY' and pr.ValidDuring @> ?::date "
                        + "and pr.DeletedAt is null order by pr.PriceVnd desc",
                (rs, rowNum) -> rs.getLong(1), onDay).stream().findFirst();
    }

    /** The finished free-entitlement rides grouped by organization and route, ordered for a stable split (Q9). */
    public List<SubsidyRouteGroup> freeRidesByRoute(LocalDate from, LocalDate to) {
        return jdbcTemplate.query(
                "select OrganizationId, RouteId, count(*), coalesce(sum(DistanceM), 0), coalesce(sum(FareWeightMilli), 0) "
                        + FREE_RIDE_FILTER + "group by OrganizationId, RouteId order by RouteId, OrganizationId",
                (rs, rowNum) -> new SubsidyRouteGroup(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getLong(4), rs.getLong(5)),
                from, to);
    }

    /** The finished Ring 1 waived bus rides of the period with their own fare inputs (Q3a). */
    public List<Ring1RideFare> ring1WaivedRides(LocalDate from, LocalDate to) {
        return jdbcTemplate.query(
                "select OrganizationId, RouteId, BaseFareVnd, PerKmVnd, DistanceM from tblRide "
                        + "where BusinessDate between ? and ? and CoverageType = 'FREE_ENTITLEMENT' and FareStatus = 'WAIVED' "
                        + "and Status = 'COMPLETED' and ModeId <> ? order by RouteId, OrganizationId, RideId",
                (rs, rowNum) -> new Ring1RideFare(rs.getInt(1), rs.getInt(2), (Integer) rs.getObject(3), (Integer) rs.getObject(4),
                        (Integer) rs.getObject(5)),
                from, to, METRO_MODE_ID);
    }

    /**
     * Ring 1 boardings of subsidised, non-tourist buses on a waiver day that are still OPEN: no tap-out, so no stop pair and no money
     * (Q3a, Q3b-2, A2). Counted per day so the waiver window of {@link Ring1WaiverCalculator} decides which days count.
     */
    public int openRing1Boardings(LocalDate from, LocalDate to) {
        return jdbcTemplate.query(
                "select r.BusinessDate, count(*) from tblRide r join tblRoute rt on rt.RouteId = r.RouteId "
                        + "join tblStop s on s.StopId = r.OriginStopId "
                        + "where r.BusinessDate between ? and ? and r.Status = 'OPEN' and r.ModeId <> ? and rt.IsSubsidized "
                        + "and rt.RouteKind <> 'BUS_TOURIST' and s.ZoneCode = 'RING1' group by r.BusinessDate",
                (rs, rowNum) -> Ring1WaiverCalculator.isRing1WaiverDay(rs.getObject(1, LocalDate.class)) ? rs.getInt(2) : 0,
                from, to, METRO_MODE_ID).stream().mapToInt(Integer::intValue).sum();
    }

    /** One route of a free-ticket or Ring 1 calculation: the rides and metres behind a state-paid line, and the month and cards. */
    public record SubsidyLineDetail(UUID calcId, int routeId, int boardings, long distanceM, LocalDate periodMonth, Integer cardsCount) {}

    /** The per-route boardings and metres of the free-ticket calculations behind state-paid lines (08 §4.5, §4.6; UNI-99-ui §1J). */
    public List<SubsidyLineDetail> freeLineDetails(Collection<UUID> calcIds) {
        if (calcIds.isEmpty()) {
            return List.of();
        }
        return jdbcTemplate.query(
                "select a.FreeTicketMonthlyCalcId, a.RouteId, a.BoardingsCount, a.TotalDistanceM, c.PeriodMonth, c.ActiveFreeTicketsCount "
                        + "from tblFreeTicketAllocationLine a join tblFreeTicketMonthlyCalc c on c.FreeTicketMonthlyCalcId = a.FreeTicketMonthlyCalcId "
                        + "where a.DeletedAt is null and a.FreeTicketMonthlyCalcId in (" + placeholders(calcIds.size()) + ")",
                (rs, rowNum) -> new SubsidyLineDetail(rs.getObject(1, UUID.class), rs.getInt(2), rs.getInt(3), rs.getLong(4),
                        rs.getObject(5, LocalDate.class), (Integer) rs.getObject(6)),
                calcIds.toArray());
    }

    /** The per-route rides and metres of the Ring 1 calculations behind state-paid lines (08 §4.9; UNI-99-ui §1J). */
    public List<SubsidyLineDetail> ring1LineDetails(Collection<UUID> calcIds) {
        if (calcIds.isEmpty()) {
            return List.of();
        }
        return jdbcTemplate.query(
                "select l.Ring1SubsidyCalcId, l.RouteId, l.RidesCount, l.TotalDistanceM, c.PeriodMonth "
                        + "from tblRing1SubsidyLine l join tblRing1SubsidyCalc c on c.Ring1SubsidyCalcId = l.Ring1SubsidyCalcId "
                        + "where l.DeletedAt is null and l.Ring1SubsidyCalcId in (" + placeholders(calcIds.size()) + ")",
                (rs, rowNum) -> new SubsidyLineDetail(rs.getObject(1, UUID.class), rs.getInt(2), rs.getInt(3), rs.getLong(4),
                        rs.getObject(5, LocalDate.class), null),
                calcIds.toArray());
    }

    private static String placeholders(int count) {
        return String.join(",", java.util.Collections.nCopies(count, "?"));
    }
}
