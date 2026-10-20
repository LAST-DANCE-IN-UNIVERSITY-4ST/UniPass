package vn.unipass.clearing.domain.error;

/** Entered code does not match the pending OTP. Source: srs-01 UP-IAM-13, SPECS P18. */
public final class OtpWrong extends AuthError {

    private final int remainingAttempts;

    /** Records how many tries are left before the code is cancelled. Source: UP-IAM-13. */
    public OtpWrong(int remainingAttempts) {
        super("Mã OTP không đúng");
        this.remainingAttempts = remainingAttempts;
    }

    /** Tries left; 0 means the code was cancelled. Source: UP-IAM-13. */
    public int remainingAttempts() {
        return remainingAttempts;
    }
}
