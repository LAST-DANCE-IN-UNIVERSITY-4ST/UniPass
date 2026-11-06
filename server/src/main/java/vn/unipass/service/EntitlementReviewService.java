package vn.unipass.service;

import java.util.List;
import java.util.UUID;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;

/**
 * Staff review of pending entitlement applications. Source: docs/database/03 §4.5; UNI-102 Q7, Q8.
 */
public interface EntitlementReviewService {

    List<EntitlementApplicationResponse> listApplications(String approvalStatus);

    EntitlementApplicationResponse getApplication(UUID passengerEntitlementId);

    DownloadedEvidence downloadEvidence(UUID passengerEntitlementId, Long evidenceId);

    EntitlementApplicationResponse approve(UUID passengerEntitlementId, UUID reviewerUserAccountId);

    EntitlementApplicationResponse reject(UUID passengerEntitlementId, UUID reviewerUserAccountId, String rejectReason);
}
