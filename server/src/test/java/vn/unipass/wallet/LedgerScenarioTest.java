package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.domain.ledger.BalanceCheckResult;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** UNI-26 TEST.md T19 to T29: the ledger service called directly, with no HTTP in front. */
class LedgerScenarioTest extends WalletScenarioSupport {

    @Test
    @DisplayName("UNI-26 T19 top-up, hold and release through one write path: balances 100,000, 88,000, 92,200 and the ledger matches (Q5 a, 1.6, 1.8)")
    void t19_holdAndReleaseKeepBalanceEqualToLedger() {
        Wallet a = newWallet("ACTIVE");

        LedgerEntryRecord topUp = topUpThroughLedger(a.transitAccountId(), 100000);
        LedgerEntryRecord hold = postForRide(a.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12000, 1L);
        LedgerEntryRecord release = postForRide(a.transitAccountId(), LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 4200, 1L);

        assertThat(topUp.balanceAfterVnd()).isEqualTo(100000L);
        assertThat(hold.balanceAfterVnd()).isEqualTo(88000L);
        assertThat(release.balanceAfterVnd()).isEqualTo(92200L);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(92200L);
        BalanceCheckResult check = ledger.checkBalance(a.transitAccountId());
        assertThat(check.ledgerSumVnd()).isEqualTo(92200L);
        assertThat(check.matches()).isTrue();
    }

    @Test
    @DisplayName("UNI-26 T20 a debit may reach exactly -OverdraftLimitVnd and 1 VND more is refused with INSUFFICIENT_BALANCE (Q5 a, 05 §4.2)")
    void t20_overdraftFloorIsInclusive() {
        Wallet a = newWallet("ACTIVE");
        ledger.post(a.transitAccountId(), LedgerEntryType.ADJUSTMENT, LedgerDirection.CR, 3000, LedgerSource.ofRideAdjustment(UUID.randomUUID()));
        admin().update("update tblAccountBalance set OverdraftLimitVnd = 5000 where TransitAccountId = ?", a.transitAccountId());

        LedgerEntryRecord atFloor = postForRide(a.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 8000, 2L);

        assertThat(atFloor.balanceAfterVnd()).isEqualTo(-5000L);
        assertThatThrownBy(() -> postForRide(a.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 1, 3L))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(-5000L);
        assertThat(ledgerRows(a.transitAccountId())).hasSize(2);
    }

    @Test
    @DisplayName("UNI-26 T21 reversing a top-up writes a DR REVERSAL of 100,000 with the same payment and leaves the original untouched (1.4a, Q3 a, Q4 (3))")
    void t21_reversalOfTopUp() {
        Wallet a = newWallet("ACTIVE");
        LedgerEntryRecord original = topUpThroughLedger(a.transitAccountId(), 100000);

        LedgerEntryRecord reversal = ledger.reverseEntry(original.ledgerEntryId(), "khiếu nại");

        List<Map<String, Object>> lines = ledgerRows(a.transitAccountId());
        assertThat(lines).hasSize(2);
        assertThat(lines.get(0))
                .containsEntry("ledgerentryid", original.ledgerEntryId())
                .containsEntry("direction", "CR")
                .containsEntry("amountvnd", 100000L);
        assertThat(lines.get(1))
                .containsEntry("ledgerentryid", reversal.ledgerEntryId())
                .containsEntry("entrytype", "REVERSAL")
                .containsEntry("direction", "DR")
                .containsEntry("amountvnd", 100000L)
                .containsEntry("reversalofledgerentryid", original.ledgerEntryId())
                .containsEntry("reversalofbusinessdate", lines.get(0).get("businessdate"))
                .containsEntry("paymentid", lines.get(0).get("paymentid"))
                .containsEntry("balanceaftervnd", 0L);
        assertThat(storedBalance(a.transitAccountId())).isZero();
        assertThat(ledger.checkBalance(a.transitAccountId()).matches()).isTrue();
    }

