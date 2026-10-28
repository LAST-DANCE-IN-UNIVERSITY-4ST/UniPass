package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.unipass.wallet.FakeNetworkQuery.BUS_A;
import static vn.unipass.wallet.FakeNetworkQuery.BUS_B;
import static vn.unipass.wallet.FakeNetworkQuery.METRO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.domain.ledger.BalanceCheckResult;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.dto.request.wallet.ChargeFareCommand;
import vn.unipass.dto.request.wallet.HoldFareCommand;
import vn.unipass.dto.request.wallet.ReleaseFareCommand;
import vn.unipass.dto.response.wallet.FareChargeResult;
import vn.unipass.dto.response.wallet.FareHoldResult;
import vn.unipass.dto.response.wallet.FareReleaseResult;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.RideWalletService;

/**
 * UNI-27 TEST.md T1 to T17: hold, release and charge on a real PostgreSQL, called as module Đo calls them (no login, no HTTP).
 * Money is checked against literals of TEST.md: bus A holds 9,750 from stop 1 and 7,050 from stop 2; a 6 km ride costs 5,700;
 * metro 700 m costs 8,595 and 12,500 m costs 18,625.
 */
class RideWalletScenarioTest extends WalletScenarioSupport {

    private static final LocalDate DAY = LocalDate.of(2026, 10, 28);
    private static final LocalDate NEXT_DAY = LocalDate.of(2026, 10, 29);

    @Autowired
    private RideWalletService rides;

    // Puts back the electronic bus rule that T9 closes and removes the rule T9 adds, so tests do not depend on each other.
    @AfterEach
    void restoreBusRule() {
        admin().update("delete from tblFareRule where FareRuleCode like 'FIX\\_%'");
        admin().update("update tblFareRule set ValidDuring = daterange(date '2025-06-27', null) where FareRuleCode = 'BUS_ELECTRONIC_2025'");
    }

    @Test
    @DisplayName("UNI-27 T1 boarding bus A at stop 1 holds 9,750 VND (DR FARE_HOLD) with the ride as source; no login is needed (1.1, 1.2, Q2, Q9)")
    void t1_holdWritesDebitLine() {
        Wallet a = funded(100000);
        long rideId = newRideId();

        FareHoldResult result = rides.holdFare(hold(a, rideId, BUS_A, 1));

        assertThat(result.heldAmountVnd()).isEqualTo(9750L);
        assertThat(result.balanceVnd()).isEqualTo(90250L);
        assertThat(result.replayed()).isFalse();
        assertThat(result.fareRuleId()).isEqualTo(ruleId("BUS_ELECTRONIC_2025"));
        Map<String, Object> line = rideLines(rideId).get(0);
        assertThat(line)
                .containsEntry("ledgerentryid", result.ledgerEntryId())
                .containsEntry("entrytype", "FARE_HOLD")
                .containsEntry("direction", "DR")
                .containsEntry("amountvnd", 9750L)
                .containsEntry("balanceaftervnd", 90250L)
                .containsEntry("rideid", rideId);
        assertThat(((java.sql.Date) line.get("ridebusinessdate")).toLocalDate()).isEqualTo(DAY);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(90250L);
    }

    @Test
    @DisplayName("UNI-27 T2 a hold needs balance of at least 9,750: 9,749 is refused with INSUFFICIENT_BALANCE, exactly 9,750 is held (1.1, Q3 a)")
    void t2_holdBoundary() {
        Wallet short1 = funded(9749);
        Wallet exact = funded(9750);
        long shortRide = newRideId();
        long exactRide = newRideId();

        assertError(() -> rides.holdFare(hold(short1, shortRide, BUS_A, 1)), ErrorCode.INSUFFICIENT_BALANCE);
        FareHoldResult result = rides.holdFare(hold(exact, exactRide, BUS_A, 1));

        assertThat(rideLines(shortRide)).isEmpty();
        assertThat(storedBalance(short1.transitAccountId())).isEqualTo(9749L);
        assertThat(result.balanceVnd()).isZero();
        assertThat(rideLines(exactRide).get(0)).containsEntry("balanceaftervnd", 0L);
    }

    @Test
    @DisplayName("UNI-27 T3 the overdraft limit does not help a hold: balance 5,000 with limit 5,000 still refuses 9,750 (1.1, Q3 a)")
    void t3_overdraftDoesNotCountForHold() {
        Wallet a = funded(5000);
        admin().update("update tblAccountBalance set OverdraftLimitVnd = 5000 where TransitAccountId = ?", a.transitAccountId());
        long rideId = newRideId();

        assertError(() -> rides.holdFare(hold(a, rideId, BUS_A, 1)), ErrorCode.INSUFFICIENT_BALANCE);

        assertThat(rideLines(rideId)).isEmpty();
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(5000L);
    }

