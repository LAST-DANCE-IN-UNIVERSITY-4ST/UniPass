package vn.unipass.clearing.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Who made a change and when, written to CreatedBy/UpdatedBy and CreatedAt/UpdatedAt. Source: docs/database/01-iam-rbac.md §3. */
public record AuditStamp(UUID actor, Instant at) {

    /** Requires both the actor and the time. Source: 01 §3 (CreatedBy NOT NULL). */
    public AuditStamp {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(at, "at");
    }
}
