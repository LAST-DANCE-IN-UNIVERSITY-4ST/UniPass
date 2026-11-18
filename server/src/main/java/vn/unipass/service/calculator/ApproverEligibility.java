package vn.unipass.service.calculator;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import vn.unipass.domain.notification.ApprovalRequirement;
import vn.unipass.domain.notification.ApproverCandidate;

/**
 * Picks the staff accounts that may approve a settlement step: an effective grant of the required role in an
 * organization of the required type, who are neither the maker nor someone who already decided this version.
 * Pure logic, no Spring state, no I/O. Source: docs/database/08-revenue-clearing.md §4.12 ràng buộc 1, 2, 5;
 * .vibe/UNI-81/SPECS.md B15, Q7.
 */
public final class ApproverEligibility {

    private ApproverEligibility() {
    }

    /** Returns each eligible account once, in the order its first matching grant appears. Source: 08 §4.12 mục 1–2; UNI-81 Q7. */
    public static List<UUID> select(List<ApproverCandidate> candidates, List<ApprovalRequirement> requirements,
            UUID makerUserAccountId, Set<UUID> alreadyDecided, Instant now) {
        return candidates.stream()
                .filter(candidate -> !candidate.userAccountId().equals(makerUserAccountId))
                .filter(candidate -> !alreadyDecided.contains(candidate.userAccountId()))
                .filter(candidate -> isEffective(candidate, now))
                .filter(candidate -> requirements.stream().anyMatch(requirement -> matches(requirement, candidate)))
                .map(ApproverCandidate::userAccountId)
                .distinct()
                .toList();
    }

    /** Each account with a grant in force now, once; used when the grant list is already filtered to the right role or permission. Source: UNI-81 B15. */
    public static List<UUID> selectEffective(List<ApproverCandidate> candidates, Instant now) {
        return candidates.stream().filter(candidate -> isEffective(candidate, now)).map(ApproverCandidate::userAccountId).distinct().toList();
    }

    /** Same as select with no maker and nobody who already decided; for roles that are not an approval step. Source: UNI-81 B15. */
    public static List<UUID> selectAll(List<ApproverCandidate> candidates, List<ApprovalRequirement> requirements, Instant now) {
        return select(candidates, requirements, null, Set.of(), now);
    }

    // A grant counts when ValidFrom is not after now and ValidTo is empty or after now (UP-IAM-09).
    private static boolean isEffective(ApproverCandidate candidate, Instant now) {
        return !candidate.validFrom().toInstant().isAfter(now)
                && (candidate.validTo() == null || candidate.validTo().toInstant().isAfter(now));
    }

    // The role must match; the organization type must match unless the policy line leaves it open.
    private static boolean matches(ApprovalRequirement requirement, ApproverCandidate candidate) {
        return requirement.roleCode().equals(candidate.roleCode())
                && (requirement.organizationType() == null || requirement.organizationType().equals(candidate.organizationType()));
    }
}
