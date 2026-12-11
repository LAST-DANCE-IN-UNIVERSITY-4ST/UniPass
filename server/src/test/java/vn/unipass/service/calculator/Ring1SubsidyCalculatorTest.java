package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * UNI-99 TEST.md U5–U7: the state-paid amount of one Ring 1 waived bus ride, without Spring or a database.
 * Source: .vibe/UNI-99/SPECS.md Q3a, Q3b-1; CLAUDE.md "Fare = flag fall + distance × price per km. Bus 3,000 + 450/km".
 */
class Ring1SubsidyCalculatorTest {

    // Electronic bus rule of CLAUDE.md.
    private static final int BUS_BASE_FARE = 3_000;
    private static final int BUS_PER_KM = 450;

    @Test
    @DisplayName("U5 a 6 km ride is 3,000 + 450 × 6 = 5,700 VND")
    void u5_sixKilometres() {
        assertThat(Ring1SubsidyCalculator.rideSubsidyVnd(BUS_BASE_FARE, BUS_PER_KM, 6_000)).isEqualTo(5_700L);
    }

    @Test
    @DisplayName("U6 a 1,234 m ride is 3,555 VND: 3,555.3 cut below 1 VND, never rounded up to 4,000 as a cash fare is (Q3a, Q3b-1)")
    void u6_notRoundedUp() {
        assertThat(Ring1SubsidyCalculator.rideSubsidyVnd(BUS_BASE_FARE, BUS_PER_KM, 1_234)).isEqualTo(3_555L);
    }

    @Test
    @DisplayName("U7 a ride with no distance or no price is refused with RING1_SUBSIDY_RIDE_INCOMPLETE, never counted as 0 (Q3a)")
    void u7_incompleteRideIsRefused() {
        for (Integer[] inputs : new Integer[][] {{null, BUS_PER_KM, 1_000}, {BUS_BASE_FARE, null, 1_000}, {BUS_BASE_FARE, BUS_PER_KM, null}}) {
            assertThatThrownBy(() -> Ring1SubsidyCalculator.rideSubsidyVnd(inputs[0], inputs[1], inputs[2]))
                    .isInstanceOf(AppException.class)
                    .extracting(exception -> ((AppException) exception).getErrorCode()).isEqualTo(ErrorCode.RING1_SUBSIDY_RIDE_INCOMPLETE);
        }
    }
}
