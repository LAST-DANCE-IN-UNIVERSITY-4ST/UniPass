package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-91 TEST.md U17 to U20, U22: ranking score as integer micro-minutes, lower is better (SPECS 1.14, Q13). */
class JourneyScoreCalculatorTest {

    // Q13: in-vehicle 1, wait 2, walk 2, transfer 15 (minutes), cost 3,891 micro-minutes per VND (1 minute = 257 VND), low wallet 150 %.
    private static final JourneyScoreCalculator.Weights W =
            new JourneyScoreCalculator.Weights(1_000_000, 2_000_000, 2_000_000, 15_000_000, 3_891, 150);

    private static long score(int inVehicle, int wait, int walk, int transfers, long fare, int priorityPct, boolean lowWallet) {
        return JourneyScoreCalculator.disutility(inVehicle, wait, walk, transfers, fare, priorityPct, lowWallet, W);
    }

    @Test
    @DisplayName("U17 Q13: ten minutes on the vehicle and nothing else is 10,000,000")
    void inVehicleOnly() {
        assertThat(score(10, 0, 0, 0, 0, 100, false)).isEqualTo(10_000_000L);
    }

    @Test
    @DisplayName("U18 Q13: one wait minute + one walk minute + one transfer = 2,000,000 + 2,000,000 + 15,000,000")
    void waitWalkTransfer() {
        assertThat(score(0, 1, 1, 1, 0, 100, false)).isEqualTo(19_000_000L);
    }

    @Test
    @DisplayName("U19 Q13: a fare of 1,000 VND at the balanced priority is 3,891,000")
    void fareBalanced() {
        assertThat(score(0, 0, 0, 0, 1_000, 100, false)).isEqualTo(3_891_000L);
    }

    @Test
    @DisplayName("U20 Q13: the fare weight is x0.5 fastest, x2 saver, x1.5 on a low wallet")
    void priorityAndLowWallet() {
        assertThat(score(0, 0, 0, 0, 1_000, 50, false)).isEqualTo(1_945_500L);
        assertThat(score(0, 0, 0, 0, 1_000, 200, false)).isEqualTo(7_782_000L);
        assertThat(score(0, 0, 0, 0, 1_000, 100, true)).isEqualTo(5_836_500L);
    }

    @Test
    @DisplayName("a rider with a pass (fare 0) is ranked by time and transfers only")
    void zeroFareIgnoresPriority() {
        assertThat(score(20, 3, 0, 0, 0, 50, false)).isEqualTo(score(20, 3, 0, 0, 0, 200, true));
    }

    @Test
    @DisplayName("U22: the score is an integer (long), never a float, and a large fare does not overflow")
    void integerAndNoOverflow() throws NoSuchMethodException {
        assertThat(JourneyScoreCalculator.class.getMethod("disutility", int.class, int.class, int.class, int.class, long.class,
                int.class, boolean.class, JourneyScoreCalculator.Weights.class).getReturnType()).isEqualTo(long.class);
        assertThat(score(0, 0, 0, 0, 1_000_000L, 200, true)).isEqualTo(1_000_000L * 3_891 * 200 * 150 / 10_000);
    }
}
