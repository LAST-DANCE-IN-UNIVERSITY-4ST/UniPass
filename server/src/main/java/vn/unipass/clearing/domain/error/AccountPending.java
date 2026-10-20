package vn.unipass.clearing.domain.error;

/** Passenger has registered but not entered the OTP yet. Source: srs-01 UP-IAM-18 and §4, SPECS P18. */
public final class AccountPending extends AuthError {

    /** Builds the rejection for a PENDING account. Source: UP-IAM-18. */
    public AccountPending() {
        super("Tài khoản chưa xác minh");
    }
}
