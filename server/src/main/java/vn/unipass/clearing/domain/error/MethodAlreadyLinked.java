package vn.unipass.clearing.domain.error;

/** The account already has an email (or a phone); one of each, fixed once verified. Source: SPECS Q-A47, Q-A48. */
public final class MethodAlreadyLinked extends AuthError {

    /** Builds the rejection for a second link of the same kind. Source: Q-A48. */
    public MethodAlreadyLinked() {
        super("Tài khoản đã có phương thức này");
    }
}
