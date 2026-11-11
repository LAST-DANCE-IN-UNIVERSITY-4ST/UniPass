package vn.unipass.domain.notification;

import java.time.OffsetDateTime;
import java.util.UUID;

/** A staff account holding one role grant, with the organization type of its staff row. Source: docs/database/01-iam-rbac.md §4.9; 08 §4.12 mục 1–2. */
public record ApproverCandidate(UUID userAccountId, String roleCode, String organizationType, OffsetDateTime validFrom, OffsetDateTime validTo) {
}
