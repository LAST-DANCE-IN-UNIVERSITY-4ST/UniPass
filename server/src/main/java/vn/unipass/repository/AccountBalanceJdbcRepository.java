package vn.unipass.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Atomic changes to tblAccountBalance for the ledger: one statement adds the amount and returns the new balance, so two
 * simultaneous top-ups never lose money (05 §4.2). The WHERE clause is the guard against a balance past the long range
 * and below -OverdraftLimitVnd, so neither can happen even under concurrent calls. Runs in the caller's transaction.
 * Source: docs/database/05-account-wallet.md §4.2; UNI-26 spec 1.2, 1.4, Q4 (4), Q5.
 */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AccountBalanceJdbcRepository {

    JdbcTemplate jdbcTemplate;

    // Creates the balance row (0 VND, no overdraft) the first time an account is posted to (Q7 (a)).
    public void ensureRow(UUID transitAccountId, OffsetDateTime now) {
        jdbcTemplate.update("insert into tblAccountBalance (TransitAccountId, BalanceVnd, OverdraftLimitVnd, UpdatedAt) "
                + "values (?, 0, 0, ?) on conflict (TransitAccountId) do nothing", transitAccountId, now);
    }

    // Locks the balance row until the transaction ends and returns the balance; serializes two writers of one account.
    public long lock(UUID transitAccountId) {
        Long balance = jdbcTemplate.queryForObject(
                "select BalanceVnd from tblAccountBalance where TransitAccountId = ? for update", Long.class, transitAccountId);
        return balance;
    }

    public OptionalLong findBalance(UUID transitAccountId) {
        List<Long> rows = jdbcTemplate.queryForList("select BalanceVnd from tblAccountBalance where TransitAccountId = ?",
                Long.class, transitAccountId);
        return rows.isEmpty() ? OptionalLong.empty() : OptionalLong.of(rows.get(0));
    }

    // Adds the amount; empty when it would pass the top of the long range.
    public OptionalLong credit(UUID transitAccountId, long amountVnd, OffsetDateTime now) {
        return single(jdbcTemplate.queryForList(
                "update tblAccountBalance set BalanceVnd = BalanceVnd + ?, RowVersion = RowVersion + 1, UpdatedAt = ? "
                        + "where TransitAccountId = ? and BalanceVnd <= ? returning BalanceVnd",
                Long.class, amountVnd, now, transitAccountId, Long.MAX_VALUE - amountVnd));
    }

    // Subtracts the amount; empty when the balance would fall below -OverdraftLimitVnd.
    public OptionalLong debit(UUID transitAccountId, long amountVnd, OffsetDateTime now) {
        return single(jdbcTemplate.queryForList(
                "update tblAccountBalance set BalanceVnd = BalanceVnd - ?, RowVersion = RowVersion + 1, UpdatedAt = ? "
                        + "where TransitAccountId = ? and BalanceVnd >= -OverdraftLimitVnd + ? returning BalanceVnd",
                Long.class, amountVnd, now, transitAccountId, amountVnd));
    }

    // Points the balance at the line that was just written (05 §4.2).
    public void setLastLedgerEntry(UUID transitAccountId, long ledgerEntryId) {
        jdbcTemplate.update("update tblAccountBalance set LastLedgerEntryId = ? where TransitAccountId = ?",
                ledgerEntryId, transitAccountId);
    }

    private static OptionalLong single(List<Long> rows) {
        return rows.isEmpty() ? OptionalLong.empty() : OptionalLong.of(rows.get(0));
    }
}
