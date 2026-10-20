package vn.unipass.clearing.domain.error;

/** The password-reset token is expired, already used, or not a reset token. Source: SPECS §4.11 (B44, Q-A52). */
public final class ResetTokenInvalid extends AuthError {

    /** Builds the rejection; the app goes back to step 1. Source: Q-A52. */
    public ResetTokenInvalid() {
        super("Phiên đặt lại mật khẩu không hợp lệ hoặc đã hết hạn, hãy yêu cầu mã mới");
    }
}
