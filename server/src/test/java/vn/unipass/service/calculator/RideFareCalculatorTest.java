package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** UNI-27 TEST.md U1 to U7: the pure rules of hold, release and charge, no Spring and no database. */
class RideFareCalculatorTest {

    @Test
    @DisplayName("UNI-27 U1 bus 6 km: hold 9,750 minus the real fare 5,700 (3,000 + 450x6) releases 4,050 (srs-05 §4)")
    void u1_releaseIsHoldMinusRealFare() {
        assertThat(RideFareCalculator.releaseAmount(9750, 5700)).isEqualTo(4050L);
    }

    @Test
    @DisplayName("UNI-27 U2 a real fare equal to the hold releases 0 (07 B.5)")
    void u2_wholeHoldUsedReleasesZero() {
        assertThat(RideFareCalculator.releaseAmount(5700, 5700)).isZero();
    }

    @Test
    @DisplayName("UNI-27 U3 a real fare above the hold is refused with FARE_EXCEEDS_HOLD, never a negative release (Q6 (2))")
    void u3_realFareAboveHoldRefused() {
        AppException error = assertThrows(AppException.class, () -> RideFareCalculator.releaseAmount(7050, 9750));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.FARE_EXCEEDS_HOLD);
    }

    @Test
    @DisplayName("UNI-27 U4 a balance equal to the amount covers it (Q3 a)")
    void u4_exactBalanceCovers() {
        assertDoesNotThrow(() -> RideFareCalculator.requireCovers(9750, 9750));
    }

    @Test
    @DisplayName("UNI-27 U5 a balance 1 VND short is refused with INSUFFICIENT_BALANCE (UP-WAL-05)")
    void u5_oneDongShortRefused() {
        AppException error = assertThrows(AppException.class, () -> RideFareCalculator.requireCovers(9749, 9750));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
    }

    @Test
    @DisplayName("UNI-27 U6 balance 5,000 does not cover 9,750; there is no overdraft input that could make it (Q3 a)")
    void u6_noOverdraftHelp() {
        AppException error = assertThrows(AppException.class, () -> RideFareCalculator.requireCovers(5000, 9750));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.INSUFFICIENT_BALANCE);
    }

    @Test
    @DisplayName("UNI-27 U7a a repeated call with the amount already written is not a conflict (Q5 a)")
    void u7a_sameAmountIsAReplay() {
        assertDoesNotThrow(() -> RideFareCalculator.requireSameAmount(4050, 4050));
    }

    @Test
    @DisplayName("UNI-27 U7b a repeated call that computes another amount, even 0, is IDEMPOTENCY_CONFLICT (Q5 a)")
    void u7b_otherAmountIsAConflict() {
        AppException error = assertThrows(AppException.class, () -> RideFareCalculator.requireSameAmount(4050, 0));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.IDEMPOTENCY_CONFLICT);
    }
}
