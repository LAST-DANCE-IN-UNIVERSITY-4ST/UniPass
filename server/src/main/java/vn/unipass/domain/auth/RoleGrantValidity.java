package vn.unipass.domain.auth;

import java.time.Instant;

/** Which role grants count at a given moment. Source: srs-01 UP-IAM-09, docs/database/01-iam-rbac.md §4.9. */
public final class RoleGrantValidity {

    private RoleGrantValidity() {}

    // A grant counts when ValidFrom ≤ now and ValidTo is empty or after now (UP-IAM-09).
    public static boolean isEffective(Instant validFrom, Instant validTo, Instant now) {
        return !validFrom.isAfter(now) && (validTo == null || validTo.isAfter(now));
    }
}
