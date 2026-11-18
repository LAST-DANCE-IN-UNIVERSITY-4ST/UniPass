package vn.unipass.service;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import vn.unipass.entity.SettlementRun;

/** Finds the staff a settlement notification belongs to. Source: docs/database/08-revenue-clearing.md §4.12; .vibe/UNI-81/SPECS.md B15, Q7. */
public interface NotificationRecipientResolver {

    /** Accounts that may approve the given step of the run now: policy role and organization type, not the maker, not already decided. Source: 08 §4.12 mục 1–2, 5. */
    List<UUID> settlementApprovers(SettlementRun run, short step);

    /** Active staff accounts holding the permission now: the owners of the queue that permission opens. Source: UNI-81 B15, Q7; V32 (IDENTITY:REVIEW, ENTITLEMENT:REVIEW). */
    List<UUID> permissionHolders(String permissionCode);

    /** Active staff of one organization who hold the permission now, for example the operations center staff who can read settlements. Source: UNI-81 B15. */
    List<UUID> permissionHoldersInOrganization(String permissionCode, Integer organizationId);

    /** Operator accountants of the given organizations, who answer the statements of their own organization. Source: srs-08 UP-CLR-13, UP-CLR-22. */
    List<UUID> statementAccountants(Collection<Integer> organizationIds);
}
