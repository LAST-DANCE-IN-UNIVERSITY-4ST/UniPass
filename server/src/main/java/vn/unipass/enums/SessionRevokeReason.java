package vn.unipass.enums;

/** Why sessions were deleted; written to tblSystemLog because the library deletes the row (srs-01 UP-IAM-25). */
public enum SessionRevokeReason {
    LOGOUT,
    NEW_LOGIN,
    ACCOUNT_DISABLED,
    PASSWORD_CHANGED
}
