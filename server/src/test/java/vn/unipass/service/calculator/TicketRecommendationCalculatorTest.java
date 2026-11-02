package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.enums.FareRoundingMode;

/**
 * UNI-37 TEST.md U1 to U4: pure rules, no Spring, no I/O. The Baseline formula itself is
 * {@link DtiAllocationCalculator#weightMilli} and {@link FareCalculator#toVnd} (one formula, one place; auto-review
 * round 1 F1) — U1/U2 here confirm the service composes those two correctly for the Baseline use, not a second copy.
 */
class TicketRecommendationCalculatorTest {

    @Test
    @DisplayName("U1 weightMilli+toVnd of 1 boarding, 700 m at metro rates is 8,595,000 milli, 8,595đ (locked)")
    void u1_lockedEightThousandFiveNinetyFive() {
        long milli = DtiAllocationCalculator.weightMilli(1, 700, 8000, 850);
        assertThat(milli).isEqualTo(8_595_000L);
        assertThat(FareCalculator.toVnd(milli, FareRoundingMode.NONE, 1)).isEqualTo(8_595L);
    }

    @Test
    @DisplayName("U2 weightMilli+toVnd of 60 boardings, 540,000 m at metro rates is 939,000,000 milli, 939,000đ (T1)")
    void u2_sixtyBoardingsNoRoundingLoss() {
        long milli = DtiAllocationCalculator.weightMilli(60, 540_000, 8000, 850);
        assertThat(milli).isEqualTo(939_000_000L);
        assertThat(FareCalculator.toVnd(milli, FareRoundingMode.NONE, 1)).isEqualTo(939_000L);
    }

    @Test
    @DisplayName("U3 scaledCandidateCostVnd multiplies by ceil(observationDays / validityDays) (SPECS §2.5a)")
    void u3_scaledByRequiredCount() {
        assertThat(TicketRecommendationCalculator.scaledCandidateCostVnd(50_000, 1, 30)).isEqualTo(1_500_000L);
        assertThat(TicketRecommendationCalculator.scaledCandidateCostVnd(200_000, 7, 30)).isEqualTo(1_000_000L);
        assertThat(TicketRecommendationCalculator.scaledCandidateCostVnd(500_000, 30, 30)).isEqualTo(500_000L);
    }

    @Test
    @DisplayName("U4 estimatedSaving floors at 0 when the cheapest candidate is not actually cheaper")
    void u4_floorsAtZero() {
        assertThat(TicketRecommendationCalculator.estimatedSaving(400_000, 500_000)).isEqualTo(0L);
    }
}
