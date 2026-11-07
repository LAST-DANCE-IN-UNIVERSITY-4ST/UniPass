package vn.unipass.repository;

import java.math.BigDecimal;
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
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;

/**
 * Append-only access to tblLedgerEntry: insert and read, nothing else. There is no statement here that changes or removes a
 * line, and the database refuses both as well (V09 trigger, V13 grants). Plain JDBC because the primary key is
 * (LedgerEntryId, BusinessDate) with an identity column, which JPA cannot generate (UNI-26 D5).
 * Source: docs/database/05-account-wallet.md §4.5; UNI-26 spec 1.5.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class LedgerEntryJdbcRepository {

    private static final String COLUMNS = "LedgerEntryId, BusinessDate, PostedAt, TransitAccountId, EntryType, Direction, "
            + "AmountVnd, BalanceAfterVnd, RideId, RideBusinessDate, TicketOrderId, PaymentId, RideAdjustmentId, "
            + "ReversalOfLedgerEntryId, ReversalOfBusinessDate";

    JdbcTemplate jdbcTemplate;

    // Writes one line and returns the identity the database gave it.
    public long insert(LocalDate businessDate, OffsetDateTime postedAt, UUID transitAccountId, LedgerEntryType type,
            LedgerDirection direction, long amountVnd, long balanceAfterVnd, LedgerSource source,
            Long reversalOfLedgerEntryId, LocalDate reversalOfBusinessDate) {
        Long id = jdbcTemplate.queryForObject(
                "insert into tblLedgerEntry (BusinessDate, PostedAt, TransitAccountId, EntryType, Direction, AmountVnd, "
                        + "BalanceAfterVnd, RideId, RideBusinessDate, TicketOrderId, PaymentId, RideAdjustmentId, "
                        + "ReversalOfLedgerEntryId, ReversalOfBusinessDate) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) returning LedgerEntryId",
                Long.class, businessDate, postedAt, transitAccountId, type.name(), direction.name(), amountVnd,
                balanceAfterVnd, source.rideId(), source.rideBusinessDate(), source.ticketOrderId(), source.paymentId(),
                source.rideAdjustmentId(), reversalOfLedgerEntryId, reversalOfBusinessDate);
        return id;
    }

    public Optional<LedgerEntryRecord> findById(long ledgerEntryId) {
        return jdbcTemplate.query("select " + COLUMNS + " from tblLedgerEntry where LedgerEntryId = ?", MAPPER,
                ledgerEntryId).stream().findFirst();
    }

    // The line of one type that a ride wrote and nobody has reversed; hold, release and charge write at most one (UNI-27 Q5, Q6).
    public Optional<LedgerEntryRecord> findActiveByRide(long rideId, LocalDate rideBusinessDate, LedgerEntryType type) {
        return jdbcTemplate.query("select " + COLUMNS + " from tblLedgerEntry e where RideId = ? and RideBusinessDate = ? "
                + "and EntryType = ? and not exists (select 1 from tblLedgerEntry r where r.ReversalOfLedgerEntryId = e.LedgerEntryId) "
                + "order by LedgerEntryId limit 1", MAPPER, rideId, rideBusinessDate, type.name()).stream().findFirst();
    }

    // True when a reversal line already points at this line (a line is reversed at most once, Q4 (2)).
    public boolean existsReversalOf(long ledgerEntryId) {
        Boolean exists = jdbcTemplate.queryForObject(
                "select exists (select 1 from tblLedgerEntry where ReversalOfLedgerEntryId = ?)", Boolean.class,
                ledgerEntryId);
        return Boolean.TRUE.equals(exists);
    }

    // How many lines of this account fall in [from, to] on PostedAt; a null bound is open. Source: UNI-72 Q7.
    public long countByAccount(UUID transitAccountId, OffsetDateTime from, OffsetDateTime to) {
        StringBuilder sql = new StringBuilder("select count(*) from tblLedgerEntry where TransitAccountId = ?");
        List<Object> args = dateRangeArgs(transitAccountId, from, to, sql);
        Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
        return count == null ? 0L : count;
    }

    // Every line of this account in [from, to], newest PostedAt first, optionally one entry type. A null bound is open.
    public List<LedgerEntryRecord> listForStatement(UUID transitAccountId, OffsetDateTime from, OffsetDateTime to,
            LedgerEntryType entryType) {
        StringBuilder sql = new StringBuilder("select " + COLUMNS + " from tblLedgerEntry where TransitAccountId = ?");
        List<Object> args = dateRangeArgs(transitAccountId, from, to, sql);
        if (entryType != null) {
            sql.append(" and EntryType = ?");
            args.add(entryType.name());
        }
        sql.append(" order by PostedAt desc, LedgerEntryId desc");
        return jdbcTemplate.query(sql.toString(), MAPPER, args.toArray());
    }

    // Sum of holds on rides that are still open. A closed ride, including a missed tap-out, is not included.
    public long sumOpenHoldVnd(UUID transitAccountId) {
        BigDecimal sum = jdbcTemplate.queryForObject(
                "select coalesce(sum(e.AmountVnd), 0) from tblLedgerEntry e "
                        + "join tblRide r on r.RideId = e.RideId and r.BusinessDate = e.RideBusinessDate "
                        + "where e.TransitAccountId = ? and e.EntryType = 'FARE_HOLD' and r.Status = 'OPEN' "
                        + "and not exists (select 1 from tblLedgerEntry rev where rev.ReversalOfLedgerEntryId = e.LedgerEntryId)",
                BigDecimal.class, transitAccountId);
        return sum == null ? 0L : sum.longValueExact();
    }

    // One page of this account's statement, newest PostedAt first; a null bound is open. Source: UNI-72 Q7.
    public List<LedgerEntryRecord> listByAccount(UUID transitAccountId, OffsetDateTime from, OffsetDateTime to,
            int limit, int offset) {
        StringBuilder sql = new StringBuilder("select " + COLUMNS + " from tblLedgerEntry where TransitAccountId = ?");
        List<Object> args = dateRangeArgs(transitAccountId, from, to, sql);
        sql.append(" order by PostedAt desc, LedgerEntryId desc limit ? offset ?");
        args.add(limit);
        args.add(offset);
        return jdbcTemplate.query(sql.toString(), MAPPER, args.toArray());
    }

    // Appends "and PostedAt >= ?" / "and PostedAt <= ?" only for the bounds given, so a null bound never needs a typed null parameter.
    private static List<Object> dateRangeArgs(UUID transitAccountId, OffsetDateTime from, OffsetDateTime to, StringBuilder sql) {
        List<Object> args = new ArrayList<>();
        args.add(transitAccountId);
        if (from != null) {
            sql.append(" and PostedAt >= ?");
            args.add(from);
        }
        if (to != null) {
            sql.append(" and PostedAt <= ?");
            args.add(to);
        }
        return args;
    }

    // Sum of CR minus sum of DR over every line of the account; 0 when there is none. Throws when it does not fit a long.
    public long sumSignedByAccount(UUID transitAccountId) {
        BigDecimal sum = jdbcTemplate.queryForObject(
                "select coalesce(sum(case Direction when 'CR' then AmountVnd else -AmountVnd end), 0) "
                        + "from tblLedgerEntry where TransitAccountId = ?", BigDecimal.class, transitAccountId);
        return sum.longValueExact();
    }

    private static final RowMapper<LedgerEntryRecord> MAPPER = (rs, rowNum) -> {
        Long rideId = (Long) rs.getObject("RideId");
        LedgerSource source = new LedgerSource(rideId,
                rs.getObject("RideBusinessDate", LocalDate.class),
                rs.getObject("TicketOrderId", UUID.class),
                rs.getObject("PaymentId", UUID.class),
                rs.getObject("RideAdjustmentId", UUID.class));
        return new LedgerEntryRecord(
                rs.getLong("LedgerEntryId"),
                rs.getObject("BusinessDate", LocalDate.class),
                rs.getObject("PostedAt", OffsetDateTime.class),
                rs.getObject("TransitAccountId", UUID.class),
                LedgerEntryType.valueOf(rs.getString("EntryType")),
                LedgerDirection.valueOf(rs.getString("Direction").strip()),
                rs.getLong("AmountVnd"),
                rs.getLong("BalanceAfterVnd"),
                source,
                (Long) rs.getObject("ReversalOfLedgerEntryId"),
                rs.getObject("ReversalOfBusinessDate", LocalDate.class));
    };
}