    @Test
    @DisplayName("UNI-26 T22 reversing a DR hold writes a CR REVERSAL of 12,000 with the same ride source (1.4a, Q4 (1))")
    void t22_reversalOfDebit() {
        Wallet a = newWallet("ACTIVE");
        topUpThroughLedger(a.transitAccountId(), 100000);
        LedgerEntryRecord hold = postForRide(a.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 12000, 7L);

        LedgerEntryRecord reversal = ledger.reverseEntry(hold.ledgerEntryId(), "giữ nhầm");

        assertThat(reversal.direction()).isEqualTo(LedgerDirection.CR);
        assertThat(reversal.amountVnd()).isEqualTo(12000L);
        assertThat(reversal.source()).isEqualTo(hold.source());
        assertThat(reversal.balanceAfterVnd()).isEqualTo(100000L);
        assertThat(ledger.checkBalance(a.transitAccountId()).matches()).isTrue();
    }

    @Test
    @DisplayName("UNI-26 T23 a line is reversed once: the second reversal is LEDGER_ENTRY_ALREADY_REVERSED and writes nothing (Q4 (2), D3)")
    void t23_secondReversalRefused() {
        Wallet a = newWallet("ACTIVE");
        LedgerEntryRecord original = topUpThroughLedger(a.transitAccountId(), 100000);
        ledger.reverseEntry(original.ledgerEntryId(), "lần một");

        assertThatThrownBy(() -> ledger.reverseEntry(original.ledgerEntryId(), "lần hai"))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.LEDGER_ENTRY_ALREADY_REVERSED);

