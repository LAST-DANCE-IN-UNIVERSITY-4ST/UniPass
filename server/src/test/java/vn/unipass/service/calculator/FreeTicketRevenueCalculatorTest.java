package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.domain.clearing.FreeTicketMonthFigures;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * UNI-99 TEST.md U1–U4: the revenue of the free-ticket riders of one month, without Spring or a database.
 * Source: .vibe/UNI-99/SPECS.md Q4–Q8, Q10, Q15; QĐ 3316 mục 3.3.
 */
class FreeTicketRevenueCalculatorTest {

    // Priority month price of the seed (UNI-99 Q6a (b)).
    private static final long PRIORITY_PRICE = 250_000L;

    @Test
    @DisplayName("U1 3 free riders over 30,000 m and 2 month-pass riders over 40,000 m at 250,000: 125,000 per free rider, 375,000 in total (Q15)")
    void u1_sampleOfTheOperator() {
        FreeTicketMonthFigures figures = FreeTicketRevenueCalculator.calculate(30_000, 3, 40_000, 2, PRIORITY_PRICE);

        assertThat(figures.valuePerTicketVnd()).isEqualTo(125_000L);
        assertThat(figures.totalVnd()).isEqualTo(375_000L);
        assertThat(figures.avgDistanceFreeM()).isEqualTo(10_000L);
        assertThat(figures.avgDistanceMonthPassM()).isEqualTo(20_000L);
    }

    @Test
    @DisplayName("U2 10,000 m over 3 free riders: only the last step rounds, down to the VND: 41,666 per rider and 124,998 in total (Q7)")
    void u2_roundsDownOnlyAtTheEnd() {
        FreeTicketMonthFigures figures = FreeTicketRevenueCalculator.calculate(10_000, 3, 40_000, 2, PRIORITY_PRICE);

        // 10,000 × 2 × 250,000 ÷ (3 × 40,000) = 41,666.67, cut to 41,666; the total is that value times 3 (Q7).
        assertThat(figures.valuePerTicketVnd()).isEqualTo(41_666L);
        assertThat(figures.totalVnd()).isEqualTo(124_998L);
    }

    @Test
    @DisplayName("U3 free riders but nobody on a month pass is refused with FREE_SUBSIDY_COHORT_EMPTY, never a division by zero or a silent 0 (Q10)")
    void u3_noMonthPassRiders() {
        assertThatThrownBy(() -> FreeTicketRevenueCalculator.calculate(30_000, 3, 0, 0, PRIORITY_PRICE))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode()).isEqualTo(ErrorCode.FREE_SUBSIDY_COHORT_EMPTY);
    }

    @Test
    @DisplayName("U4 no free rider: value and total are 0 and the month-pass side is not needed (Q10)")
    void u4_noFreeRiders() {
        FreeTicketMonthFigures figures = FreeTicketRevenueCalculator.calculate(0, 0, 0, 0, PRIORITY_PRICE);

        assertThat(figures.valuePerTicketVnd()).isZero();
        assertThat(figures.totalVnd()).isZero();
    }

    @Test
    @DisplayName("U4b a negative input is a defect, not a rider count (money is integer VND)")
    void u4b_negativeInputIsRefused() {
        assertThatThrownBy(() -> FreeTicketRevenueCalculator.calculate(-1, 1, 1, 1, PRIORITY_PRICE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
