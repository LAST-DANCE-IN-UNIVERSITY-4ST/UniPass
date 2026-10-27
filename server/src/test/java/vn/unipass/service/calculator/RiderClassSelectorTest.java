package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.enums.RiderClass;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** UNI-25 TEST.md U1 to U7: the choice of the price class (06 §6 mục 1, srs-06 UP-SALE-03, Q1 c). */
class RiderClassSelectorTest {

    @Test
    @DisplayName("UNI-25 U1 empty class, priority allowed, passenger confirmed: PRIORITY")
    void u1_autoPicksPriority() {
        assertThat(RiderClassSelector.select(null, true, true)).isEqualTo(RiderClass.PRIORITY);
    }

    @Test
    @DisplayName("UNI-25 U2 empty class, priority allowed, passenger not confirmed: STANDARD")
    void u2_autoStandardWhenNotConfirmed() {
        assertThat(RiderClassSelector.select(null, true, false)).isEqualTo(RiderClass.STANDARD);
    }

    @Test
    @DisplayName("UNI-25 U3 empty class, product without priority price, passenger confirmed: STANDARD")
    void u3_autoStandardWhenProductDoesNotAllow() {
        assertThat(RiderClassSelector.select(null, false, true)).isEqualTo(RiderClass.STANDARD);
    }

    @Test
    @DisplayName("UNI-25 U4 STANDARD requested stays STANDARD even for a confirmed passenger")
    void u4_standardRequestIsKept() {
        assertThat(RiderClassSelector.select(RiderClass.STANDARD, true, true)).isEqualTo(RiderClass.STANDARD);
    }

    @Test
    @DisplayName("UNI-25 U5 PRIORITY requested, allowed and confirmed: PRIORITY")
    void u5_priorityRequestAccepted() {
        assertThat(RiderClassSelector.select(RiderClass.PRIORITY, true, true)).isEqualTo(RiderClass.PRIORITY);
    }

    @Test
    @DisplayName("UNI-25 U6 PRIORITY requested, passenger not confirmed: refused, not lowered to STANDARD")
    void u6_priorityRefusedWhenNotConfirmed() {
        assertThatThrownBy(() -> RiderClassSelector.select(RiderClass.PRIORITY, true, false))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.PRIORITY_PRICE_NOT_ALLOWED);
    }

    @Test
    @DisplayName("UNI-25 U7 PRIORITY requested, product without priority price: refused")
    void u7_priorityRefusedWhenProductDoesNotAllow() {
        assertThatThrownBy(() -> RiderClassSelector.select(RiderClass.PRIORITY, false, true))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.PRIORITY_PRICE_NOT_ALLOWED);
    }
}
