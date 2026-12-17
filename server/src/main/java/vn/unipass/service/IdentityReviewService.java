package vn.unipass.service;

import java.util.List;
import java.util.UUID;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.identity.IdentityReviewResponse;

/** Staff reviews counter identity submissions. Source: UNI-103 Q3 a, Q6 a, Q9 a. */
public interface IdentityReviewService {

    List<IdentityReviewResponse> list(String reviewStatus);

    IdentityReviewResponse get(Long passengerIdentityId);

    /** side is {@code front} or {@code back}. */
    DownloadedEvidence downloadPhoto(Long passengerIdentityId, String side);

    IdentityReviewResponse approve(Long passengerIdentityId, UUID reviewerUserAccountId);

    IdentityReviewResponse reject(Long passengerIdentityId, UUID reviewerUserAccountId, String rejectReason);
}