    @Test
    @DisplayName("UNI-27 T4 bus 6 km: release = hold 9,750 - (3,000 + 450x6 = 5,700) = 4,050, a CR FARE_RELEASE line, ledger matches (1.3, UP-WAL-06)")
    void t4_releaseIsHoldMinusRealFare() {
        Wallet a = funded(100000);
        long rideId = newRideId();
        FareHoldResult held = rides.holdFare(hold(a, rideId, BUS_A, 1));

        FareReleaseResult released = rides.releaseFare(release(rideId, BUS_A, 1, 2, held.fareRuleId()));

        assertThat(released.releasedAmountVnd()).isEqualTo(4050L);
        assertThat(released.replayed()).isFalse();
        assertThat(released.balanceVnd()).isEqualTo(94300L);
        List<Map<String, Object>> lines = rideLines(rideId);
        assertThat(lines).hasSize(2);
        assertThat(lines.get(1))
                .containsEntry("ledgerentryid", released.ledgerEntryId())
                .containsEntry("entrytype", "FARE_RELEASE")
                .containsEntry("direction", "CR")
                .containsEntry("amountvnd", 4050L)
                .containsEntry("balanceaftervnd", 94300L)
                .containsEntry("rideid", rideId);
        BalanceCheckResult check = ledger.checkBalance(a.transitAccountId());
        assertThat(check.ledgerSumVnd()).isEqualTo(94300L);
        assertThat(check.matches()).isTrue();
    }

    @Test
    @DisplayName("UNI-27 T5 forgetting to alight: with no release call there is no FARE_RELEASE line and the hold stays as the final fare (1.4, UP-WAL-06)")
    void t5_noReleaseWhenNobodyCallsIt() {
        Wallet a = funded(100000);
        long rideId = newRideId();

        rides.holdFare(hold(a, rideId, BUS_A, 1));

        assertThat(rideLines(rideId)).extracting(row -> row.get("entrytype")).containsExactly("FARE_HOLD");
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(90250L);
        BalanceCheckResult check = ledger.checkBalance(a.transitAccountId());
        assertThat(check.ledgerSumVnd()).isEqualTo(90250L);
        assertThat(check.matches()).isTrue();
    }

    @Test
    @DisplayName("UNI-27 T6 alighting at exactly the end of the route used the whole hold: released 0, no ledger line (1.3, 07 B.5)")
    void t6_releaseOfZeroWritesNothing() {
        Wallet a = funded(100000);
        long rideId = newRideId();
        FareHoldResult held = rides.holdFare(hold(a, rideId, BUS_B, 1));

        FareReleaseResult released = rides.releaseFare(release(rideId, BUS_B, 1, 2, held.fareRuleId()));

        assertThat(held.heldAmountVnd()).isEqualTo(5700L);
        assertThat(released.releasedAmountVnd()).isZero();
        assertThat(released.ledgerEntryId()).isNull();
        assertThat(rideLines(rideId)).extracting(row -> row.get("entrytype")).containsExactly("FARE_HOLD");
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(94300L);
    }

    @Test
    @DisplayName("UNI-27 T7 no hold, or a reversed hold, means FARE_HOLD_NOT_FOUND and nothing is written (Q6 (3), (4))")
    void t7_releaseNeedsAnActiveHold() {
        Wallet a = funded(100000);
        long neverHeld = newRideId();
        long reversed = newRideId();
        FareHoldResult held = rides.holdFare(hold(a, reversed, BUS_A, 1));
        ledger.reverseEntry(held.ledgerEntryId(), "giữ nhầm");

        assertError(() -> rides.releaseFare(release(neverHeld, BUS_A, 1, 2, held.fareRuleId())), ErrorCode.FARE_HOLD_NOT_FOUND);
        assertError(() -> rides.releaseFare(release(reversed, BUS_A, 1, 2, held.fareRuleId())), ErrorCode.FARE_HOLD_NOT_FOUND);

        assertThat(rideLines(neverHeld)).isEmpty();
        assertThat(rideLines(reversed)).extracting(row -> row.get("entrytype")).containsExactly("FARE_HOLD", "REVERSAL");
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(100000L);
    }

