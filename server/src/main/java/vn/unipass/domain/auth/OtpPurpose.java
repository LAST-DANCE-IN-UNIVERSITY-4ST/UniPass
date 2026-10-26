package vn.unipass.domain.auth;

/** What a pending code is for. Source: docs/database/01-iam-rbac.md §4.5, UNI-11 Q54. */
public enum OtpPurpose {
    REGISTER,
    LOGIN,
    RESET_PASSWORD
}
