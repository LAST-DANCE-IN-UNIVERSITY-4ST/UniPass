package vn.unipass.clearing.domain.error;

/** A new code was asked for less than 60 seconds after the previous one. Source: SPECS P10. */
public final class OtpResendTooSoon extends AuthError {

    /** Builds the rejection for a too-early resend. Source: P10. */
    public OtpResendTooSoon() {
        super("Vui lòng chờ 60 giây trước khi yêu cầu mã mới");
    }
}
