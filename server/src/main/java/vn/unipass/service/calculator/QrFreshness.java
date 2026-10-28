package vn.unipass.service.calculator;

import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** How long a QR lives: from the second it was issued up to, but not including, 30 seconds later. Pure. Source: 05 §4.3; UNI-28 Q8. */
public final class QrFreshness {

    /** Seconds a QR can be used after it was issued. */
    public static final long VALID_SECONDS = 30;

    private QrFreshness() {}

    /** Throws QR_CODE_EXPIRED when the QR is 30 seconds old or older, or was issued in the future (no clock tolerance). */
    public static void requireFresh(long issuedAtEpochSeconds, long nowEpochSeconds) {
        long age = nowEpochSeconds - issuedAtEpochSeconds;
        if (age < 0 || age >= VALID_SECONDS) {
            throw new AppException(ErrorCode.QR_CODE_EXPIRED);
        }
    }
}
