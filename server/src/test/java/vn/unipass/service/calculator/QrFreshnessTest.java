package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** UNI-28 TEST.md U3 and U4: how long a QR lives, pure and without Spring. */
class QrFreshnessTest {

    private static final long ISSUED = 1793000000L;

    @ParameterizedTest(name = "U3 age {0} s is accepted")
    @ValueSource(longs = {0, 1, 29})
    @DisplayName("UNI-28 U3a a QR is accepted from the second it was issued until it is 29 seconds old (Q8)")
    void u3a_freshQr(long age) {
        assertDoesNotThrow(() -> QrFreshness.requireFresh(ISSUED, ISSUED + age));
    }

    @ParameterizedTest(name = "U3 age {0} s is refused")
    @ValueSource(longs = {-1, 30, 31, 3600})
    @DisplayName("UNI-28 U3b a QR that is 30 seconds old or older, or issued in the future, is QR_CODE_EXPIRED (ticket, Q8)")
    void u3b_staleQr(long age) {
        AppException error = assertThrows(AppException.class, () -> QrFreshness.requireFresh(ISSUED, ISSUED + age));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.QR_CODE_EXPIRED);
    }

    @Test
    @DisplayName("UNI-28 U4 age is plain epoch seconds, so crossing midnight in any time zone changes nothing (Q8)")
    void u4_acrossMidnight() {
        long beforeMidnight = 1793030399L;

        assertDoesNotThrow(() -> QrFreshness.requireFresh(beforeMidnight, beforeMidnight + 29));
        assertThrows(AppException.class, () -> QrFreshness.requireFresh(beforeMidnight, beforeMidnight + 30));
        assertThat(QrFreshness.VALID_SECONDS).isEqualTo(30L);
    }
}
