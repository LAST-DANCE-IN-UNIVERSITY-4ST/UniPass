package vn.unipass.service;

import java.util.List;
import java.util.UUID;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;

/**
 * Staff review of pending entitlement applications. Source: docs/database/03 §4.5; UNI-102 Q7, Q8.
 */
public interface EntitlementReviewService {

    List<EntitlementApplicationResponse> listApplications(String approvalStatus);

    EntitlementApplicationResponse getApplication(UUID passengerEntitlementId);

    DownloadedEvidence downloadEvidence(UUID passengerEntitlementId, Long evidenceId);

    /** Signed URL to open an evidence image directly on the file store; staff only. UNI-86 Q12. */
    EvidenceUrlResponse evidenceUrl(UUID passengerEntitlementId, Long evidenceId);

    EntitlementApplicationResponse approve(UUID passengerEntitlementId, UUID reviewerUserAccountId);

    /**
     * Approves; for FREE_ELDERLY the reviewer may correct the date of birth read by OCR, the age must reach 60 on the approval day,
     * and a pending citizen ID is approved with it. Source: UNI-97 SPECS §4.15 Q102, Q104; PLAN §15.8 D34.
     */
    EntitlementApplicationResponse approve(UUID passengerEntitlementId, UUID reviewerUserAccountId, java.time.LocalDate confirmedDateOfBirth);

    EntitlementApplicationResponse reject(UUID passengerEntitlementId, UUID reviewerUserAccountId, String rejectReason);

    /**
     * Rejects part by part (IDENTITY, PROOF, FACE), each with its own note; parts not listed pass. A rejected citizen ID must still be
     * PENDING (409 otherwise). Source: UNI-97 SPECS §4.18 Q125 to Q129.
     */
    EntitlementApplicationResponse reject(UUID passengerEntitlementId, UUID reviewerUserAccountId,
            List<vn.unipass.dto.request.entitlement.RejectPart> parts);
}
