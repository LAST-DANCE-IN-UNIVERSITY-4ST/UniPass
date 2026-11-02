package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-100 TEST.md U1: Ring-1 waiver window. */
class Ring1WaiverCalculatorTest {

    @Test
    @DisplayName("UNI-100 U1 Ring1 waiver active 2026-07-01 through 2027-06-30")
    void U1_ring1Window() {
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", LocalDate.of(2026, 7, 1))).isTrue();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", LocalDate.of(2027, 6, 30))).isTrue();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", LocalDate.of(2026, 6, 30))).isFalse();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "RING1", LocalDate.of(2027, 7, 1))).isFalse();
        assertThat(Ring1WaiverCalculator.qualifiesForRing1Waiver(true, "OUTSIDE", LocalDate.of(2026, 8, 1))).isFalse();
    }

    @Test
    @DisplayName("UNI-100 U2 weight milli oracle 8595000 for 700m metro electronic")
    void U2_weightMilli() {
        long weight = DtiAllocationCalculator.weightMilli(1, 700, 8000, 850);
        assertThat(weight).isEqualTo(8_595_000L);
    }
}
