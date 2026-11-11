package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementTypeResponse;

/**
 * Passenger self-service entitlement applications. Source: docs/database/03 §4.4–4.6; UNI-102.
 */
public interface PassengerEntitlementApplicationService {

    List<EntitlementTypeResponse> listEvidenceRequiredTypes();

    List<EntitlementApplicationResponse> listMyApplications(UUID userAccountId);

    /**
     * Submit with proof image(s) for the entitlement type (student card, poor-household cert, …).
     * Up to 5 primary images; {@code photoExtras} optional (up to 5, FREE_POOR).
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
            MultipartFile[] photoEvidence,
            MultipartFile[] photoExtras);

    /** Compatibility overload — wraps single primary/extra into arrays. */
    default EntitlementApplicationResponse submitApplication(
            UUID userAccountId,
            String entitlementCode,
            String fullName,
            LocalDate dateOfBirth,
            String phoneNumber,
            String issuerName,
            String issuerReference,
            String documentExpiry,
            MultipartFile photoEvidence,
            MultipartFile photoExtra) {
        MultipartFile[] primary =
                photoEvidence == null ? new MultipartFile[0] : new MultipartFile[] {photoEvidence};
        MultipartFile[] extras =
                photoExtra == null || photoExtra.isEmpty() ? new MultipartFile[0] : new MultipartFile[] {photoExtra};
        return submitApplication(
                userAccountId,
                entitlementCode,
                fullName,
                dateOfBirth,
                phoneNumber,
                issuerName,
                issuerReference,
                documentExpiry,
                primary,
                extras);
    }

    /** Own evidence only — ownership checked against the caller's passenger profile. */
    DownloadedEvidence downloadMyEvidence(UUID userAccountId, UUID passengerEntitlementId, Long evidenceId);
}
