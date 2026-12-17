package vn.unipass.repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Read-only sums for the passenger spending statistics (UNI-89 C4, Q12 b, Q14 to Q16). Rides come from tblRide, ticket
 * purchases and refunds from tblLedgerEntry. Money stays an integer; nothing here rounds or divides.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SpendingSummaryJdbcRepository {

    private static final String VIETNAM = "Asia/Ho_Chi_Minh";

    JdbcTemplate jdbcTemplate;

    /** Fares of finished rides paid from the wallet, one row per bucket and mode. */
    public List<RideBucket> rideBuckets(UUID transitAccountId, LocalDate from, LocalDate to, boolean byMonth,
            Boolean metroOnly, Integer routeId) {
        List<Object> args = new ArrayList<>();
        args.add(transitAccountId);
        args.add(from);
        args.add(to);
        String where = rideWhere(args, metroOnly, routeId);
        String bucket = byMonth ? "date_trunc('month', r.BusinessDate)::date" : "r.BusinessDate";
        return jdbcTemplate.query(
                "select " + bucket + " as Bucket, (r.ModeId = 2) as IsMetro, sum(r.FareAmountVnd) as Amount, "
                        + "count(*) as Rides, coalesce(sum(r.DistanceM), 0) as Distance from tblRide r where " + where
                        + " group by 1, 2 order by 1",
                (rs, i) -> new RideBucket(rs.getObject("Bucket", LocalDate.class), rs.getBoolean("IsMetro"),
                        rs.getLong("Amount"), rs.getLong("Rides"), rs.getLong("Distance")),
                args.toArray());
    }

    /** Fares of the same rides, one row per route. */
    public List<RouteRow> routeRows(UUID transitAccountId, LocalDate from, LocalDate to, Boolean metroOnly,
            Integer routeId) {
        List<Object> args = new ArrayList<>();
        args.add(transitAccountId);
        args.add(from);
        args.add(to);
        String where = rideWhere(args, metroOnly, routeId);
        return jdbcTemplate.query(
                "select r.RouteId, t.RouteCode, t.RouteName, (r.ModeId = 2) as IsMetro, count(*) as Rides, "
                        + "sum(r.FareAmountVnd) as Amount from tblRide r join tblRoute t on t.RouteId = r.RouteId where "
                        + where + " group by r.RouteId, t.RouteCode, t.RouteName, (r.ModeId = 2) "
                        + "order by sum(r.FareAmountVnd) desc, t.RouteCode",
                (rs, i) -> new RouteRow(rs.getInt("RouteId"), rs.getString("RouteCode"), rs.getString("RouteName"),
                        rs.getBoolean("IsMetro"), rs.getLong("Rides"), rs.getLong("Amount")),
                args.toArray());
    }

    /** Ticket purchases, one row per bucket; the day is the posting time in Vietnam (Q16). */
    public List<TicketBucket> ticketBuckets(UUID transitAccountId, LocalDate from, LocalDate to, boolean byMonth) {
        String day = "(e.PostedAt at time zone '" + VIETNAM + "')::date";
        String bucket = byMonth ? "date_trunc('month', " + day + ")::date" : day;
        return jdbcTemplate.query(
                "select " + bucket + " as Bucket, sum(e.AmountVnd) as Amount from tblLedgerEntry e "
                        + "where e.TransitAccountId = ? and e.EntryType = 'TICKET_PURCHASE' and " + day
                        + " between ? and ? group by 1 order by 1",
                (rs, i) -> new TicketBucket(rs.getObject("Bucket", LocalDate.class), rs.getLong("Amount")),
                transitAccountId, from, to);
    }

    /** Refund lines of the period, summed on their own (Q15 a). */
    public long refundTotal(UUID transitAccountId, LocalDate from, LocalDate to) {
        String day = "(e.PostedAt at time zone '" + VIETNAM + "')::date";
        Long sum = jdbcTemplate.queryForObject(
                "select coalesce(sum(e.AmountVnd), 0) from tblLedgerEntry e where e.TransitAccountId = ? "
                        + "and e.EntryType = 'REFUND' and " + day + " between ? and ?",
                Long.class, transitAccountId, from, to);
        return sum == null ? 0L : sum;
    }

    // Same ride filter for the buckets and the routes: finished, paid from the wallet, with a real fare.
    private String rideWhere(List<Object> args, Boolean metroOnly, Integer routeId) {
        StringBuilder where = new StringBuilder("r.TransitAccountId = ? and r.BusinessDate between ? and ? "
                + "and r.Status in ('COMPLETED', 'EXIT_INFERRED') and r.CoverageType = 'STORED_VALUE' "
                + "and r.FareAmountVnd is not null");
        if (metroOnly != null) {
            where.append(metroOnly ? " and r.ModeId = 2" : " and r.ModeId <> 2");
        }
        if (routeId != null) {
            where.append(" and r.RouteId = ?");
            args.add(routeId);
        }
        return where.toString();
    }

    /** Fares of one bucket and one mode. */
    public record RideBucket(LocalDate bucket, boolean metro, long amountVnd, long rides, long distanceM) {
    }

    /** Fares of one route. */
    public record RouteRow(int routeId, String routeCode, String routeName, boolean metro, long rides, long amountVnd) {
    }

    /** Ticket purchases of one bucket. */
    public record TicketBucket(LocalDate bucket, long amountVnd) {
    }
}
