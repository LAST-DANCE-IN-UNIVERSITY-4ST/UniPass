package vn.unipass.clearing.domain.error;

/** No code is waiting: never sent, already used, or cancelled after five wrong tries. Source: srs-01 UP-IAM-13. */
public final class OtpNotPending extends AuthError {

    /** Builds the rejection when there is no pending code. Source: UP-IAM-13. */
    public OtpNotPending() {
        super("Không có mã OTP đang chờ, hãy yêu cầu mã mới");
    }
}
