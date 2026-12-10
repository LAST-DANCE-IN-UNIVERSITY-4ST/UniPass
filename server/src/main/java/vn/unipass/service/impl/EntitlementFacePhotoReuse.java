package vn.unipass.service.impl;

import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.EntitlementEvidence;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.repository.EntitlementEvidenceRepository;
import vn.unipass.repository.PassengerEntitlementRepository;

/**
 * A later application of the same passenger reuses face photos already stored on an earlier one.
 * The new row still carries FACE_PHOTO, which approval and the gate portrait read on that row.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EntitlementFacePhotoReuse {

    static final String FACE_PHOTO = "FACE_PHOTO";
    private static final int MAX_PHOTOS = 3;

    EntitlementEvidenceRepository entitlementEvidenceRepository;
    PassengerEntitlementRepository passengerEntitlementRepository;

    @Transactional
    public void copyOnto(UUID passengerId, UUID passengerEntitlementId) {
        PassengerEntitlement target = passengerEntitlementRepository.findById(passengerEntitlementId).orElse(null);
        if (target == null || "REJECTED".equals(target.getApprovalStatus())) {
            return;
        }
        if (hasFace(passengerEntitlementId)) {
            return;
        }
        List<EntitlementEvidence> source = null;
        for (PassengerEntitlement prior : passengerEntitlementRepository.findByPassengerIdOrderByCreatedAtDesc(passengerId)) {
            if (prior.getPassengerEntitlementId().equals(passengerEntitlementId)) {
                continue;
            }
            // A rejected application still lends the face photos staff passed on it (UNI-97 SPECS §4.18 Q129).
            boolean rejectedPrior = "REJECTED".equals(prior.getApprovalStatus());
            List<EntitlementEvidence> faces = entitlementEvidenceRepository
                    .findByPassengerEntitlementIdOrderByEvidenceIdAsc(prior.getPassengerEntitlementId()).stream()
                    .filter(row -> FACE_PHOTO.equals(row.getDocumentType()) && row.getDeletedAt() == null)
                    .filter(row -> rejectedPrior ? "ACCEPTED".equals(row.getReviewStatus()) : !"REJECTED".equals(row.getReviewStatus()))
                    .limit(MAX_PHOTOS)
                    .toList();
            if (!faces.isEmpty()) {
                source = faces;
                break;
            }
        }
        if (source == null) {
            return;
        }
        for (EntitlementEvidence face : source) {
            entitlementEvidenceRepository.saveAndFlush(EntitlementEvidence.builder()
                    .passengerEntitlementId(passengerEntitlementId)
                    .documentType(FACE_PHOTO)
                    .storageKey(face.getStorageKey())
                    .sha256(face.getSha256())
                    .uploadedAt(face.getUploadedAt())
                    .retentionUntil(face.getRetentionUntil())
                    .build());
        }
        log.info("[EntitlementFacePhotoReuse] copied {} face photo(s) onto {}", source.size(), passengerEntitlementId);
    }

    private boolean hasFace(UUID passengerEntitlementId) {
        return entitlementEvidenceRepository.findByPassengerEntitlementIdOrderByEvidenceIdAsc(passengerEntitlementId).stream()
                .anyMatch(row -> FACE_PHOTO.equals(row.getDocumentType()) && row.getDeletedAt() == null);
    }
}