        assertThat(ledgerRows(a.transitAccountId())).hasSize(2);
    }

    @Test
    @DisplayName("UNI-26 T24 a REVERSAL line cannot be reversed: LEDGER_ENTRY_NOT_REVERSIBLE (Q4 (1), D3)")
    void t24_reversalCannotBeReversed() {
        Wallet a = newWallet("ACTIVE");
        LedgerEntryRecord reversal = ledger.reverseEntry(topUpThroughLedger(a.transitAccountId(), 100000).ledgerEntryId(), "đảo");

        assertThatThrownBy(() -> ledger.reverseEntry(reversal.ledgerEntryId(), "đảo lại"))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.LEDGER_ENTRY_NOT_REVERSIBLE);

        assertThat(ledgerRows(a.transitAccountId())).hasSize(2);
    }

    @Test
    @DisplayName("UNI-26 T25 a reversal that would take the balance below the overdraft limit is refused with INSUFFICIENT_BALANCE (Q4 (4))")
    void t25_reversalBelowFloorRefused() {
        Wallet a = newWallet("ACTIVE");
        LedgerEntryRecord topUp = topUpThroughLedger(a.transitAccountId(), 100000);
        postForRide(a.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 100000, 9L);

        assertThatThrownBy(() -> ledger.reverseEntry(topUp.ledgerEntryId(), "khách đã tiêu hết"))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);

        assertThat(ledgerRows(a.transitAccountId())).hasSize(2);
        assertThat(storedBalance(a.transitAccountId())).isZero();
    }

    @Test
    @DisplayName("UNI-26 T26 reversing a line that does not exist is LEDGER_ENTRY_NOT_FOUND (Q4, D3)")
    void t26_unknownLine() {
        assertThatThrownBy(() -> ledger.reverseEntry(Long.MAX_VALUE, "không có"))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.LEDGER_ENTRY_NOT_FOUND);
    }

    @Test
    @DisplayName("UNI-26 T27 two simultaneous reversals of one line: exactly one wins, the reason is logged (Q4 (2), Q4 (5))")
    void t27_simultaneousReversalsWriteOne() throws Exception {
        Wallet a = newWallet("ACTIVE");
        LedgerEntryRecord original = topUpThroughLedger(a.transitAccountId(), 100000);

        List<String> outcomes = inParallel(2, () -> reverseOutcome(original.ledgerEntryId()));

        assertThat(outcomes).containsExactlyInAnyOrder("OK", ErrorCode.LEDGER_ENTRY_ALREADY_REVERSED.name());
        assertThat(ledgerRows(a.transitAccountId())).hasSize(2);
        assertThat(storedBalance(a.transitAccountId())).isZero();
        assertThat(systemLogCount("INFO", "Ledger line " + original.ledgerEntryId() + " reversed by line")).isEqualTo(1);
        assertThat(systemLogCount("INFO", "reason: lý do thử")).isGreaterThanOrEqualTo(1);
    }

    @Test
    @DisplayName("UNI-26 T28 a balance that equals the ledger matches; one that differs does not, by balance minus ledger sum, and is logged as ERROR (1.6, Q6 a)")
    void t28_checkBalanceMatchesAndMismatches() {
        Wallet empty = newWallet("ACTIVE");
        Wallet noLedger = newWallet("ACTIVE");
        setBalance(noLedger.transitAccountId(), 50000, 0);
        Wallet tampered = newWallet("ACTIVE");
        topUpThroughLedger(tampered.transitAccountId(), 100000);
        admin().update("update tblAccountBalance set BalanceVnd = 100007 where TransitAccountId = ?", tampered.transitAccountId());

        BalanceCheckResult none = ledger.checkBalance(empty.transitAccountId());
        BalanceCheckResult orphan = ledger.checkBalance(noLedger.transitAccountId());
        BalanceCheckResult off = ledger.checkBalance(tampered.transitAccountId());

        assertThat(none.matches()).isTrue();
        assertThat(none.balanceVnd()).isZero();
        assertThat(none.ledgerSumVnd()).isZero();
        assertThat(none.differenceVnd()).isZero();
        assertThat(orphan.matches()).isFalse();
        assertThat(orphan.ledgerSumVnd()).isZero();
        assertThat(orphan.differenceVnd()).isEqualTo(50000L);
        assertThat(off.matches()).isFalse();
        assertThat(off.ledgerSumVnd()).isEqualTo(100000L);
        assertThat(off.differenceVnd()).isEqualTo(7L);
        assertThat(systemLogCount("ERROR", noLedger.transitAccountId().toString())).isEqualTo(1);
        assertThat(systemLogCount("ERROR", tampered.transitAccountId().toString())).isEqualTo(1);
        assertThat(systemLogCount("ERROR", empty.transitAccountId().toString())).isZero();
    }

    @Test
    @DisplayName("UNI-26 T29 the write path accepts one source of either kind and refuses 0, a negative amount and the REVERSAL type (1.8, V09)")
    void t29_postGuards() {
        Wallet a = newWallet("ACTIVE");
        UUID paymentId = insertPayment(a.transitAccountId(), 5000);

        ledger.post(a.transitAccountId(), LedgerEntryType.TOPUP, LedgerDirection.CR, 5000, LedgerSource.ofPayment(paymentId));
        postForRide(a.transitAccountId(), LedgerEntryType.FARE_RELEASE, LedgerDirection.CR, 1000, 4L);

        assertThatThrownBy(() -> postForRide(a.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, 0, 5L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> postForRide(a.transitAccountId(), LedgerEntryType.FARE_HOLD, LedgerDirection.DR, -1, 5L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> postForRide(a.transitAccountId(), LedgerEntryType.REVERSAL, LedgerDirection.DR, 1000, 5L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(ledgerRows(a.transitAccountId())).hasSize(2);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(6000L);
    }

    // One reversal attempt reduced to a word, so two threads can be compared.
    private String reverseOutcome(long ledgerEntryId) {
        try {
            ledger.reverseEntry(ledgerEntryId, "lý do thử");
            return "OK";
        } catch (AppException exception) {
            return exception.getErrorCode().name();
        }
    }
}
