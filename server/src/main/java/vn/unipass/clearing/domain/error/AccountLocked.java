package vn.unipass.clearing.domain.error;

import java.time.Instant;

/** Account is inside its 15-minute lock after five wrong passwords. Source: srs-01 UP-IAM-12, SPECS Q-A19, P18. */
public final class AccountLocked extends AuthError {

    private final Instant lockedUntil;

    /** Records when the lock ends so the message can state it. Source: Q-A19. */
    public AccountLocked(Instant lockedUntil) {
        super("Tài khoản bị khóa do nhập sai mật khẩu 5 lần liên tiếp");
        this.lockedUntil = lockedUntil;
    }

    /** End of the lock window. Source: UP-IAM-12. */
    public Instant lockedUntil() {
        return lockedUntil;
    }
}
