package vn.unipass.clearing.application.port;

import java.util.OptionalInt;
import java.util.UUID;
import vn.unipass.clearing.domain.model.AuditStamp;

/** Reads and writes staff profiles and resolves seeded organizations. Source: docs/database/01-iam-rbac.md §4.2, srs-01 §3.3. */
public interface StaffStore {

    /** Organization of a staff member, empty for a non-staff account. Source: 01 §4.2, Q34. */
    OptionalInt findOrganizationId(UUID staffId);

    /** Id of a seeded organization by its code. Source: srs-01 §3.3, SPECS P2. */
    OptionalInt findOrganizationIdByCode(String organizationCode);

    /** Writes a new staff profile sharing the account id. Source: 01 §4.2, UP-IAM-03. */
    void create(StaffProfile profile, AuditStamp stamp);

    /** A staff profile row. Source: 01 §4.2. */
    record StaffProfile(UUID staffId, int organizationId, String staffCode, String fullName, String email,
            String jobTitle, boolean active) {
    }
}
