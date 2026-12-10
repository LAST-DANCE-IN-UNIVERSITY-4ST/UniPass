package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.entity.EntitlementEvidence;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.EntitlementEvidenceRepository;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.PassengerFacePhotoService;
import vn.unipass.service.PhotoStorageService;
import vn.unipass.service.SystemLogService;

/** Stores face photos as concession evidence and serves them to review staff and gate staff. Source: UNI-90 item 7. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerFacePhotoServiceImpl implements PassengerFacePhotoService {

    static final String FACE_PHOTO = "FACE_PHOTO";
    private static final int MAX_PHOTOS = 3;

    PassengerRepository passengerRepository;
    EntitlementEvidenceRepository entitlementEvidenceRepository;
    PassengerEntitlementRepository passengerEntitlementRepository;
    PassengerIdentityRepository passengerIdentityRepository;
    EvidenceFileStore evidenceFileStore;
    EvidenceStorage evidenceStorage;
    PhotoStorageService photoStorageService;
    SystemLogService systemLogService;
    Clock clock;

    // Keeps up to 3 face photos as FACE_PHOTO evidence of the rider's own pending or approved application. Source: UNI-90 job 1.
    @Override
    @Transactional
    public int saveApplicationPhotos(UUID userAccountId, UUID passengerEntitlementId, List<MultipartFile> photos) {
        log.info("[PassengerFacePhotoService.saveApplicationPhotos] user {} application {}", userAccountId, passengerEntitlementId);
        if (photos == null || photos.isEmpty() || photos.size() > MAX_PHOTOS) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_EMPTY);
        }
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        PassengerEntitlement entitlement = requireEntitlement(passengerEntitlementId);
        if (!entitlement.getPassengerId().equals(passenger.getPassengerId())) {
            throw new AppException(ErrorCode.ENTITLEMENT_APPLICATION_NOT_FOUND);
        }
        // Photos may still arrive while staff already approved the application; only a rejected one takes no more (UNI-90).
        if ("REJECTED".equals(entitlement.getApprovalStatus())) {
            throw new AppException(ErrorCode.ENTITLEMENT_NOT_PENDING);
        }
        long already = entitlementEvidenceRepository.findByPassengerEntitlementIdOrderByEvidenceIdAsc(passengerEntitlementId).stream()
                .filter(e -> FACE_PHOTO.equals(e.getDocumentType())).count();
        if (already + photos.size() > MAX_PHOTOS) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_COUNT_EXCEEDED);
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        String prefix = "entitlements/" + passengerEntitlementId + "/face/";
        for (MultipartFile photo : photos) {
            EvidenceFileStore.StoredFile stored = evidenceFileStore.validateAndStore(photo, 0, prefix);
            entitlementEvidenceRepository.save(EntitlementEvidence.builder()
                    .passengerEntitlementId(passengerEntitlementId)
                    .documentType(FACE_PHOTO)
                    .storageKey(stored.storageKey())
                    .sha256(stored.sha256())
                    .uploadedAt(now)
                    .build());
        }
        systemLogService.log("PassengerFacePhotoService", "saveApplicationPhotos", "INFO",
                "application=" + passengerEntitlementId + " photos=" + photos.size());
        return photos.size();
    }

    // The face photo shown to the gate staff; only for an approved concession, only a FACE_PHOTO row. Source: UNI-90 job 2.
    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadGatePortrait(UUID passengerEntitlementId, Long evidenceId) {
        PassengerEntitlement entitlement = requireEntitlement(passengerEntitlementId);
        if (!"APPROVED".equals(entitlement.getApprovalStatus())) {
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        }
        EntitlementEvidence photo = entitlementEvidenceRepository
                .findByPassengerEntitlementIdAndEvidenceId(passengerEntitlementId, evidenceId)
                .filter(e -> FACE_PHOTO.equals(e.getDocumentType()))
                .orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));
        String key = photo.getStorageKey();
        String type = imageTypeOf(key);
        return served(evidenceStorage.loadAsResource(key), "portrait-" + evidenceId, type);
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadIdPhoto(UUID passengerEntitlementId, String side, UUID reviewerUserAccountId) {
        PassengerEntitlement application = requireEntitlement(passengerEntitlementId);
        // Only while the application waits for staff, and every download is logged (SPECS §4.18 Q135).
        if (!"PENDING".equals(application.getApprovalStatus())) {
            log.warn("[PassengerFacePhotoService.downloadIdPhoto] {} is {}, citizen ID photo refused", passengerEntitlementId, application.getApprovalStatus());
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        }
        systemLogService.log("PassengerFacePhotoService", "downloadIdPhoto", "INFO",
                "reviewer=" + reviewerUserAccountId + " entitlement=" + passengerEntitlementId
                        + " side=" + ("back".equalsIgnoreCase(side) ? "back" : "front"));
        UUID passengerId = application.getPassengerId();
        PassengerIdentity identity = reviewableIdentity(passengerId).orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));
        String key = "back".equalsIgnoreCase(side) ? identity.getPhotoBackStorageKey() : identity.getPhotoStorageKey();
        if (key == null || key.isBlank()) {
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        }
        String lower = key.toLowerCase();
        String type = imageTypeOf(lower);
        return served(photoStorageService.loadAsResource(key), "id-" + ("back".equalsIgnoreCase(side) ? "back" : "front"), type);
    }

    private PassengerEntitlement requireEntitlement(UUID passengerEntitlementId) {
        return passengerEntitlementRepository.findById(passengerEntitlementId)
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_APPLICATION_NOT_FOUND));
    }

    // The newest citizen ID staff compare with the application: approved, or still waiting for staff (a rider aged 60 or more)
    // (UNI-97 SPECS §4.18 Q133). A rejected card is not shown.
    private java.util.Optional<PassengerIdentity> reviewableIdentity(UUID passengerId) {
        return passengerIdentityRepository.findByPassengerIdOrderByCreatedAtDesc(passengerId).stream()
                .filter(identity -> identity.getReviewStatus() == IdentityReviewStatus.APPROVED
                        || identity.getReviewStatus() == IdentityReviewStatus.PENDING)
                .findFirst();
    }

    // The content type a stored photo is served with, from its key extension: PNG, WEBP, otherwise JPEG.
    private static String imageTypeOf(String key) {
        String lower = key.toLowerCase(java.util.Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        return lower.endsWith(".webp") ? "image/webp" : "image/jpeg";
    }

    private static DownloadedEvidence served(Resource resource, String name, String contentType) {
        long size = 0L;
        try {
            size = resource.contentLength();
        } catch (Exception ignored) {
            // the length is optional for a stream
        }
        String extension = "image/png".equals(contentType) ? ".png" : "image/webp".equals(contentType) ? ".webp" : ".jpg";
        return new DownloadedEvidence(resource, name + extension, contentType, size);
    }
}
