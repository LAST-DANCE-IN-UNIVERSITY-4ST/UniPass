package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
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
import vn.unipass.service.ConcessionRefundService;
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

    private static final int REFUND_ATTEMPTS = 3;
    private static final String FREE_ELDERLY = "FREE_ELDERLY";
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
    ConcessionRefundService concessionRefundService;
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
        }
        // The approval day is the Vietnam day, the same day the refund counts from (UNI-90 review Q6).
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
        // Refunds the price difference of month passes bought before this approval, with a bill and a notice (UNI-90 SPECS 4b, 4c).
        refundAfterCommit(entitlement, type, reviewerUserAccountId);
        systemLogService.log("EntitlementReviewService", "approve", "INFO",
                "entitlement=" + passengerEntitlementId);
        return toResponse(entitlement);
    }

    // Runs the refund once the approval has committed, in its own transaction; an error is logged and never undoes the approval (UNI-90 SPECS 4b R5).
    private void refundAfterCommit(PassengerEntitlement entitlement, EntitlementType type, UUID reviewerUserAccountId) {
        Runnable refund = () -> {
            // A pass tapped at the same moment can bump its row version; three tries cover that, then the error is logged (UNI-90 review round 2 M1).
            for (int attempt = 1; attempt <= REFUND_ATTEMPTS; attempt++) {
                try {
                    concessionRefundService.refundOnApproval(entitlement, type, reviewerUserAccountId);
                    return;
                } catch (RuntimeException e) {
                    log.error("[EntitlementReviewService.refundAfterCommit] refund attempt {} failed for entitlement {}", attempt,
                            entitlement.getPassengerEntitlementId(), e);
                    if (attempt == REFUND_ATTEMPTS) {
                        systemLogService.log("EntitlementReviewService", "refundAfterCommit", "ERROR",
                                "Concession refund failed for entitlement " + entitlement.getPassengerEntitlementId() + ": " + e.getClass().getSimpleName());
                    }
                }
            }
        };
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            refund.run();
                        }
                    });
        } else {
            refund.run();
        }
    }

    // Staff refuse a pending application with a reason the rider sees; a FREE_ELDERLY refusal also refuses the pending citizen ID. Source: UNI-97 PLAN §15.8 D35.
    @Override
    @Transactional
    public EntitlementApplicationResponse reject(
            UUID passengerEntitlementId, UUID reviewerUserAccountId, String rejectReason) {
        log.info("[EntitlementReviewService.reject] {} by {}", passengerEntitlementId, reviewerUserAccountId);
        ensureStaff(reviewerUserAccountId);
        if (rejectReason == null || rejectReason.isBlank()) {
            throw new AppException(ErrorCode.ENTITLEMENT_REJECT_REASON_REQUIRED);
        }
        PassengerEntitlement entitlement = requireEntitlement(passengerEntitlementId);
        if (!"PENDING".equals(entitlement.getApprovalStatus())) {
            throw new AppException(ErrorCode.ENTITLEMENT_NOT_PENDING);
        }
        entitlement.setApprovalStatus("REJECTED");
        entitlement.setRejectReason(rejectReason.strip());
        entitlement.setReviewedBy(reviewerUserAccountId);
        entitlement.setReviewedAt(OffsetDateTime.now(clock));
        entitlement.setUpdatedBy(reviewerUserAccountId);
        passengerEntitlementRepository.saveAndFlush(entitlement);
        // Tells the passenger the review result and the reason (UNI-81 Q5, B15).
        EntitlementType rejectedType = entitlementTypeRepository.findById(entitlement.getEntitlementTypeId()).orElse(null);
        String entitlementName = rejectedType == null ? "" : rejectedType.getEntitlementName();
        if (rejectedType != null && FREE_ELDERLY.equals(rejectedType.getEntitlementCode())) {
            rejectPendingIdentity(entitlement.getPassengerId(), reviewerUserAccountId, rejectReason.strip());
        }
        notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.ENTITLEMENT_REVIEWED, entitlement.getPassengerId(),
                Map.of("entitlementName", entitlementName, "result", "từ chối",
                        "reviewedAt", NotificationFormats.dateTime(entitlement.getReviewedAt()),
                        "reasonLine", " Lý do: " + rejectReason.strip() + ".",
                        "detailLine", " Vui lòng kiểm tra lý do và nộp lại hồ sơ."), Map.of(),
                Map.of("passengerEntitlementId", passengerEntitlementId.toString())));
        systemLogService.log("EntitlementReviewService", "reject", "INFO",
                "entitlement=" + passengerEntitlementId);
        return toResponse(entitlement);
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

    // A refused senior application also refuses the pending citizen ID, so the rider can send it again. Source: UNI-97 SPECS §4.15; PLAN §15.8 D35.
    private void rejectPendingIdentity(UUID passengerId, UUID reviewerUserAccountId, String reason) {
        passengerIdentityRepository.findFirstByPassengerIdOrderByCreatedAtDesc(passengerId)
                .filter(identity -> identity.getReviewStatus() == IdentityReviewStatus.PENDING)
                .ifPresent(identity -> identityReviewService.reject(identity.getPassengerIdentityId(), reviewerUserAccountId, reason));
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
