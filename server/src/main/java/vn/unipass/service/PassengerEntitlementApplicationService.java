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

    /** Submit with CCCD front and back evidence images. */
    EntitlementApplicationResponse submitApplication(
            UUID userAccountId,
            String entitlementCode,
            String fullName,
            LocalDate dateOfBirth,
            String phoneNumber,
            String issuerName,
            String issuerReference,
            MultipartFile photoFront,
            MultipartFile photoBack);

    /** Own evidence only — ownership checked against the caller's passenger profile. */
    DownloadedEvidence downloadMyEvidence(UUID userAccountId, UUID passengerEntitlementId, Long evidenceId);
}
