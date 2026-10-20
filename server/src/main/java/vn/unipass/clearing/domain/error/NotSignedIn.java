package vn.unipass.clearing.domain.error;

/** A permission check ran without a signed-in user. Source: srs-01 UP-IAM-04, rule unipass-backend (401). */
public final class NotSignedIn extends AuthError {

    /** Builds the rejection for a missing session. Source: UP-IAM-14. */
    public NotSignedIn() {
        super("Chưa đăng nhập");
    }
}
