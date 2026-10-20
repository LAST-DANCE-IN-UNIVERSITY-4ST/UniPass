package vn.unipass.clearing.domain.error;

/** Phone number is not a Vietnamese mobile number (0 or +84, prefix 3/5/7/8/9, eight more digits). Source: SPECS P12, Q-A23. */
public final class InvalidPhoneNumber extends AuthError {

    /** Builds the rejection for a malformed phone number. Source: P12. */
    public InvalidPhoneNumber() {
        super("Số điện thoại không hợp lệ");
    }
}
