package vn.unipass.domain.auth;

/**
 * Outcome of checking a typed code against the pending one, with the factor state to store afterwards.
 * Source: docs/database/01-iam-rbac.md §4.5, srs-01 UP-IAM-13, UP-IAM-22.
 */
public record OtpVerification(Result result, OtpState state) {

    public enum Result {
        ACCEPTED,
        WRONG_CODE,
        EXPIRED,
        NO_PENDING_CODE,
        WRONG_PURPOSE
    }
}
