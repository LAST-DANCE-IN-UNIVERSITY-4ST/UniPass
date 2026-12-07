package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementTypeResponse;

/**
 * Passenger self-service entitlement applications. Source: docs/database/03 §4.4–4.6; UNI-102.
 */
public interface PassengerEntitlementApplicationService {

    List<EntitlementTypeResponse> listEvidenceRequiredTypes();

    List<EntitlementApplicationResponse> listMyApplications(UUID userAccountId);

    /**
     * Opens the staff review file for a rider aged 60 or older whose citizen ID is already filed.
     * No paper proof. The next step is a face photo on this application.
     */
    EntitlementApplicationResponse openSeniorFaceReview(UUID userAccountId);

    /**
     * Submit with proof image(s) for the entitlement type (student card, poor-household cert, …).
     * {@code photoExtra} is optional (second page for FREE_POOR).
     */
    EntitlementApplicationResponse submitApplication(
            UUID userAccountId,
            String entitlementCode,
            String fullName,
            LocalDate dateOfBirth,
            String phoneNumber,
            String issuerName,
            String issuerReference,
            String documentExpiry,
            MultipartFile photoEvidence,
            MultipartFile photoExtra);

    /** Own evidence only — ownership checked against the caller's passenger profile. */
    DownloadedEvidence downloadMyEvidence(UUID userAccountId, UUID passengerEntitlementId, Long evidenceId);

    /** Signed URL to open the caller's own evidence image directly on the file store. UNI-86 Q12. */
    EvidenceUrlResponse myEvidenceUrl(UUID userAccountId, UUID passengerEntitlementId, Long evidenceId);
}
