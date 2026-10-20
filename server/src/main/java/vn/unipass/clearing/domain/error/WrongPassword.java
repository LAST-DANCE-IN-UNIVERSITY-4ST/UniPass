package vn.unipass.clearing.domain.error;

import java.util.OptionalInt;

/** Password does not match the stored hash, or the identifier is unknown. Source: srs-01 UP-IAM-02, SPECS P18. */
public final class WrongPassword extends AuthError {

    private final Integer remainingAttempts;

    private WrongPassword(Integer remainingAttempts) {
        super("Sai tài khoản hoặc mật khẩu");
        this.remainingAttempts = remainingAttempts;
    }

    /** Wrong password on a known account, with the attempts left before the lock. Source: UP-IAM-12, P18. */
    public static WrongPassword forKnownAccount(int remainingAttempts) {
        return new WrongPassword(remainingAttempts);
    }

    /** Unknown identifier: same failure, but no attempt count. Source: P18. */
    public static WrongPassword forUnknownAccount() {
        return new WrongPassword(null);
    }

    /** Attempts left before the 15-minute lock, absent for an unknown identifier. Source: P18. */
    public OptionalInt remainingAttempts() {
        return remainingAttempts == null ? OptionalInt.empty() : OptionalInt.of(remainingAttempts);
    }
}
