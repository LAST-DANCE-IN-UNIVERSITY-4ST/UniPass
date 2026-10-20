package vn.unipass.clearing.domain.error;

/** The email or phone already belongs to another account. Source: SPECS Q-A45, Q-A47. */
public final class ContactTaken extends AuthError {

    /** Builds the rejection for a contact in use. Source: Q-A45. */
    public ContactTaken() {
        super("Email hoặc số điện thoại đã thuộc tài khoản khác");
    }
}
