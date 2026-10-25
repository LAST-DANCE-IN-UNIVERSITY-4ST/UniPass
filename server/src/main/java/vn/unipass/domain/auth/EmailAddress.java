package vn.unipass.domain.auth;

/**
 * A login email. Normalising only trims both ends; case-insensitive comparison is left to the citext column.
 * Source: srs-01 UP-IAM-26, docs/database/01-iam-rbac.md §4.1.
 */
public record EmailAddress(String value) {

    // Builds the login identifier from what the user typed (UP-IAM-26).
    public static EmailAddress of(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("email is required");
        }
        return new EmailAddress(raw.strip());
    }
}
