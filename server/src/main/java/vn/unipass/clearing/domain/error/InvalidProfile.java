package vn.unipass.clearing.domain.error;

/** A profile field breaks the agreed rule. Source: SPECS Q-A41. */
public final class InvalidProfile extends AuthError {

    private final String field;

    /** Names the field that is wrong. Source: Q-A41. */
    public InvalidProfile(String field) {
        super("Thông tin hồ sơ không hợp lệ: " + field);
        this.field = field;
    }

    /** The wrong field. Source: Q-A41. */
    public String field() {
        return field;
    }
}
