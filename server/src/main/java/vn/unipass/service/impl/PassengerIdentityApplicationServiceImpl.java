package vn.unipass.service.impl;

import org.springframework.dao.DataIntegrityViolationException;
import vn.unipass.service.CccdOcrService;
import vn.unipass.service.calculator.IdentityMatchCalculator;
import vn.unipass.enums.IdentityVerifiedMethod;
import vn.unipass.dto.response.identity.CccdOcrResponse;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.Clock;
import java.time.Period;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
import vn.unipass.dto.response.identity.PassengerIdentityApplicationResponse;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.IdentityType;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.PassengerIdentityMapper;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.security.IdNumberEncryptor;
import vn.unipass.security.IdNumberHasher;
import vn.unipass.service.PassengerIdentityApplicationService;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.PhotoStorageService;
import vn.unipass.service.SystemLogService;

/**
 * Passenger uploads CCCD front and back photos for counter verification.
 * Source: docs/database/03 §4.2; UNI-103 Q1 a, Q5 a, Q7 a, Q12 b.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerIdentityApplicationServiceImpl implements PassengerIdentityApplicationService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    PassengerRepository passengerRepository;
    PassengerIdentityRepository passengerIdentityRepository;
    PhotoStorageService photoStorageService;
    IdNumberHasher idNumberHasher;
    IdNumberEncryptor idNumberEncryptor;
    PassengerIdentityMapper passengerIdentityMapper;
    SystemLogService systemLogService;
    NotificationPublisher notificationPublisher;
    CccdOcrService cccdOcrService;
    EntitlementDerivationServiceImpl entitlementDerivationService;
    Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PassengerIdentityStatusResponse getMyStatus(UUID userAccountId) {
        log.info("[PassengerIdentityApplicationService.getMyStatus] user={}", userAccountId);
        Passenger passenger = requirePassenger(userAccountId);
        PassengerIdentity latest = passengerIdentityRepository
                .findFirstByPassengerIdOrderByCreatedAtDesc(passenger.getPassengerId())
                .orElse(null);
        return toStatus(passenger, latest);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PassengerIdentityApplicationResponse> listMyApplications(UUID userAccountId) {
        log.info("[PassengerIdentityApplicationService.listMyApplications] user={}", userAccountId);
        Passenger passenger = requirePassenger(userAccountId);
        return passengerIdentityRepository
                .findByPassengerIdOrderByCreatedAtDesc(passenger.getPassengerId())
                .stream()
                .map(passengerIdentityMapper::toApplicationResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadMyPhoto(UUID userAccountId, Long passengerIdentityId, String side) {
        log.info(
                "[PassengerIdentityApplicationService.downloadMyPhoto] user={} identity={} side={}",
                userAccountId,
                passengerIdentityId,
                side);
        Passenger passenger = requirePassenger(userAccountId);
        PassengerIdentity identity = passengerIdentityRepository
                .findById(passengerIdentityId)
                .orElseThrow(() -> new AppException(ErrorCode.IDENTITY_NOT_FOUND));
        if (!passenger.getPassengerId().equals(identity.getPassengerId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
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

    @Override
    @Transactional
    public PassengerIdentityStatusResponse submit(
            UUID userAccountId, String idNumber, MultipartFile photoFront, MultipartFile photoBack) {
        log.info("[PassengerIdentityApplicationService.submit] user={}", userAccountId);
        Passenger passenger = requirePassenger(userAccountId);
        boolean cardOnFile = passengerIdentityRepository
                .findFirstByPassengerIdOrderByCreatedAtDesc(passenger.getPassengerId())
                .isPresent();
        if (isVerifiedEnough(passenger.getVerificationLevel()) && cardOnFile) {
            throw new AppException(ErrorCode.IDENTITY_ALREADY_VERIFIED);
        }
        if (passengerIdentityRepository.existsByPassengerIdAndReviewStatus(
                passenger.getPassengerId(), IdentityReviewStatus.PENDING)) {
            throw new AppException(ErrorCode.IDENTITY_PENDING_EXISTS);
        }
        String normalizedId = normalizeIdNumber(idNumber);
        validatePhoto(photoFront);
        validatePhoto(photoBack);
        byte[] idHash = idNumberHasher.hash(normalizedId);
        var existingByHash = passengerIdentityRepository.findByIdentityTypeAndIdNumberHash(IdentityType.CCCD, idHash);
        if (existingByHash.isPresent()) {
            PassengerIdentity existing = existingByHash.get();
            if (!existing.getPassengerId().equals(passenger.getPassengerId())) {
                throw new AppException(ErrorCode.IDENTITY_ID_NUMBER_TAKEN);
            }
            if (existing.getReviewStatus() != IdentityReviewStatus.REJECTED) {
                throw new AppException(ErrorCode.IDENTITY_PENDING_EXISTS);
            }
        }

        // The server reads both photos before anything is stored. The number must equal the one typed and the card must be in date;
        // otherwise nothing is kept and the rider is asked to take the photos again. No staff step (UNI-90, Q27).
        CccdOcrResponse card = readCard(photoFront, photoBack, normalizedId);

        // Both sides go to the store at the same time, not one after the other (UNI-86 Q5).
        List<String> photoKeys = photoStorageService.storeAll(List.of(photoFront, photoBack));
        String frontKey = photoKeys.get(0);
        String frontSha = sha256Of(photoFront);
        String backKey = photoKeys.get(1);
        String backSha = sha256Of(photoBack);

        PassengerIdentity identity;
        if (existingByHash.isPresent() && existingByHash.get().getReviewStatus() == IdentityReviewStatus.REJECTED) {
            identity = existingByHash.get();
            identity.setIdNumberEnc(idNumberEncryptor.encrypt(normalizedId));
            identity.setIdNumberLast4(last4(normalizedId));
            identity.setPhotoStorageKey(frontKey);
            identity.setPhotoSha256(frontSha);
            identity.setPhotoBackStorageKey(backKey);
            identity.setPhotoBackSha256(backSha);
            identity.setReviewStatus(IdentityReviewStatus.PENDING);
            identity.setRejectReason(null);
            identity.setVerifiedAt(null);
            identity.setVerifiedMethod(null);
            identity.setVerifiedBy(null);
            identity.setUpdatedBy(userAccountId);
            keepCardFacts(identity, card);
        } else {
            identity = PassengerIdentity.builder()
                    .passengerId(passenger.getPassengerId())
                    .identityType(IdentityType.CCCD)
                    .idNumberHash(idHash)
                    .idNumberEnc(idNumberEncryptor.encrypt(normalizedId))
                    .idNumberLast4(last4(normalizedId))
                    .isPrimary(false)
                    .photoStorageKey(frontKey)
                    .photoSha256(frontSha)
                    .photoBackStorageKey(backKey)
                    .photoBackSha256(backSha)
                    .reviewStatus(IdentityReviewStatus.PENDING)
                    .createdBy(userAccountId)
                    .updatedBy(userAccountId)
                    .build();
            keepCardFacts(identity, card);
        }
        try {
            identity = passengerIdentityRepository.saveAndFlush(identity);
        } catch (DataIntegrityViolationException ex) {
            // Two accounts sent the same ID number at the same moment: the unique key (IdentityType, IdNumberHash) let one through.
            log.warn("[PassengerIdentityApplicationService.submit] ID number already bound to another account (unique key)");
            throw new AppException(ErrorCode.IDENTITY_ID_NUMBER_TAKEN);
        }

        // OCR photos are not a chip read or VNeID. A rider aged 60 or older stays PENDING for staff
        // to compare the portrait and the card (1 to 3 working days) before FREE_ELDERLY is granted.
        if (seniorFromCard(card)) {
            return holdSeniorForReview(passenger, identity);
        }
        return approveByEkyc(passenger, identity, userAccountId, card);
    }

    private boolean seniorFromCard(CccdOcrResponse card) {
        return IdentityMatchCalculator.parseDate(card.getDateOfBirth())
                .map(dob -> Period.between(dob, LocalDate.now(clock)).getYears() >= 60)
                .orElse(false);
    }

    private PassengerIdentityStatusResponse holdSeniorForReview(Passenger passenger, PassengerIdentity identity) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.IDENTITY_RECEIVED, passenger.getPassengerId(),
                Map.of("idMask", NotificationFormats.maskedId(identity.getIdNumberLast4()),
                        "submittedAt", NotificationFormats.dateTime(now)),
                Map.of(), Map.of("passengerIdentityId", identity.getPassengerIdentityId())));
        systemLogService.log("PassengerIdentityApplicationService", "holdSeniorForReview", "INFO",
                "passenger=" + passenger.getPassengerId() + " identity=" + identity.getPassengerIdentityId());
        return toStatus(passenger, identity);
    }

    // Reads both photos on the server (the browser's values are not trusted): the number must equal the one typed and the card must
    // not be expired. A failed read keeps its own error (unreadable photo, wrong side, service down). Source: UNI-90 Q27.
    private CccdOcrResponse readCard(MultipartFile photoFront, MultipartFile photoBack, String normalizedId) {
        CccdOcrResponse ocr = cccdOcrService.extract(photoFront, photoBack);
        String read = ocr.getIdNumber() == null ? "" : ocr.getIdNumber().replaceAll("\\D", "");
        if (!read.equals(normalizedId)) {
            log.info("[PassengerIdentityApplicationService.readCard] the number read from the photo differs from the one typed");
            throw new AppException(ErrorCode.IDENTITY_NOT_MATCHED);
        }
        boolean expired = IdentityMatchCalculator.parseDate(ocr.getExpiryDate())
                .map(date -> date.isBefore(LocalDate.now(clock))).orElse(false);
        if (expired) {
            throw new AppException(ErrorCode.IDENTITY_CARD_EXPIRED);
        }
        return ocr;
    }

    // Keeps what was read from the card: a proof of a fare concession is later compared with these. Source: UNI-90 Q27.
    private static void keepCardFacts(PassengerIdentity identity, CccdOcrResponse card) {
        identity.setIdFullName(card.getFullName() == null || card.getFullName().isBlank() ? null : card.getFullName().strip());
        identity.setIdDateOfBirth(IdentityMatchCalculator.parseDate(card.getDateOfBirth()).orElse(null));
        identity.setIdPlaceOfOrigin(card.getPlaceOfOrigin() == null || card.getPlaceOfOrigin().isBlank() ? null : card.getPlaceOfOrigin().strip());
        identity.setIssuedDate(IdentityMatchCalculator.parseDate(card.getIssueDate()).orElse(null));
        identity.setExpiryDate(IdentityMatchCalculator.parseDate(card.getExpiryDate()).orElse(null));
    }

    // Approves the identity as eKYC and lifts the passenger to EKYC_ID; tells the passenger, not the staff. Source: UNI-90.
    private PassengerIdentityStatusResponse approveByEkyc(Passenger passenger, PassengerIdentity identity, UUID userAccountId,
            CccdOcrResponse card) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        identity.setReviewStatus(IdentityReviewStatus.APPROVED);
        identity.setRejectReason(null);
        identity.setVerifiedAt(now);
        identity.setVerifiedMethod(IdentityVerifiedMethod.EKYC_OCR);
        identity.setVerifiedBy(null);
        identity.setUpdatedBy(userAccountId);
        passengerIdentityRepository.clearPrimaryForPassenger(passenger.getPassengerId());
        identity.setPrimary(true);
        passengerIdentityRepository.saveAndFlush(identity);
        passenger.setVerificationLevel(PassengerVerificationLevel.EKYC_ID);
        // The name and the date of birth come from the card, not from what was typed; the date of birth locks once set.
        if (identity.getIdFullName() != null) {
            passenger.setFullName(identity.getIdFullName());
        }
        if (passenger.getDateOfBirth() == null && identity.getIdDateOfBirth() != null) {
            passenger.setDateOfBirth(identity.getIdDateOfBirth());
        }
        passenger.setUpdatedBy(userAccountId);
        passengerRepository.saveAndFlush(passenger);
        LocalDate today = LocalDate.now(clock);
        entitlementDerivationService.deriveForPassengerId(passenger.getPassengerId(), today);
        int ageYears = passenger.getDateOfBirth() == null ? -1 : Period.between(passenger.getDateOfBirth(), today).getYears();
        String nextStep = ageYears >= 60
                ? "Bạn thuộc đối tượng miễn 100% giá vé (người cao tuổi). Bạn không cần mua vé, chỉ cần quẹt thẻ khi đi xe."
                : "Bạn đã có thể mua vé và nộp hồ sơ miễn giảm.";
        notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.IDENTITY_REVIEWED, passenger.getPassengerId(),
                Map.of("result", "duyệt", "idMask", NotificationFormats.maskedId(identity.getIdNumberLast4()),
                        "reviewedAt", NotificationFormats.dateTime(now), "reasonLine", "",
                        "nextStep", nextStep),
                Map.of(), Map.of("passengerIdentityId", identity.getPassengerIdentityId())));
        systemLogService.log("PassengerIdentityApplicationService", "approveByEkyc", "INFO",
                "passenger=" + passenger.getPassengerId() + " identity=" + identity.getPassengerIdentityId());
        return toStatus(passenger, identity);
    }

    private PassengerIdentityStatusResponse toStatus(Passenger passenger, PassengerIdentity identity) {
        boolean enough = isVerifiedEnough(passenger.getVerificationLevel());
        if (identity == null) {
            return PassengerIdentityStatusResponse.builder()
                    .verificationLevel(passenger.getVerificationLevel())
                    .verifiedEnoughForEntitlement(enough)
                    .build();
        }
        return passengerIdentityMapper.toStatusResponse(identity, passenger.getVerificationLevel(), enough);
    }

    private static boolean isVerifiedEnough(PassengerVerificationLevel level) {
        return level == PassengerVerificationLevel.EKYC_ID || level == PassengerVerificationLevel.COUNTER_VERIFIED;
    }

    private Passenger requirePassenger(UUID userAccountId) {
        return passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
    }

    private static String normalizeIdNumber(String idNumber) {
        if (idNumber == null || idNumber.isBlank()) {
            throw new AppException(ErrorCode.IDENTITY_ID_NUMBER_REQUIRED);
        }
        String digits = idNumber.strip().replaceAll("\\s+", "");
        if (!digits.matches("\\d{9}|\\d{12}")) {
            throw new AppException(ErrorCode.IDENTITY_ID_NUMBER_INVALID);
        }
        return digits;
    }

    private static String last4(String idNumber) {
        return idNumber.substring(idNumber.length() - 4);
    }

    private void validatePhoto(MultipartFile photo) {
        if (photo == null || photo.isEmpty()) {
            throw new AppException(ErrorCode.IDENTITY_PHOTO_INVALID);
        }
        if (photo.getSize() > MAX_BYTES) {
            throw new AppException(ErrorCode.IDENTITY_PHOTO_INVALID);
        }
        String contentType = photo.getContentType() == null ? "" : photo.getContentType().toLowerCase(Locale.ROOT);
        if (!IMAGE_TYPES.contains(contentType)) {
            throw new AppException(ErrorCode.IDENTITY_PHOTO_INVALID);
        }
    }

    private static String sha256Of(MultipartFile file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(file.getBytes()));
        } catch (NoSuchAlgorithmException | java.io.IOException e) {
            throw new IllegalStateException("Could not hash identity photo", e);
        }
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

    private static String extensionOf(String storageKey) {
        int dot = storageKey.lastIndexOf('.');
        if (dot < 0 || dot == storageKey.length() - 1) {
            return ".bin";
        }
        return storageKey.substring(dot);
    }

    private static String contentTypeOf(String storageKey) {
        String lower = storageKey.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        return "application/octet-stream";
    }
}
