package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.unipass.enums.AllocationStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** UNI-30 TEST.md U1, U2, U5, U7: the money and bookkeeping rules of an order. No Spring, no database. */
class TicketOrderCalculatorTest {

    private static final UUID ACCOUNT = UUID.fromString("00000000-0000-7000-8000-000000000001");

    @ParameterizedTest(name = "U1 {0} x {1} = {2}")
    @CsvSource({"3, 50000, 150000", "1, 250000, 250000"})
    @DisplayName("UNI-30 U1a a line amount is quantity times unit price (06 §4.3; prices from 02 §3)")
    void u1a_lineAmount(int quantity, long unitPriceVnd, long expected) {
        assertThat(TicketOrderCalculator.lineAmount(quantity, unitPriceVnd)).isEqualTo(expected);
    }

    @Test
    @DisplayName("UNI-30 U1b a line amount past the long range is INVALID_MONEY_AMOUNT, not a wrong number (06 §4.3)")
    void u1b_lineAmountOverflow() {
        AppException error = assertThrows(AppException.class, () -> TicketOrderCalculator.lineAmount(2, Long.MAX_VALUE));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INVALID_MONEY_AMOUNT);
    }

    @Test
    @DisplayName("UNI-30 U2a the subtotal adds the lines and the total is subtotal minus discount (06 §4.2)")
    void u2a_subtotalAndTotal() {
        assertThat(TicketOrderCalculator.subtotal(List.of(50_000L, 200_000L))).isEqualTo(250_000L);
        assertThat(TicketOrderCalculator.total(250_000L, 0L)).isEqualTo(250_000L);
        assertThat(TicketOrderCalculator.total(250_000L, 50_000L)).isEqualTo(200_000L);
    }

    @Test
    @DisplayName("UNI-30 U2b a discount above the subtotal is INVALID_MONEY_AMOUNT (06 §4.2 CK Total)")
    void u2b_discountAboveSubtotal() {
        AppException error = assertThrows(AppException.class, () -> TicketOrderCalculator.total(250_000L, 250_001L));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INVALID_MONEY_AMOUNT);
    }

    @ParameterizedTest(name = "U5 {0} starts {1}")
    @CsvSource({"PRORATA_DTI, PENDING", "DIRECT_TO_SCOPE_ROUTE, PENDING", "NONE, NOT_REQUIRED"})
    @DisplayName("UNI-30 U5 a new ticket is PENDING in allocation unless its product is not allocated (Q9 a)")
    void u5_initialAllocation(String allocationMethod, AllocationStatus expected) {
        assertThat(TicketOrderCalculator.initialAllocationStatus(allocationMethod)).isEqualTo(expected);
    }

    @Test
    @DisplayName("UNI-30 U7 the create-order fingerprint does not depend on the order of the lines, and changes with the quantity (UNI-29 Q7 a)")
    void u7_fingerprint() {
        var day = new TicketOrderCalculator.Line("MULTI_DAY", 1);
        var month = new TicketOrderCalculator.Line("MULTI_MONTH", 1);
        var twoDays = new TicketOrderCalculator.Line("MULTI_DAY", 2);

        String expected = "00000000-0000-7000-8000-000000000001|MULTI_DAY:1,MULTI_MONTH:1";
        assertThat(TicketOrderCalculator.createFingerprint(ACCOUNT, List.of(day, month))).isEqualTo(expected);
        assertThat(TicketOrderCalculator.createFingerprint(ACCOUNT, List.of(month, day))).isEqualTo(expected);
        assertThat(TicketOrderCalculator.createFingerprint(ACCOUNT, List.of(twoDays, month))).isNotEqualTo(expected);
    }
}
