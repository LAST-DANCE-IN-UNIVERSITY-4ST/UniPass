package vn.unipass.clearing.application.port;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleGrant;

/** Reads seeded roles and reads and writes role grants. Source: docs/database/01-iam-rbac.md §4.6, §4.9. */
public interface RoleStore {

    /** Finds a seeded role with its permission codes. Source: 01 §4.6, §7. */
    Optional<RoleDefinition> findByCode(String roleCode);

    /** All grants of an account with their roles and permissions, in one query. Source: 01 §6 step 1, SPECS P20. */
    List<RoleGrant> findGrants(UUID userAccountId);

    /** Writes a new grant recorded under the granting account. Source: 01 §4.9, UP-IAM-15. */
    void grant(UUID userAccountId, RoleGrant grant, UUID grantedBy, AuditStamp stamp);
}
