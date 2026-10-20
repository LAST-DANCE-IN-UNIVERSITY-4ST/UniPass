package vn.unipass.clearing.domain.model;

/** Kind of verification factor. Only the mail adapter exists in this project (Q-A16.2). Source: docs/database/01-iam-rbac.md §4.5. */
public enum FactorType {
    TOTP,
    SMS_OTP,
    EMAIL_OTP
}
