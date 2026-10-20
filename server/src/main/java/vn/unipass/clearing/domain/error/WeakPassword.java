package vn.unipass.clearing.domain.error;

/** New password breaks the password rule. Source: SPECS Q-A12, N2. */
public final class WeakPassword extends AuthError {

    /** Builds the rejection that restates the rule. Source: N2. */
    public WeakPassword() {
        super("Mật khẩu phải có ít nhất 8 ký tự, gồm chữ thường, chữ hoa, chữ số và ký tự đặc biệt");
    }
}
