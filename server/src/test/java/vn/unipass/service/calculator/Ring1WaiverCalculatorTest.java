package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-100 TEST.md U1: Ring-1 waiver window + tourist exclusion (UP-RIDE-07). */
class Ring1WaiverCalculatorTest {

    @Test
    @DisplayName("UNI-90 U9, U10: waiver needs both ends RING1, window 2026-07-01 through 2027-06-30, subsidised, not tourist")
    void U1_ring1WholeTripInWindow() {
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", "RING1", LocalDate.of(2026, 7, 1), false)).isTrue();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", "RING1", LocalDate.of(2027, 6, 30), false)).isTrue();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", "RING1", LocalDate.of(2026, 6, 30), false)).isFalse();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", "RING1", LocalDate.of(2027, 7, 1), false)).isFalse();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "OUTSIDE", "RING1", LocalDate.of(2026, 8, 1), false)).isFalse();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", "OUTSIDE", LocalDate.of(2026, 8, 1), false)).isFalse();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(false, "RING1", "RING1", LocalDate.of(2026, 8, 1), false)).isFalse();
    }

    @Test
    @DisplayName("UNI-90 U11, UP-RIDE-07: tourist bus excluded even when subsidised and both ends RING1 in window")
    void touristBusExcluded() {
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", "RING1", LocalDate.of(2026, 8, 1), true)).isFalse();
    }

    @Test
    @DisplayName("UNI-100 U2 weight milli oracle 8595000 for 700m metro electronic")
    void U2_weightMilli() {
        long weight = DtiAllocationCalculator.weightMilli(1, 700, 8000, 850);
        assertThat(weight).isEqualTo(8_595_000L);
    }
}