    @Test
    @DisplayName("UNI-27 T8 a real fare above the hold is refused with FARE_EXCEEDS_HOLD and writes nothing (Q6 (2))")
    void t8_realFareAboveHoldRefused() {
        Wallet a = funded(100000);
        long rideId = newRideId();
        FareHoldResult held = rides.holdFare(hold(a, rideId, BUS_A, 2));

        assertError(() -> rides.releaseFare(release(rideId, BUS_A, 1, 3, held.fareRuleId())), ErrorCode.FARE_EXCEEDS_HOLD);

        assertThat(held.heldAmountVnd()).isEqualTo(7050L);
        assertThat(rideLines(rideId)).extracting(row -> row.get("entrytype")).containsExactly("FARE_HOLD");
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(92950L);
    }

    @Test
    @DisplayName("UNI-27 T9 the release uses the fare rule the hold used, so a price change in between does not change it (Q6, UP-FARE-06)")
    void t9_releaseKeepsTheHoldRule() {
        Wallet a = funded(100000);
        long rideId = newRideId();
        FareHoldResult held = rides.holdFare(hold(a, rideId, BUS_A, 1));
        closeBusRuleAndAddDearerOne();

        FareReleaseResult released = rides.releaseFare(release(rideId, BUS_A, 1, 2, held.fareRuleId()));
        FareHoldResult dearer = rides.holdFare(new HoldFareCommand(a.transitAccountId(), newRideId(), NEXT_DAY, BUS_A, 1, NEXT_DAY));

        assertThat(released.releasedAmountVnd()).isEqualTo(4050L);
        // Fixture of this test: 3,500 + 500 per km over 15 km.
        assertThat(dearer.heldAmountVnd()).isEqualTo(11000L);
        assertThat(dearer.fareRuleId()).isEqualTo(ruleId("FIX_BUS_ELEC"));
    }

    @Test
    @DisplayName("UNI-27 T10 holding the same ride twice writes one line and answers replayed; another amount or another wallet is IDEMPOTENCY_CONFLICT (1.7, Q5 a)")
    void t10_holdIsIdempotent() {
        Wallet a = funded(100000);
        Wallet other = funded(100000);
        long rideId = newRideId();

        FareHoldResult first = rides.holdFare(hold(a, rideId, BUS_A, 1));
        FareHoldResult second = rides.holdFare(hold(a, rideId, BUS_A, 1));

        assertThat(first.replayed()).isFalse();
        assertThat(second.replayed()).isTrue();
        assertThat(second.ledgerEntryId()).isEqualTo(first.ledgerEntryId());
        assertThat(rideLines(rideId)).hasSize(1);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(90250L);
        assertError(() -> rides.holdFare(hold(a, rideId, BUS_A, 2)), ErrorCode.IDEMPOTENCY_CONFLICT);
        assertError(() -> rides.holdFare(hold(other, rideId, BUS_A, 1)), ErrorCode.IDEMPOTENCY_CONFLICT);
        assertThat(rideLines(rideId)).hasSize(1);
        assertThat(storedBalance(other.transitAccountId())).isEqualTo(100000L);
    }

    @Test
    @DisplayName("UNI-27 T11 four simultaneous holds of one ride write exactly one line and are held once (1.7, Q5)")
    void t11_simultaneousHoldsWriteOne() throws Exception {
        Wallet a = funded(100000);
        long rideId = newRideId();
        HoldFareCommand command = hold(a, rideId, BUS_A, 1);

        List<FareHoldResult> results = inParallel(4, () -> rides.holdFare(command));

        assertThat(rideLines(rideId)).hasSize(1);
        assertThat(results).extracting(FareHoldResult::ledgerEntryId).containsOnly(results.get(0).ledgerEntryId());
        assertThat(results.stream().filter(FareHoldResult::replayed).count()).isEqualTo(3L);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(90250L);
        assertThat(ledger.checkBalance(a.transitAccountId()).matches()).isTrue();
    }

    @Test
    @DisplayName("UNI-27 T12 releasing twice writes one line; a later call that computes another amount is IDEMPOTENCY_CONFLICT (1.7, Q5)")
    void t12_releaseIsIdempotent() {
        Wallet a = funded(100000);
        long rideId = newRideId();
        FareHoldResult held = rides.holdFare(hold(a, rideId, BUS_A, 1));
        ReleaseFareCommand command = release(rideId, BUS_A, 1, 2, held.fareRuleId());

        FareReleaseResult first = rides.releaseFare(command);
        FareReleaseResult second = rides.releaseFare(command);

        assertThat(second.replayed()).isTrue();
        assertThat(second.ledgerEntryId()).isEqualTo(first.ledgerEntryId());
        assertThat(second.releasedAmountVnd()).isEqualTo(4050L);
        assertThat(rideLines(rideId)).hasSize(2);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(94300L);
        assertError(() -> rides.releaseFare(release(rideId, BUS_A, 1, 3, held.fareRuleId())), ErrorCode.IDEMPOTENCY_CONFLICT);
        assertThat(rideLines(rideId)).hasSize(2);
    }

