package vn.unipass.domain.ledger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;

/** UNI-26 TEST.md U1 to U6: the pure rules of the ledger, no Spring and no database. */
class LedgerDomainTest {

    @Test
    @DisplayName("UNI-26 U1a CR adds to the wallet (+1) and its reversal direction is DR (05 §4.5)")
    void u1a_creditAddsAndReversesToDebit() {
        assertThat(LedgerDirection.CR.sign()).isEqualTo(1);
        assertThat(LedgerDirection.CR.opposite()).isEqualTo(LedgerDirection.DR);
    }

    @Test
    @DisplayName("UNI-26 U1b DR takes from the wallet (-1) and its reversal direction is CR (05 §4.5)")
    void u1b_debitTakesAndReversesToCredit() {
        assertThat(LedgerDirection.DR.sign()).isEqualTo(-1);
        assertThat(LedgerDirection.DR.opposite()).isEqualTo(LedgerDirection.CR);
    }

    @ParameterizedTest(name = "U2 {0} can be reversed")
    @EnumSource(value = LedgerEntryType.class, names = "REVERSAL", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("UNI-26 U2a every entry type except REVERSAL can be reversed (Q4 (1))")
    void u2a_everythingButReversalIsReversible(LedgerEntryType type) {
        assertThat(type.isReversible()).isTrue();
    }

    @Test
    @DisplayName("UNI-26 U2b a REVERSAL cannot be reversed (Q4 (1))")
    void u2b_reversalIsNotReversible() {
        assertThat(LedgerEntryType.REVERSAL.isReversible()).isFalse();
    }

    @Test
    @DisplayName("UNI-26 U3a two sources at once are refused (V09 CK_tblLedgerEntry_Source)")
    void u3a_twoSourcesRefused() {
        assertThrows(IllegalArgumentException.class,
                () -> new LedgerSource(5L, LocalDate.of(2026, 10, 28), null, UUID.randomUUID(), null));
    }

    @Test
    @DisplayName("UNI-26 U3b a ride source without its date, and a date without a ride, are refused (V09)")
    void u3b_rideAndDateGoTogether() {
        assertThrows(IllegalArgumentException.class, () -> new LedgerSource(5L, null, null, null, null));
        assertThrows(IllegalArgumentException.class, () -> new LedgerSource(null, LocalDate.of(2026, 10, 28), null, UUID.randomUUID(), null));
    }

    @Test
    @DisplayName("UNI-26 U3c one source of each kind is accepted and keeps its value (V09)")
    void u3c_oneSourceAccepted() {
        UUID id = UUID.randomUUID();

        assertThat(LedgerSource.ofPayment(id).paymentId()).isEqualTo(id);
        assertThat(LedgerSource.ofTicketOrder(id).ticketOrderId()).isEqualTo(id);
        assertThat(LedgerSource.ofRideAdjustment(id).rideAdjustmentId()).isEqualTo(id);
        assertThat(LedgerSource.ofRide(5L, LocalDate.of(2026, 10, 28)).rideId()).isEqualTo(5L);
    }

    @ParameterizedTest(name = "U4 balance {0} ledger {1}: matches={2} difference={3}")
    @CsvSource({"100000, 100000, true, 0", "100007, 100000, false, 7", "0, 0, true, 0", "0, 100000, false, -100000"})
    @DisplayName("UNI-26 U4 the check matches only when equal and the difference is balance minus ledger sum (Q6 a, D4)")
    void u4_balanceCheck(long balance, long ledgerSum, boolean matches, long difference) {
        BalanceCheckResult result = BalanceCheckResult.of(UUID.randomUUID(), balance, ledgerSum);

        assertThat(result.matches()).isEqualTo(matches);
        assertThat(result.differenceVnd()).isEqualTo(difference);
    }

    @ParameterizedTest(name = "U5 {0} is {1} in Vietnam")
    @CsvSource({"2026-10-27T16:59:59.999Z, 2026-10-27", "2026-10-27T17:00:00Z, 2026-10-28", "2026-10-28T00:00:00Z, 2026-10-28"})
    @DisplayName("UNI-26 U5 the business date is the Asia/Ho_Chi_Minh date: Vietnam midnight is 17:00 UTC (Q9)")
    void u5_businessDateInVietnam(Instant postedAt, LocalDate expected) {
        assertThat(LedgerBusinessDate.of(postedAt)).isEqualTo(expected);
    }

    @Test
    @DisplayName("UNI-26 U6 a difference that does not fit a long throws instead of returning a wrong number (1.4)")
    void u6_differenceOverflowThrows() {
        assertThrows(ArithmeticException.class, () -> BalanceCheckResult.of(UUID.randomUUID(), Long.MAX_VALUE, -1));
    }
}
