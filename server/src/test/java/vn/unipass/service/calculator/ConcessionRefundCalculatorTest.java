package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.unipass.service.calculator.DtiAllocationCalculator.MonthShare;
import vn.unipass.service.calculator.DtiAllocationCalculator.MonthWindow;

/**
 * UNI-90 TEST.md TR-01 to TR-05, TR-10: pure rules of the concession refund, no Spring, no I/O.
 * Every expected number comes from .vibe/UNI-90/SPECS.md section 4c (examples A, B, C) or the human's answer of 17/11/2026.
 */
class ConcessionRefundCalculatorTest {

    private static OffsetDateTime at(String date) {
        return OffsetDateTime.of(LocalDate.parse(date).atTime(8, 0), ZoneOffset.ofHours(7));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "TR-01 example A         | 100000 | 9  | 30 | false | 30000",
            "TR-05 rounding down     | 100000 | 20 | 30 | false | 66666",
            "TR-03 example B         | 100000 | 27 | 30 | false | 90000",
            "TR-04 example C         | 100000 | 0  | 30 | true  | 100000",
            "TR-10 free group, ISSUED | 200000 | 0  | 30 | true  | 200000"
    })
    @DisplayName("refundVnd follows SPECS 4c rule 2 and rounds down")
    void refundVnd(String id, long difference, int days, int validity, boolean notYetActivated, long expected) {
        assertThat(ConcessionRefundCalculator.refundVnd(difference, days, validity, notYetActivated)).isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
            "TR-01 example A          | 2026-10-20 | 30 | 2026-11-10 | 9",
            "TR-03 example B          | 2026-10-25 | 30 | 2026-10-28 | 27",
            "TR-06 after the last day | 2026-10-01 | 30 | 2026-11-05 | 0"
    })
    @DisplayName("daysFromApproval counts the approval day and the days after it, up to the last day of validity")
    void daysFromApproval(String id, LocalDate activation, int validity, LocalDate approval, int expected) {
        assertThat(ConcessionRefundCalculator.daysFromApproval(activation, validity, approval)).isEqualTo(expected);
    }

    @Test
    @DisplayName("TR-02 example A: the refund is taken from the month of 11/2026 only, so October keeps 80,000 and November gets 90,000")
    void refundIsTakenFromTheMonthsAfterApproval() {
        List<MonthWindow> windows = DtiAllocationCalculator.monthlyWindows(at("2026-10-20"), (short) 30);
        List<MonthShare> price = DtiAllocationCalculator.splitByDays(200_000, windows);
        List<MonthShare> refund = ConcessionRefundCalculator.refundShareByWindow(30_000, windows, LocalDate.parse("2026-11-10"));

        assertThat(ConcessionRefundCalculator.netWindowAmountVnd(price.get(0).amountVnd(), refund.get(0).amountVnd())).isEqualTo(80_000L);
        assertThat(ConcessionRefundCalculator.netWindowAmountVnd(price.get(1).amountVnd(), refund.get(1).amountVnd())).isEqualTo(90_000L);
    }

    @Test
    @DisplayName("TR-03 example B: 90,000 is split by days 4 and 23 into 13,333 and 76,667")
    void refundSplitAcrossTwoMonths() {
        List<MonthWindow> windows = DtiAllocationCalculator.monthlyWindows(at("2026-10-25"), (short) 30);
        List<MonthShare> refund = ConcessionRefundCalculator.refundShareByWindow(90_000, windows, LocalDate.parse("2026-10-28"));

        assertThat(refund).extracting(MonthShare::amountVnd).containsExactly(13_333L, 76_667L);
    }

    @Test
    @DisplayName("TR-04 example C: 100,000 of a pass not yet tapped is split over its two months and adds up to 100,000")
    void refundOfAPassNotYetTappedAddsUp() {
        List<MonthWindow> windows = DtiAllocationCalculator.monthlyWindows(at("2026-11-12"), (short) 30);
        List<MonthShare> refund = ConcessionRefundCalculator.refundShareByWindow(100_000, windows, null);

        assertThat(refund).hasSize(2);
        assertThat(refund.stream().mapToLong(MonthShare::amountVnd).sum()).isEqualTo(100_000L);
    }

    @Test
    @DisplayName("A refund share above the window amount is cut to the window amount, never negative")
    void netIsNeverNegative() {
        assertThat(ConcessionRefundCalculator.netWindowAmountVnd(50_000, 60_000)).isZero();
    }

    @Test
    @DisplayName("The difference is the standard price minus the concession price and never below zero")
    void differenceIsNeverNegative() {
        assertThat(ConcessionRefundCalculator.differenceVnd(200_000, 100_000)).isEqualTo(100_000L);
        assertThat(ConcessionRefundCalculator.differenceVnd(100_000, 200_000)).isZero();
    }

    @Test
    @DisplayName("More refund days than validity days is refused")
    void moreDaysThanValidityIsRefused() {
        assertThatThrownBy(() -> ConcessionRefundCalculator.refundVnd(100_000, 31, 30, false)).isInstanceOf(IllegalArgumentException.class);
    }
}
