package vn.unipass.clearing.domain.error;

/** Account may not sign in, such as the SYSTEM account. Source: SPECS P5, P18. */
public final class AccountDisabled extends AuthError {

    /** Builds the rejection for a DISABLED account. Source: P5. */
    public AccountDisabled() {
        super("Tài khoản không được phép đăng nhập");
    }
}
