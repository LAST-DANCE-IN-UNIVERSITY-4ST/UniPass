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
import vn.unipass.dto.response.identity.IdentityReviewResponse;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.enums.IdentityVerifiedMethod;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.PassengerIdentityMapper;
import vn.unipass.repository.EntitlementTypeRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.service.IdentityReviewService;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.PhotoStorageService;
import vn.unipass.service.SystemLogService;

/**
 * Approves or rejects PENDING identity rows and sets COUNTER_VERIFIED. Source: docs/database/03 §4.1–4.2; UNI-103 Q3, Q6, Q9.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class IdentityReviewServiceImpl implements IdentityReviewService {

    PassengerIdentityRepository passengerIdentityRepository;
    PassengerRepository passengerRepository;
    StaffRepository staffRepository;
    PhotoStorageService photoStorageService;
    PassengerIdentityMapper passengerIdentityMapper;
    SystemLogService systemLogService;
    Clock clock;
    NotificationPublisher notificationPublisher;
    EntitlementDerivationServiceImpl entitlementDerivationService;
    PassengerEntitlementRepository passengerEntitlementRepository;
    EntitlementTypeRepository entitlementTypeRepository;

    @Override
    @Transactional(readOnly = true)
    public List<IdentityReviewResponse> list(String reviewStatus) {
        log.info("[IdentityReviewService.list] status={}", reviewStatus);
        List<PassengerIdentity> rows;
        if (reviewStatus == null || reviewStatus.isBlank()) {
            rows = passengerIdentityRepository.findAllByOrderByCreatedAtDesc().stream()
                    .filter(i -> i.getReviewStatus() != null)
                    .toList();
        } else {
            IdentityReviewStatus status = parseStatus(reviewStatus);
            rows = passengerIdentityRepository.findByReviewStatusOrderByCreatedAtDesc(status);
        }
        return rows.stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public IdentityReviewResponse get(Long passengerIdentityId) {
        log.info("[IdentityReviewService.get] {}", passengerIdentityId);
        return toResponse(requireIdentity(passengerIdentityId));
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadPhoto(Long passengerIdentityId, String side) {
        log.info("[IdentityReviewService.downloadPhoto] {} side={}", passengerIdentityId, side);
        PassengerIdentity identity = requireIdentity(passengerIdentityId);
        String storageKey = resolvePhotoKey(identity, side);
        if (storageKey == null || storageKey.isBlank()) {
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        }
        Resource resource = photoStorageService.loadAsResource(storageKey);
        String sideLabel = isBackSide(side) ? "back" : "front";
        String fileName = "identity-" + identity.getPassengerIdentityId() + "-" + sideLabel + extensionOf(storageKey);
        String contentType = contentTypeOf(storageKey);
        long size = 0L;
        try {
            size = resource.contentLength();
        } catch (Exception ignored) {
            // optional
        }
        return new DownloadedEvidence(resource, fileName, contentType, size);
    }

    private static String resolvePhotoKey(PassengerIdentity identity, String side) {
        if (isBackSide(side)) {
            return identity.getPhotoBackStorageKey();
        }
        return identity.getPhotoStorageKey();
    }

    private static boolean isBackSide(String side) {
        if (side == null || side.isBlank()) {
            return false;
        }
        return "back".equalsIgnoreCase(side.strip());
    }

    @Override
    @Transactional
    public IdentityReviewResponse approve(Long passengerIdentityId, UUID reviewerUserAccountId) {
        log.info("[IdentityReviewService.approve] {} by {}", passengerIdentityId, reviewerUserAccountId);
        ensureStaff(reviewerUserAccountId);
        PassengerIdentity identity = requireIdentity(passengerIdentityId);
        if (identity.getReviewStatus() != IdentityReviewStatus.PENDING) {
            throw new AppException(ErrorCode.IDENTITY_NOT_PENDING);
        }
        Passenger passenger = passengerRepository.findById(identity.getPassengerId())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        OffsetDateTime now = OffsetDateTime.now(clock);
        identity.setReviewStatus(IdentityReviewStatus.APPROVED);
        identity.setRejectReason(null);
        identity.setVerifiedAt(now);
        identity.setVerifiedMethod(IdentityVerifiedMethod.COUNTER_MANUAL);
        identity.setVerifiedBy(reviewerUserAccountId);
        identity.setUpdatedBy(reviewerUserAccountId);
        passengerIdentityRepository.clearPrimaryForPassenger(passenger.getPassengerId());
        identity.setPrimary(true);
        passengerIdentityRepository.saveAndFlush(identity);

        boolean profileChanged = false;
        if (identity.getIdFullName() != null && !identity.getIdFullName().equals(passenger.getFullName())) {
            passenger.setFullName(identity.getIdFullName());
            profileChanged = true;
        }
        if (passenger.getDateOfBirth() == null && identity.getIdDateOfBirth() != null) {
            passenger.setDateOfBirth(identity.getIdDateOfBirth());
            profileChanged = true;
        }
        if (passenger.getVerificationLevel() != PassengerVerificationLevel.EKYC_ID) {
            passenger.setVerificationLevel(PassengerVerificationLevel.COUNTER_VERIFIED);
            profileChanged = true;
        }
        if (profileChanged) {
            passenger.setUpdatedBy(reviewerUserAccountId);
            passengerRepository.saveAndFlush(passenger);
        }
        LocalDate today = LocalDate.now(clock);
        entitlementDerivationService.deriveForPassengerId(passenger.getPassengerId(), today);
        int ageYears = passenger.getDateOfBirth() == null ? -1 : Period.between(passenger.getDateOfBirth(), today).getYears();
        String nextStep = ageYears >= 60
                ? "Bạn được miễn tiền vé. Không cần mua vé. Quẹt thẻ khi lên xe và xuống xe."
                : "Bạn đã có thể nộp hồ sơ miễn giảm trên ứng dụng.";

        // Tells the passenger the review result (UNI-81 Q5, B15).
        notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.IDENTITY_REVIEWED, passenger.getPassengerId(),
                Map.of("result", "duyệt", "idMask", NotificationFormats.maskedId(identity.getIdNumberLast4()),
                        "reviewedAt", NotificationFormats.dateTime(now), "reasonLine", "",
                        "nextStep", nextStep),
                Map.of(), Map.of("passengerIdentityId", passengerIdentityId)));
        systemLogService.log("IdentityReviewService", "approve", "INFO",
                "identity=" + passengerIdentityId + " passenger=" + passenger.getPassengerId());
        log.info("[IdentityReviewService.approve] done {}", passengerIdentityId);
        return toResponse(identity, passenger);
    }

    @Override
    @Transactional
    public IdentityReviewResponse reject(Long passengerIdentityId, UUID reviewerUserAccountId, String rejectReason) {
        log.info("[IdentityReviewService.reject] {} by {}", passengerIdentityId, reviewerUserAccountId);
        ensureStaff(reviewerUserAccountId);
        if (rejectReason == null || rejectReason.isBlank() || rejectReason.length() > 300) {
            throw new AppException(ErrorCode.IDENTITY_REJECT_REASON_REQUIRED);
        }
        PassengerIdentity identity = requireIdentity(passengerIdentityId);
        if (identity.getReviewStatus() != IdentityReviewStatus.PENDING) {
            throw new AppException(ErrorCode.IDENTITY_NOT_PENDING);
        }
        identity.setReviewStatus(IdentityReviewStatus.REJECTED);
        identity.setRejectReason(rejectReason.strip());
        identity.setUpdatedBy(reviewerUserAccountId);
        passengerIdentityRepository.saveAndFlush(identity);
        rejectApplicationsWaitingOnIdentity(identity.getPassengerId(), reviewerUserAccountId, rejectReason.strip());

        // Tells the passenger the review result and the reason (UNI-81 Q5, B15).
        notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.IDENTITY_REVIEWED, identity.getPassengerId(),
                Map.of("result", "từ chối", "idMask", NotificationFormats.maskedId(identity.getIdNumberLast4()),
                        "reviewedAt", NotificationFormats.dateTime(OffsetDateTime.now(clock)),
                        "reasonLine", " Lý do: " + rejectReason.strip() + ".",
                        "nextStep", "Vui lòng kiểm tra lý do và nộp lại hồ sơ."),
                Map.of(), Map.of("passengerIdentityId", passengerIdentityId)));
        systemLogService.log("IdentityReviewService", "reject", "INFO", "identity=" + passengerIdentityId);
        log.info("[IdentityReviewService.reject] done {}", passengerIdentityId);
        return toResponse(identity);
    }

    // A rejected citizen ID leaves no concession application waiting on it, so the passenger is never stuck on the waiting
    // screen and files again from the citizen ID. Source: UNI-97 SPECS §4.17 Q123.
    private void rejectApplicationsWaitingOnIdentity(UUID passengerId, UUID reviewerUserAccountId, String reason) {
        List<PassengerEntitlement> waiting = passengerEntitlementRepository.findByPassengerIdAndApprovalStatus(passengerId, "PENDING");
        if (waiting.isEmpty()) {
            return;
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        for (PassengerEntitlement application : waiting) {
            application.setApprovalStatus("REJECTED");
            application.setRejectReason(reason);
            application.setReviewedBy(reviewerUserAccountId);
            application.setReviewedAt(now);
            application.setUpdatedBy(reviewerUserAccountId);
        }
        passengerEntitlementRepository.saveAllAndFlush(waiting);
        Map<Short, String> names = new java.util.HashMap<>();
        entitlementTypeRepository.findAllById(waiting.stream().map(PassengerEntitlement::getEntitlementTypeId).distinct().toList())
                .forEach(type -> names.put(type.getEntitlementTypeId(), type.getEntitlementName()));
        for (PassengerEntitlement application : waiting) {
            notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.ENTITLEMENT_REVIEWED, passengerId,
                    Map.of("entitlementName", names.getOrDefault(application.getEntitlementTypeId(), ""), "result", "từ chối",
                            "reviewedAt", NotificationFormats.dateTime(now),
                            "reasonLine", " Lý do: " + reason + ".",
                            "detailLine", " Căn cước bị từ chối. Vui lòng chụp lại căn cước và nộp lại hồ sơ."), Map.of(),
                    Map.of("passengerEntitlementId", application.getPassengerEntitlementId().toString())));
        }
        log.info("[IdentityReviewService.reject] {} pending concession application(s) of passenger {} rejected with the citizen ID", waiting.size(), passengerId);
        systemLogService.log("IdentityReviewService", "reject", "INFO",
                "passenger=" + passengerId + " concession applications rejected with the citizen ID: " + waiting.size());
    }

    private IdentityReviewResponse toResponse(PassengerIdentity identity) {
        Passenger passenger = passengerRepository.findById(identity.getPassengerId())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        return toResponse(identity, passenger);
    }

    private IdentityReviewResponse toResponse(PassengerIdentity identity, Passenger passenger) {
        return passengerIdentityMapper.toReviewResponse(
                identity, passenger.getFullName(), passenger.getVerificationLevel());
    }

    private PassengerIdentity requireIdentity(Long id) {
        return passengerIdentityRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.IDENTITY_NOT_FOUND));
    }

    private void ensureStaff(UUID userAccountId) {
        if (!staffRepository.existsById(userAccountId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    private static IdentityReviewStatus parseStatus(String raw) {
        try {
            return IdentityReviewStatus.valueOf(raw.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    private static String extensionOf(String key) {
        int dot = key.lastIndexOf('.');
        return dot >= 0 ? key.substring(dot) : ".bin";
    }

    private static String contentTypeOf(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }
}