    @Test
    @DisplayName("UNI-27 T13 metro charge: 700 m costs 8,595 and 12,500 m costs 18,625, one DR FARE_CHARGE line each (1.5, UP-WAL-07, UNI-24 T1, T2)")
    void t13_chargeWritesTheMetroFare() {
        Wallet a = funded(100000);
        Wallet b = funded(100000);
        long rideA = newRideId();
        long rideB = newRideId();

        FareChargeResult near = rides.chargeFare(charge(a, rideA, 1, 2));
        FareChargeResult far = rides.chargeFare(charge(b, rideB, 1, 12));

        assertThat(near.chargedAmountVnd()).isEqualTo(8595L);
        assertThat(near.balanceVnd()).isEqualTo(91405L);
        assertThat(near.fareRuleId()).isEqualTo(ruleId("METRO_ELECTRONIC_2025"));
        assertThat(rideLines(rideA).get(0))
                .containsEntry("entrytype", "FARE_CHARGE")
                .containsEntry("direction", "DR")
                .containsEntry("amountvnd", 8595L)
                .containsEntry("balanceaftervnd", 91405L)
                .containsEntry("rideid", rideA);
        assertThat(far.chargedAmountVnd()).isEqualTo(18625L);
        assertThat(far.balanceVnd()).isEqualTo(81375L);
    }

    @Test
    @DisplayName("UNI-27 T14 a charge needs balance of at least the fare: 8,594 is refused, exactly 8,595 is charged (1.5, Q3 a)")
    void t14_chargeBoundary() {
        Wallet short1 = funded(8594);
        Wallet exact = funded(8595);
        long shortRide = newRideId();

        assertError(() -> rides.chargeFare(charge(short1, shortRide, 1, 2)), ErrorCode.INSUFFICIENT_BALANCE);
        FareChargeResult result = rides.chargeFare(charge(exact, newRideId(), 1, 2));

        assertThat(rideLines(shortRide)).isEmpty();
        assertThat(storedBalance(short1.transitAccountId())).isEqualTo(8594L);
        assertThat(result.balanceVnd()).isZero();
    }

    @Test
    @DisplayName("UNI-27 T15 charging the same ride twice writes one line; another pair of stations is IDEMPOTENCY_CONFLICT (1.5, 1.7, Q5)")
    void t15_chargeIsOnce() {
        Wallet a = funded(100000);
        long rideId = newRideId();

        FareChargeResult first = rides.chargeFare(charge(a, rideId, 1, 2));
        FareChargeResult second = rides.chargeFare(charge(a, rideId, 1, 2));

        assertThat(second.replayed()).isTrue();
        assertThat(second.ledgerEntryId()).isEqualTo(first.ledgerEntryId());
        assertThat(rideLines(rideId)).hasSize(1);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(91405L);
        assertError(() -> rides.chargeFare(charge(a, rideId, 1, 12)), ErrorCode.IDEMPOTENCY_CONFLICT);
        assertThat(rideLines(rideId)).hasSize(1);
    }

    @Test
    @DisplayName("UNI-27 T16 account states: unknown wallet 404, suspended wallet 422, empty wallet INSUFFICIENT_BALANCE, and a release still works after the wallet is suspended (Q9)")
    void t16_accountStates() {
        UUID unknown = UUID.randomUUID();
        Wallet suspended = newWallet("SUSPENDED");
        topUpThroughLedger(suspended.transitAccountId(), 100000);
        Wallet empty = newWallet("ACTIVE");
        Wallet later = funded(100000);
        long laterRide = newRideId();
        FareHoldResult held = rides.holdFare(hold(later, laterRide, BUS_A, 1));
        admin().update("update tblTransitAccount set Status = 'SUSPENDED' where TransitAccountId = ?", later.transitAccountId());

        assertError(() -> rides.holdFare(new HoldFareCommand(unknown, newRideId(), DAY, BUS_A, 1, DAY)), ErrorCode.WALLET_NOT_FOUND);
        assertError(() -> rides.chargeFare(new ChargeFareCommand(unknown, newRideId(), DAY, METRO, 1, 2, DAY)), ErrorCode.WALLET_NOT_FOUND);
        assertError(() -> rides.holdFare(hold(suspended, newRideId(), BUS_A, 1)), ErrorCode.WALLET_NOT_ACTIVE);
        assertError(() -> rides.chargeFare(charge(suspended, newRideId(), 1, 2)), ErrorCode.WALLET_NOT_ACTIVE);
        assertError(() -> rides.holdFare(hold(empty, newRideId(), BUS_A, 1)), ErrorCode.INSUFFICIENT_BALANCE);
        FareReleaseResult released = rides.releaseFare(release(laterRide, BUS_A, 1, 2, held.fareRuleId()));

        assertThat(released.releasedAmountVnd()).isEqualTo(4050L);
        assertThat(ledgerRows(suspended.transitAccountId())).hasSize(1);
        assertThat(ledgerRows(empty.transitAccountId())).isEmpty();
    }

