package vn.unipass.clearing.domain.error;

/** The OTP is older than 3 minutes. Source: srs-01 UP-IAM-13. */
public final class OtpExpired extends AuthError {

    /** Builds the rejection for an expired code. Source: UP-IAM-13. */
    public OtpExpired() {
        super("Mã OTP đã hết hạn, hãy yêu cầu mã mới");
    }
}
