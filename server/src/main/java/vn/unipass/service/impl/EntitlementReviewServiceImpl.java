package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.entitlement.EntitlementRejectPart;
import vn.unipass.dto.request.entitlement.RejectPart;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementEvidenceResponse;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.entity.EntitlementEvidence;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.PassengerEntitlementMapper;
import vn.unipass.repository.EntitlementEvidenceRepository;
import vn.unipass.repository.EntitlementTypeRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.service.EntitlementReviewService;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.IdentityReviewService;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.SystemLogService;

/**
 * Approves or rejects PENDING entitlement rows. Source: docs/database/03 §4.5; UNI-102 Q7–Q9.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EntitlementReviewServiceImpl implements EntitlementReviewService {

    private static final String FREE_ELDERLY = "FREE_ELDERLY";
    private static final String FACE_PHOTO_TYPE = "FACE_PHOTO";
    /** FREE_ELDERLY starts at 60 completed years, not "above 60". Source: CLAUDE.md locked rules. */
    private static final int SENIOR_AGE_YEARS = 60;

    PassengerEntitlementRepository passengerEntitlementRepository;
    EntitlementEvidenceRepository entitlementEvidenceRepository;
    EntitlementTypeRepository entitlementTypeRepository;
    PassengerRepository passengerRepository;
    PassengerIdentityRepository passengerIdentityRepository;
    IdentityReviewService identityReviewService;
    StaffRepository staffRepository;
    EvidenceStorage evidenceStorage;
    PassengerEntitlementMapper passengerEntitlementMapper;
    SystemLogService systemLogService;
    Clock clock;
    NotificationPublisher notificationPublisher;
    EntitlementFacePhotoReuse entitlementFacePhotoReuse;

    @Override
    @Transactional
    public List<EntitlementApplicationResponse> listApplications(String approvalStatus) {
        log.info("[EntitlementReviewService.listApplications] status={}", approvalStatus);
        List<PassengerEntitlement> rows = approvalStatus == null || approvalStatus.isBlank()
                ? passengerEntitlementRepository.findAllByOrderByCreatedAtDesc()
                : passengerEntitlementRepository.findByApprovalStatusOrderByCreatedAtDesc(approvalStatus.strip());
        return rows.stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public EntitlementApplicationResponse getApplication(UUID passengerEntitlementId) {
        log.info("[EntitlementReviewService.getApplication] {}", passengerEntitlementId);
        return toResponse(requireEntitlement(passengerEntitlementId));
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadEvidence(UUID passengerEntitlementId, Long evidenceId) {
        log.info("[EntitlementReviewService.downloadEvidence] entitlement={} evidence={}", passengerEntitlementId, evidenceId);
        EntitlementEvidence evidence = findEvidence(passengerEntitlementId, evidenceId);
        Resource resource = evidenceStorage.loadAsResource(evidence.getStorageKey());
        String fileName = evidence.getDocumentType() + extensionOf(evidence.getStorageKey());
        String contentType = contentTypeOf(evidence.getStorageKey());
        long size = 0L;
        try {
            size = resource.contentLength();
        } catch (Exception ignored) {
            // length optional for stream
        }
        return new DownloadedEvidence(resource, fileName, contentType, size);
    }

    // Gives a signed URL for the evidence image of an application, so the browser opens it on the file store (UNI-86 Q12).
    @Override
    @Transactional(readOnly = true)
    public EvidenceUrlResponse evidenceUrl(UUID passengerEntitlementId, Long evidenceId) {
        log.info("[EntitlementReviewService.evidenceUrl] entitlement={} evidence={}", passengerEntitlementId, evidenceId);
        return evidenceStorage.createSignedUrl(findEvidence(passengerEntitlementId, evidenceId).getStorageKey());
    }

    // The evidence row of an existing application (UNI-102 Q3 b).
    private EntitlementEvidence findEvidence(UUID passengerEntitlementId, Long evidenceId) {
        requireEntitlement(passengerEntitlementId);
        return entitlementEvidenceRepository
                .findByPassengerEntitlementIdAndEvidenceId(passengerEntitlementId, evidenceId)
                .orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));
    }

    // Approves without a corrected date of birth. Source: UNI-102 Q8 b, Q9 a.
    @Override
    @Transactional
    public EntitlementApplicationResponse approve(UUID passengerEntitlementId, UUID reviewerUserAccountId) {
        return approve(passengerEntitlementId, reviewerUserAccountId, null);
    }

    // Approves; for FREE_ELDERLY the staff confirm the age and the pending citizen ID they compared with the face. Source: UNI-97 SPECS §4.15 Q102, Q104; PLAN §15.8 D34.
    @Override
    @Transactional
    public EntitlementApplicationResponse approve(UUID passengerEntitlementId, UUID reviewerUserAccountId, LocalDate confirmedDateOfBirth) {
        log.info("[EntitlementReviewService.approve] {} by {}", passengerEntitlementId, reviewerUserAccountId);
        ensureStaff(reviewerUserAccountId);
        PassengerEntitlement entitlement = requireEntitlement(passengerEntitlementId);
        if (!"PENDING".equals(entitlement.getApprovalStatus())) {
            throw new AppException(ErrorCode.ENTITLEMENT_NOT_PENDING);
        }
        // An application filed in the app carries the rider's face photo. A later application reuses the photo already on file.
        entitlementFacePhotoReuse.copyOnto(entitlement.getPassengerId(), passengerEntitlementId);
        if ("APP".equals(entitlement.getSourceChannel()) && entitlementEvidenceRepository
                .findByPassengerEntitlementIdOrderByEvidenceIdAsc(passengerEntitlementId).stream()
                .noneMatch(e -> "FACE_PHOTO".equals(e.getDocumentType()))) {
            log.warn("[EntitlementReviewService.approve] {} has no face photo yet", passengerEntitlementId);
            throw new AppException(ErrorCode.ENTITLEMENT_FACE_PHOTO_REQUIRED);
        }
        EntitlementType type = entitlementTypeRepository.findById(entitlement.getEntitlementTypeId())
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_TYPE_NOT_FOUND));
        if (FREE_ELDERLY.equals(type.getEntitlementCode())) {
            confirmSeniorAgeAndIdentity(entitlement, confirmedDateOfBirth, reviewerUserAccountId);
        } else {
            // A citizen ID still waiting for staff is approved with the application (SPECS §4.18 Q130).
            pendingIdentityOf(entitlement.getPassengerId())
                    .ifPresent(identity -> identityReviewService.approve(identity.getPassengerIdentityId(), reviewerUserAccountId));
        }
        List<EntitlementEvidence> files = entitlementEvidenceRepository.findByPassengerEntitlementIdOrderByEvidenceIdAsc(passengerEntitlementId)
                .stream().filter(file -> file.getDeletedAt() == null).toList();
        files.forEach(file -> {
            file.setReviewStatus("ACCEPTED");
            file.setRejectReason(null);
        });
        entitlementEvidenceRepository.saveAllAndFlush(files);
        // The approval day is the Vietnam day.
        LocalDate today = vn.unipass.domain.ledger.LedgerBusinessDate.of(clock.instant());
        entitlement.setApprovalStatus("APPROVED");
        entitlement.setValidFrom(today);
        if (type.getDefaultValidityMonths() != null) {
            entitlement.setValidTo(today.plusMonths(type.getDefaultValidityMonths()));
        } else {
            entitlement.setValidTo(null);
        }
        entitlement.setReviewedBy(reviewerUserAccountId);
        entitlement.setReviewedAt(OffsetDateTime.now(clock));
        entitlement.setRejectReason(null);
        entitlement.setUpdatedBy(reviewerUserAccountId);
        passengerEntitlementRepository.saveAndFlush(entitlement);
        // Tells the passenger the review result (UNI-81 Q5, B15).
        notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.ENTITLEMENT_REVIEWED, entitlement.getPassengerId(),
                Map.of("entitlementName", type.getEntitlementName(), "result", "duyệt",
                        "reviewedAt", NotificationFormats.dateTime(entitlement.getReviewedAt()), "reasonLine", "",
                        "detailLine", validityLine(entitlement)), Map.of(),
                Map.of("passengerEntitlementId", passengerEntitlementId.toString())));
        systemLogService.log("EntitlementReviewService", "approve", "INFO",
                "entitlement=" + passengerEntitlementId);
        return toResponse(entitlement);
    }

    // Rejects with one reason for the whole application, as older clients do: a FREE_ELDERLY application also rejects its pending
    // citizen ID. Source: UNI-102 Q8 b; UNI-97 SPECS §4.15 Q105.
    @Override
    @Transactional
    public EntitlementApplicationResponse reject(UUID passengerEntitlementId, UUID reviewerUserAccountId, String rejectReason) {
        log.info("[EntitlementReviewService.reject] {} by {}", passengerEntitlementId, reviewerUserAccountId);
        ensureStaff(reviewerUserAccountId);
        if (rejectReason == null || rejectReason.isBlank()) {
            throw new AppException(ErrorCode.ENTITLEMENT_REJECT_REASON_REQUIRED);
        }
        PassengerEntitlement entitlement = requirePending(passengerEntitlementId);
        EntitlementType type = entitlementTypeRepository.findById(entitlement.getEntitlementTypeId()).orElse(null);
        String reason = rejectReason.strip();
        markRejected(entitlement, reviewerUserAccountId, reason);
        if (type != null && FREE_ELDERLY.equals(type.getEntitlementCode())) {
            pendingIdentityOf(entitlement.getPassengerId())
                    .ifPresent(identity -> identityReviewService.reject(identity.getPassengerIdentityId(), reviewerUserAccountId, reason));
        }
        tellRejected(entitlement, type, reason, " Vui lòng kiểm tra lý do và nộp lại hồ sơ.");
        systemLogService.log("EntitlementReviewService", "reject", "INFO", "entitlement=" + passengerEntitlementId);
        return toResponse(entitlement);
    }

    // Rejects part by part: each part staff found wrong keeps its own note, the other files pass, a wrong citizen ID is rejected
    // with its note and a citizen ID that passed stays PENDING for the next review. Source: UNI-97 SPECS §4.18 Q125 to Q129.
    @Override
    @Transactional
    public EntitlementApplicationResponse reject(UUID passengerEntitlementId, UUID reviewerUserAccountId, List<RejectPart> parts) {
        log.info("[EntitlementReviewService.reject] {} by {} parts={}", passengerEntitlementId, reviewerUserAccountId,
                parts == null ? 0 : parts.size());
        ensureStaff(reviewerUserAccountId);
        Map<EntitlementRejectPart, String> notes = notesByPart(parts);
        PassengerEntitlement entitlement = requirePending(passengerEntitlementId);
        EntitlementType type = entitlementTypeRepository.findById(entitlement.getEntitlementTypeId()).orElse(null);
        List<EntitlementEvidence> files = entitlementEvidenceRepository
                .findByPassengerEntitlementIdOrderByEvidenceIdAsc(passengerEntitlementId).stream()
                .filter(file -> file.getDeletedAt() == null)
                .toList();
        boolean hasProof = files.stream().anyMatch(file -> !FACE_PHOTO_TYPE.equals(file.getDocumentType()));
        boolean hasFace = files.stream().anyMatch(file -> FACE_PHOTO_TYPE.equals(file.getDocumentType()));
        if ((notes.containsKey(EntitlementRejectPart.PROOF) && !hasProof) || (notes.containsKey(EntitlementRejectPart.FACE) && !hasFace)) {
            log.warn("[EntitlementReviewService.reject] {} has no file for a rejected part", passengerEntitlementId);
            throw new AppException(ErrorCode.ENTITLEMENT_REJECT_PART_INVALID);
        }
        PassengerIdentity identity = null;
        if (notes.containsKey(EntitlementRejectPart.IDENTITY)) {
            identity = pendingIdentityOf(entitlement.getPassengerId()).orElseThrow(() -> {
                log.warn("[EntitlementReviewService.reject] {} citizen ID is not pending", passengerEntitlementId);
                return new AppException(ErrorCode.ENTITLEMENT_REJECT_IDENTITY_NOT_PENDING);
            });
        }
        for (EntitlementEvidence file : files) {
            EntitlementRejectPart part = FACE_PHOTO_TYPE.equals(file.getDocumentType()) ? EntitlementRejectPart.FACE : EntitlementRejectPart.PROOF;
            String note = notes.get(part);
            file.setReviewStatus(note == null ? "ACCEPTED" : "REJECTED");
            file.setRejectReason(note);
        }
        entitlementEvidenceRepository.saveAllAndFlush(files);
        String summary = rejectSummary(notes);
        markRejected(entitlement, reviewerUserAccountId, summary);
        if (identity != null) {
            identityReviewService.reject(identity.getPassengerIdentityId(), reviewerUserAccountId, notes.get(EntitlementRejectPart.IDENTITY));
        }
        tellRejected(entitlement, type, summary, " Vui lòng nộp lại: " + partNames(notes) + ".");
        systemLogService.log("EntitlementReviewService", "reject", "INFO",
                "entitlement=" + passengerEntitlementId + " parts=" + notes.keySet());
        return toResponse(entitlement);
    }

    // The notes by part; every part once, each with a note. Source: UNI-97 SPECS §4.18 Q125.
    private static Map<EntitlementRejectPart, String> notesByPart(List<RejectPart> parts) {
        if (parts == null || parts.isEmpty()) {
            throw new AppException(ErrorCode.ENTITLEMENT_REJECT_REASON_REQUIRED);
        }
        Map<EntitlementRejectPart, String> notes = new EnumMap<>(EntitlementRejectPart.class);
        for (RejectPart part : parts) {
            if (part == null || part.getPart() == null || part.getReason() == null || part.getReason().isBlank()
                    || part.getReason().strip().length() > 300 || notes.containsKey(part.getPart())) {
                throw new AppException(ErrorCode.ENTITLEMENT_REJECT_PART_INVALID);
            }
            notes.put(part.getPart(), part.getReason().strip());
        }
        return notes;
    }

    // One line for the application and the notification, the part notes joined; the full notes stay on each file. Source: SPECS §4.18.
    private static String rejectSummary(Map<EntitlementRejectPart, String> notes) {
        StringBuilder line = new StringBuilder();
        notes.forEach((part, note) -> {
            if (line.length() > 0) {
                line.append("; ");
            }
            line.append(partName(part)).append(": ").append(note);
        });
        return line.length() <= 300 ? line.toString() : line.substring(0, 299) + "…";
    }

    // The part names in the order staff see them, for the passenger's notice. Source: SPECS §4.18 Q129.
    private static String partNames(Map<EntitlementRejectPart, String> notes) {
        return String.join(", ", notes.keySet().stream().map(EntitlementReviewServiceImpl::partName).toList());
    }

    // The Vietnamese name of a part. Source: SPECS §4.18 Q125.
    private static String partName(EntitlementRejectPart part) {
        return switch (part) {
            case IDENTITY -> "căn cước";
            case PROOF -> "giấy tờ minh chứng";
            case FACE -> "ảnh khuôn mặt";
        };
    }

    // The application that staff may still decide on. Source: UNI-102 Q8 b.
    private PassengerEntitlement requirePending(UUID passengerEntitlementId) {
        PassengerEntitlement entitlement = requireEntitlement(passengerEntitlementId);
        if (!"PENDING".equals(entitlement.getApprovalStatus())) {
            throw new AppException(ErrorCode.ENTITLEMENT_NOT_PENDING);
        }
        return entitlement;
    }

    // The newest citizen ID of the passenger while it still waits for staff. Source: UNI-97 SPECS §4.17 Q119.
    private java.util.Optional<PassengerIdentity> pendingIdentityOf(UUID passengerId) {
        return passengerIdentityRepository.findFirstByPassengerIdOrderByCreatedAtDesc(passengerId)
                .filter(identity -> identity.getReviewStatus() == IdentityReviewStatus.PENDING);
    }

    // Writes the rejection on the application. Source: UNI-102 Q8 b.
    private void markRejected(PassengerEntitlement entitlement, UUID reviewerUserAccountId, String reason) {
        entitlement.setApprovalStatus("REJECTED");
        entitlement.setRejectReason(reason);
        entitlement.setReviewedBy(reviewerUserAccountId);
        entitlement.setReviewedAt(OffsetDateTime.now(clock));
        entitlement.setUpdatedBy(reviewerUserAccountId);
        passengerEntitlementRepository.saveAndFlush(entitlement);
    }

    // Tells the passenger the result, the reason and what to send again. Source: UNI-81 Q5, B15.
    private void tellRejected(PassengerEntitlement entitlement, EntitlementType type, String reason, String detailLine) {
        notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.ENTITLEMENT_REVIEWED, entitlement.getPassengerId(),
                Map.of("entitlementName", type == null ? "" : type.getEntitlementName(), "result", "từ chối",
                        "reviewedAt", NotificationFormats.dateTime(entitlement.getReviewedAt()),
                        "reasonLine", " Lý do: " + reason + ".",
                        "detailLine", detailLine), Map.of(),
                Map.of("passengerEntitlementId", entitlement.getPassengerEntitlementId().toString())));
    }

    // Staff confirm the age on the day of approval (the date they may have corrected) and approve the pending citizen ID with the face they compared. Source: UNI-97 SPECS §4.15 Q102, Q104; PLAN §15.8 D34.
    private void confirmSeniorAgeAndIdentity(PassengerEntitlement entitlement, LocalDate confirmedDateOfBirth, UUID reviewerUserAccountId) {
        Passenger passenger = passengerRepository.findById(entitlement.getPassengerId())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        PassengerIdentity identity = passengerIdentityRepository
                .findFirstByPassengerIdOrderByCreatedAtDesc(passenger.getPassengerId()).orElse(null);
        LocalDate stored = identity != null && identity.getIdDateOfBirth() != null ? identity.getIdDateOfBirth() : passenger.getDateOfBirth();
        LocalDate dateOfBirth = confirmedDateOfBirth != null ? confirmedDateOfBirth : stored;
        LocalDate today = vn.unipass.domain.ledger.LedgerBusinessDate.of(clock.instant());
        if (dateOfBirth == null || dateOfBirth.isAfter(today) || Period.between(dateOfBirth, today).getYears() < SENIOR_AGE_YEARS) {
            log.warn("[EntitlementReviewService.approve] {} is not 60 on {}", entitlement.getPassengerEntitlementId(), today);
            throw new AppException(ErrorCode.ENTITLEMENT_SENIOR_UNDER_AGE);
        }
        if (confirmedDateOfBirth != null && !confirmedDateOfBirth.equals(stored)) {
            if (identity != null) {
                identity.setIdDateOfBirth(confirmedDateOfBirth);
                identity.setUpdatedBy(reviewerUserAccountId);
                passengerIdentityRepository.saveAndFlush(identity);
            }
            passenger.setDateOfBirth(confirmedDateOfBirth);
            passenger.setUpdatedBy(reviewerUserAccountId);
            passengerRepository.saveAndFlush(passenger);
            systemLogService.log("EntitlementReviewService", "approve", "INFO",
                    "date of birth corrected entitlement=" + entitlement.getPassengerEntitlementId()
                            + " passenger=" + passenger.getPassengerId() + " old=" + stored + " new=" + confirmedDateOfBirth
                            + " reviewer=" + reviewerUserAccountId);
        }
        if (identity != null && identity.getReviewStatus() == IdentityReviewStatus.PENDING) {
            identityReviewService.approve(identity.getPassengerIdentityId(), reviewerUserAccountId);
        }
    }

    // The validity of an approved entitlement as a sentence; no end date means it does not expire (DefaultValidityMonths empty).
    private static String validityLine(PassengerEntitlement entitlement) {
        String from = NotificationFormats.date(entitlement.getValidFrom());
        return entitlement.getValidTo() == null
                ? " Miễn giảm có hiệu lực từ " + from + ", không giới hạn thời hạn."
                : " Miễn giảm có hiệu lực từ " + from + " đến " + NotificationFormats.date(entitlement.getValidTo()) + ".";
    }

    private void ensureStaff(UUID userAccountId) {
        if (!staffRepository.existsById(userAccountId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    private PassengerEntitlement requireEntitlement(UUID id) {
        return passengerEntitlementRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_APPLICATION_NOT_FOUND));
    }

    private EntitlementApplicationResponse toResponse(PassengerEntitlement entitlement) {
        EntitlementType type = entitlementTypeRepository.findById(entitlement.getEntitlementTypeId())
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_TYPE_NOT_FOUND));
        String passengerName = passengerRepository.findById(entitlement.getPassengerId())
                .map(Passenger::getFullName)
                .orElse("");
        entitlementFacePhotoReuse.copyOnto(entitlement.getPassengerId(), entitlement.getPassengerEntitlementId());
        List<EntitlementEvidenceResponse> evidence = entitlementEvidenceRepository
                .findByPassengerEntitlementIdOrderByEvidenceIdAsc(entitlement.getPassengerEntitlementId())
                .stream()
                .map(passengerEntitlementMapper::toEvidenceResponse)
                .toList();
        EntitlementApplicationResponse response = passengerEntitlementMapper.toApplicationResponse(
                entitlement, type.getEntitlementCode(), type.getEntitlementClass(), passengerName, evidence);
        if (response != null && FREE_ELDERLY.equals(type.getEntitlementCode())) {
            response.setPassengerDateOfBirth(storedDateOfBirth(entitlement.getPassengerId()));
        }
        if (response != null && "PENDING".equals(entitlement.getApprovalStatus())) {
            response.setPassengerIdentityReviewStatus(passengerIdentityRepository
                    .findFirstByPassengerIdOrderByCreatedAtDesc(entitlement.getPassengerId())
                    .map(identity -> identity.getReviewStatus().name())
                    .orElse(null));
        }
        return response;
    }

    // The date of birth staff compare with the card: the citizen ID reading first, else the profile. Source: UNI-97 SPECS §4.15 Q104.
    private LocalDate storedDateOfBirth(UUID passengerId) {
        return passengerIdentityRepository.findFirstByPassengerIdOrderByCreatedAtDesc(passengerId)
                .map(PassengerIdentity::getIdDateOfBirth)
                .or(() -> passengerRepository.findById(passengerId).map(Passenger::getDateOfBirth))
                .orElse(null);
    }

    private static String extensionOf(String storageKey) {
        int dot = storageKey.lastIndexOf('.');
        return dot < 0 ? "" : storageKey.substring(dot).toLowerCase(Locale.ROOT);
    }

    private static String contentTypeOf(String storageKey) {
        String ext = extensionOf(storageKey);
        if (".png".equals(ext)) {
            return "image/png";
        }
        if (".webp".equals(ext)) {
            return "image/webp";
        }
        return "image/jpeg";
    }
}
