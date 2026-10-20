package vn.unipass.clearing.domain.error;

/** The token belongs to an older sign-in; the account has signed in on another device. Source: SPECS Q-A20, P19. */
public final class SessionReplaced extends AuthError {

    /** Builds the rejection shown to the older device. Source: P19. */
    public SessionReplaced() {
        super("Tài khoản đã đăng nhập ở thiết bị khác");
    }
}
