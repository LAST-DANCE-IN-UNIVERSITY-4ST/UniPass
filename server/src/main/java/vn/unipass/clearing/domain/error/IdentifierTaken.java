package vn.unipass.clearing.domain.error;

/** The email or phone is already used, so it cannot register again. Source: SPECS Q-A39, Q-A45. */
public final class IdentifierTaken extends AuthError {

    /** Builds the rejection for a duplicate registration. Source: Q-A45. */
    public IdentifierTaken() {
        super("Email hoặc số điện thoại đã được đăng ký");
    }
}