    @Test
    @DisplayName("UNI-27 T17 top-up, hold, release and charge in a row: balances 100,000, 90,250, 94,300, 85,705 and the ledger matches (srs-05 §3.2, 1.6)")
    void t17_balanceEqualsLedgerAfterTheWholeCycle() {
        Wallet a = newWallet("ACTIVE");
        topUpThroughLedger(a.transitAccountId(), 100000);
        long busRide = newRideId();
        long metroRide = newRideId();

        FareHoldResult held = rides.holdFare(hold(a, busRide, BUS_A, 1));
        rides.releaseFare(release(busRide, BUS_A, 1, 2, held.fareRuleId()));
        rides.chargeFare(charge(a, metroRide, 1, 2));

        assertThat(ledgerRows(a.transitAccountId())).extracting(row -> row.get("balanceaftervnd"))
                .containsExactly(100000L, 90250L, 94300L, 85705L);
        assertThat(storedBalance(a.transitAccountId())).isEqualTo(85705L);
        BalanceCheckResult check = ledger.checkBalance(a.transitAccountId());
        assertThat(check.ledgerSumVnd()).isEqualTo(85705L);
        assertThat(check.matches()).isTrue();
    }

    // ----- helpers -----

    // A wallet whose ledger starts with a top-up of the given amount.
    private Wallet funded(long amountVnd) {
        Wallet wallet = newWallet("ACTIVE");
        topUpThroughLedger(wallet.transitAccountId(), amountVnd);
        return wallet;
    }

    private static long newRideId() {
        return ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE / 2);
    }

    private static HoldFareCommand hold(Wallet wallet, long rideId, int variant, int boardingSeq) {
        return new HoldFareCommand(wallet.transitAccountId(), rideId, DAY, variant, boardingSeq, DAY);
    }

    private static ReleaseFareCommand release(long rideId, int variant, int boardingSeq, int alightingSeq, int fareRuleId) {
        return new ReleaseFareCommand(rideId, DAY, variant, boardingSeq, alightingSeq, fareRuleId);
    }

    private static ChargeFareCommand charge(Wallet wallet, long rideId, int fromSeq, int toSeq) {
        return new ChargeFareCommand(wallet.transitAccountId(), rideId, DAY, METRO, fromSeq, toSeq, DAY);
    }

    private static void assertError(ThrowingCallable call, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOf(AppException.class).extracting("errorCode").isEqualTo(code);
    }

    private int ruleId(String fareRuleCode) {
        return admin().queryForObject("select FareRuleId from tblFareRule where FareRuleCode = ?", Integer.class, fareRuleCode);
    }

    private List<Map<String, Object>> rideLines(long rideId) {
        return admin().queryForList("select * from tblLedgerEntry where RideId = ? order by LedgerEntryId", rideId);
    }

    // Closes the electronic bus rule from 29/10 and opens a dearer one from that day (3,500 + 500 per km), as a price change does.
    private void closeBusRuleAndAddDearerOne() {
        admin().update("update tblFareRule set ValidDuring = daterange(date '2025-06-27', date '2026-10-29') where FareRuleCode = 'BUS_ELECTRONIC_2025'");
        admin().update("insert into tblFareRule (FareRuleCode, ModeId, PaymentClass, BaseFareVnd, PerKmVnd, DistanceBasis, RoundingMode, "
                + "RoundingUnitVnd, ValidDuring, LegalDocumentId, Status, CreatedBy, UpdatedBy) "
                + "select 'FIX_BUS_ELEC', ModeId, PaymentClass, 3500, 500, DistanceBasis, RoundingMode, RoundingUnitVnd, "
                + "daterange(date '2026-10-29', null), LegalDocumentId, Status, CreatedBy, UpdatedBy "
                + "from tblFareRule where FareRuleCode = 'BUS_ELECTRONIC_2025'");
    }
}
