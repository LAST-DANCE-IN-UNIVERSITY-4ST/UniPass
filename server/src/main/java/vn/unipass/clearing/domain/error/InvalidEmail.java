package vn.unipass.clearing.domain.error;

/** Text is not an email address of at most 150 characters. Source: SPECS Q-A39. */
public final class InvalidEmail extends AuthError {

    /** Builds the rejection for a malformed email. Source: Q-A39. */
    public InvalidEmail() {
        super("Email không hợp lệ");
    }
}
