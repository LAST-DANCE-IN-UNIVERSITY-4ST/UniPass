package vn.unipass.clearing.application.port;

import java.time.Instant;
import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;

/** Signs the access token. Source: srs-01 UP-IAM-14, docs/database/01-iam-rbac.md §6 step 1. */
public interface AccessTokenIssuer {

    /** Issues a token for the claims; it expires after the configured lifetime. Source: UP-IAM-14. */
    AccessToken issue(TokenClaims claims);

    /** Claims of the token: subject, role codes, staff organization, and session start. Source: 01 §6, SPECS P19. */
    record TokenClaims(UUID accountId, List<String> roleCodes, OptionalInt organizationId, Instant loginAt) {
    }

    /** The signed token and its expiry. Source: UP-IAM-14. */
    record AccessToken(String value, Instant expiresAt) {
    }
}
