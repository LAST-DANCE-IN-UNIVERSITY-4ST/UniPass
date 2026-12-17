package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.enums.FareRoundingMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** UNI-24 TEST.md U1 to U8: the single-ride fare formula in integers (srs-04 UP-FARE-01..04, 07 §4.4 C). */
class FareCalculatorTest {

    @Test
    @DisplayName("UNI-24 U1 metro 8,000 + 850 per km over 700 m is 8,595 VND")
    void u1_metroSevenHundredMetres() {
        long fare = FareCalculator.fareVnd(8000, 850, 700, FareRoundingMode.NONE, 1);

        assertThat(fare).isEqualTo(8595); // UP-FARE-04
    }

    @Test
    @DisplayName("UNI-24 U2 metro over 12,500 m is 18,625 VND")
    void u2_metroTwelveAndHalfKm() {
        long fare = FareCalculator.fareVnd(8000, 850, 12500, FareRoundingMode.NONE, 1);

        assertThat(fare).isEqualTo(18625); // UP-FARE-04
    }

    @Test
    @DisplayName("UNI-24 U3 bus 3,000 + 450 per km over 1,000 m rounded up to 1,000 VND is 4,000 VND")
    void u3_busCashOneKm() {
        long fare = FareCalculator.fareVnd(3000, 450, 1000, FareRoundingMode.CEIL, 1000);

        assertThat(fare).isEqualTo(4000); // UP-FARE-04
    }

    @Test
    @DisplayName("UNI-24 U4 bus over 1,234 m with no rounding cuts 3,555.3 to 3,555 VND")
    void u4_partBelowOneVndIsCut() {
        long fare = FareCalculator.fareVnd(3000, 450, 1234, FareRoundingMode.NONE, 1);

        assertThat(fare).isEqualTo(3555); // Q5 (a)
    }

    @Test
    @DisplayName("UNI-24 U5 metro over 700 m is 8,595,000 thousandths of a VND")
    void u5_fareMilli() {
        long milli = FareCalculator.fareMilli(8000, 850, 700);

        assertThat(milli).isEqualTo(8_595_000L); // 04 §4.2: 8000*1000 + 700*850
    }

    @Test
    @DisplayName("UNI-24 U6 a fare that is already a multiple of 1,000 is not raised by a further 1,000")
    void u6_ceilKeepsExactMultiple() {
        long fare = FareCalculator.fareVnd(3000, 1000, 1000, FareRoundingMode.CEIL, 1000);

        assertThat(fare).isEqualTo(4000); // 3,000 + 1,000 per km over 1 km; UP-FARE-03 rounds up to the thousand
    }

    @Test
    @DisplayName("UNI-24 U7 a negative distance is refused")
    void u7_negativeDistanceIsRefused() {
        assertThatThrownBy(() -> FareCalculator.fareMilli(3000, 450, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("UNI-24 U8 HALF_UP has no source rule, so it is refused (A1 a)")
    void u8_halfUpIsRefused() {
        assertThatThrownBy(() -> FareCalculator.toVnd(3_555_300L, FareRoundingMode.HALF_UP, 1))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FARE_ROUNDING_UNSUPPORTED);
    }
}
