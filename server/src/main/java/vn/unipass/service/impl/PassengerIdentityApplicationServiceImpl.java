package vn.unipass.service.impl;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.IdentityType;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.PassengerIdentityMapper;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.security.IdNumberEncryptor;
import vn.unipass.security.IdNumberHasher;
import vn.unipass.service.PassengerIdentityApplicationService;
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
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");

    PassengerRepository passengerRepository;
    PassengerIdentityRepository passengerIdentityRepository;
    PhotoStorageService photoStorageService;
    IdNumberHasher idNumberHasher;
    IdNumberEncryptor idNumberEncryptor;
    PassengerIdentityMapper passengerIdentityMapper;
    SystemLogService systemLogService;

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
    @Transactional
    public PassengerIdentityStatusResponse submit(
            UUID userAccountId, String idNumber, MultipartFile photoFront, MultipartFile photoBack) {
        log.info("[PassengerIdentityApplicationService.submit] user={}", userAccountId);
        Passenger passenger = requirePassenger(userAccountId);
        if (isVerifiedEnough(passenger.getVerificationLevel())) {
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

        String frontKey = photoStorageService.store(photoFront);
        String frontSha = sha256Of(photoFront);
        String backKey = photoStorageService.store(photoBack);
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
        }
        identity = passengerIdentityRepository.saveAndFlush(identity);

        systemLogService.log("PassengerIdentityApplicationService", "submit", "INFO",
                "passenger=" + passenger.getPassengerId() + " identity=" + identity.getPassengerIdentityId());
        log.info("[PassengerIdentityApplicationService.submit] created {}", identity.getPassengerIdentityId());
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
}
