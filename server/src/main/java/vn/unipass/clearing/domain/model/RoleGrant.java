package vn.unipass.clearing.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** One role given to an account, with its organization scope and validity window. Source: docs/database/01-iam-rbac.md §4.9. */
public final class RoleGrant {

    private final RoleDefinition role;
    private final Integer organizationId;
    private final Instant validFrom;
    private final Instant validTo;

    /** Builds a grant; organization and end are optional. Source: 01 §4.9. */
    public RoleGrant(RoleDefinition role, Integer organizationId, Instant validFrom, Instant validTo) {
        this.role = Objects.requireNonNull(role, "role");
        this.organizationId = organizationId;
        this.validFrom = Objects.requireNonNull(validFrom, "validFrom");
        this.validTo = validTo;
    }

    /** Counts the grant only when ValidFrom ≤ now and ValidTo is empty or after now. Source: srs-01 UP-IAM-09. */
    public boolean isEffectiveAt(Instant now) {
        return !validFrom.isAfter(now) && (validTo == null || validTo.isAfter(now));
    }

    /** The granted role. Source: 01 §4.9. */
    public RoleDefinition role() {
        return role;
    }

    /** Organization scope of an ORGANIZATION role. Source: 01 §4.9. */
    public Optional<Integer> organizationId() {
        return Optional.ofNullable(organizationId);
    }

    /** Start of validity. Source: 01 §4.9. */
    public Instant validFrom() {
        return validFrom;
    }

    /** End of validity, empty when open. Source: 01 §4.9. */
    public Optional<Instant> validTo() {
        return Optional.ofNullable(validTo);
    }
}
