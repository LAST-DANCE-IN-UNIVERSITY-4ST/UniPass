package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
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
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementEvidenceResponse;
import vn.unipass.dto.response.entitlement.EntitlementTypeResponse;
import vn.unipass.entity.EntitlementEvidence;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.PassengerEntitlementMapper;
import vn.unipass.repository.EntitlementEvidenceRepository;
import vn.unipass.repository.EntitlementTypeRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.security.PhoneEncryptor;
import vn.unipass.security.PhoneHasher;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.PassengerEntitlementApplicationService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.EvidenceValidator;

/**
 * Submits app entitlement applications with type-specific proof images.
 * Source: docs/database/03 §4.1, §4.5, §4.6; LOCAL-ENT-01.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerEntitlementApplicationServiceImpl implements PassengerEntitlementApplicationService {

    private static final int MAX_AGE_YEARS = 120;
    private static final int MAX_PHOTOS_PER_FIELD = 5;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/jpg", "image/png");


    EntitlementTypeRepository entitlementTypeRepository;
    PassengerRepository passengerRepository;
    PassengerEntitlementRepository passengerEntitlementRepository;
    EntitlementEvidenceRepository entitlementEvidenceRepository;
    EvidenceFileStore evidenceFileStore;
    EvidenceStorage evidenceStorage;
    PassengerEntitlementMapper passengerEntitlementMapper;
    PhoneHasher phoneHasher;
    PhoneEncryptor phoneEncryptor;
    SystemLogService systemLogService;
    Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<EntitlementTypeResponse> listEvidenceRequiredTypes() {
        log.info("[PassengerEntitlementApplicationService.listEvidenceRequiredTypes]");
        return entitlementTypeRepository.findAll().stream()
                .filter(t -> Boolean.TRUE.equals(t.getRequiresEvidence()))
                .filter(t -> !Boolean.TRUE.equals(t.getAutoDerivedFromDob()))
                .map(passengerEntitlementMapper::toTypeResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EntitlementApplicationResponse> listMyApplications(UUID userAccountId) {
        log.info("[PassengerEntitlementApplicationService.listMyApplications] user {}", userAccountId);
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        return passengerEntitlementRepository.findByPassengerIdOrderByCreatedAtDesc(passenger.getPassengerId()).stream()
                .map(row -> toResponse(row, passenger.getFullName()))
                .toList();
    }

    @Override
    @Transactional
    public EntitlementApplicationResponse submitApplication(
            UUID userAccountId,
            String entitlementCode,
            String fullName,
            LocalDate dateOfBirth,
            String phoneNumber,
            String issuerName,
            String issuerReference,
            String documentExpiry,
            MultipartFile[] photoEvidence,
            MultipartFile[] photoExtras) {
        log.info("[PassengerEntitlementApplicationService.submitApplication] user {} code {}", userAccountId, entitlementCode);
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        assertVerifiedEnough(passenger);
        EntitlementType type = entitlementTypeRepository.findByEntitlementCode(entitlementCode)
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_TYPE_NOT_FOUND));
        if (!Boolean.TRUE.equals(type.getRequiresEvidence()) || Boolean.TRUE.equals(type.getAutoDerivedFromDob())) {
            throw new AppException(ErrorCode.ENTITLEMENT_TYPE_NOT_APPLYABLE);
        }
        String documentType = GeminiEntitlementOcrServiceImpl.DOCUMENT_TYPES.get(type.getEntitlementCode());
        if (documentType == null) {
            throw new AppException(ErrorCode.ENTITLEMENT_TYPE_NOT_APPLYABLE);
        }
        // One PENDING locks further submits (any entitlement type) until staff decides.
        if (passengerEntitlementRepository.existsByPassengerIdAndApprovalStatus(
                passenger.getPassengerId(), "PENDING")) {
            throw new AppException(ErrorCode.ENTITLEMENT_PENDING_EXISTS);
        }
        LocalDate today = LocalDate.now(clock);
        // R1 a: block submit while an APPROVED row of this type is still in force (03 §4.5 EXCLUDE).
        if (passengerEntitlementRepository.existsActiveApproved(
                passenger.getPassengerId(), type.getEntitlementTypeId(), today)) {
            throw new AppException(ErrorCode.ENTITLEMENT_ACTIVE_EXISTS);
        }
        validateContact(fullName, dateOfBirth, phoneNumber, type.getEntitlementCode(), issuerName);
        MultipartFile[] primaries = nonEmptyFiles(photoEvidence);
        if (primaries.length == 0) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_EMPTY);
        }
        if (primaries.length > MAX_PHOTOS_PER_FIELD) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_COUNT_EXCEEDED);
        }
        for (MultipartFile file : primaries) {
            validateImage(file);
        }
        boolean allowExtra = "FREE_POOR".equals(type.getEntitlementCode());
        MultipartFile[] extras = nonEmptyFiles(photoExtras);
        if (extras.length > 0) {
            if (!allowExtra) {
                throw new AppException(ErrorCode.ENTITLEMENT_EVIDENCE_IMAGE_ONLY);
            }
            if (extras.length > MAX_PHOTOS_PER_FIELD) {
                throw new AppException(ErrorCode.EVIDENCE_FILE_COUNT_EXCEEDED);
            }
            for (MultipartFile file : extras) {
                validateImage(file);
            }
        }

        applyPassengerContact(passenger, fullName, dateOfBirth, phoneNumber, userAccountId);
        passengerRepository.save(passenger);
        PassengerEntitlement entitlement = PassengerEntitlement.builder()
                .passengerId(passenger.getPassengerId())
                .entitlementTypeId(type.getEntitlementTypeId())
                .approvalStatus("PENDING")
                .validFrom(today)
                .validTo(null)
                .sourceChannel("APP")
                .issuerName(blankToNull(issuerName))
                .issuerReference(blankToNull(issuerReference))
                .documentExpiry(clip(blankToNull(documentExpiry), 80))
                .createdBy(userAccountId)
                .updatedBy(userAccountId)
                .build();
        entitlement = passengerEntitlementRepository.saveAndFlush(entitlement);

        String prefix = "entitlements/" + entitlement.getPassengerEntitlementId() + "/";
        OffsetDateTime uploadedAt = OffsetDateTime.now(clock);
        for (int i = 0; i < primaries.length; i++) {
            EvidenceFileStore.StoredFile stored =
                    evidenceFileStore.validateAndStore(primaries[i], i, MAX_PHOTOS_PER_FIELD, prefix);
            entitlementEvidenceRepository.saveAndFlush(EntitlementEvidence.builder()
                    .passengerEntitlementId(entitlement.getPassengerEntitlementId())
                    .documentType(documentType)
                    .storageKey(stored.storageKey())
                    .sha256(stored.sha256())
                    .uploadedAt(uploadedAt)
                    .build());
        }
        for (int i = 0; i < extras.length; i++) {
            EvidenceFileStore.StoredFile stored =
                    evidenceFileStore.validateAndStore(extras[i], i, MAX_PHOTOS_PER_FIELD, prefix + "extra/");
            entitlementEvidenceRepository.saveAndFlush(EntitlementEvidence.builder()
                    .passengerEntitlementId(entitlement.getPassengerEntitlementId())
                    .documentType(documentType + "_EXTRA")
                    .storageKey(stored.storageKey())
                    .sha256(stored.sha256())
                    .uploadedAt(uploadedAt)
                    .build());
        }

        systemLogService.log("PassengerEntitlementApplicationService", "submitApplication", "INFO",
                "passenger=" + passenger.getPassengerId() + " type=" + entitlementCode
                        + " photos=" + primaries.length + " extras=" + extras.length);
        log.info("[PassengerEntitlementApplicationService.submitApplication] created {}", entitlement.getPassengerEntitlementId());
        return toResponse(entitlement, passenger.getFullName());
    }

    private static MultipartFile[] nonEmptyFiles(MultipartFile[] files) {
        if (files == null || files.length == 0) {
            return new MultipartFile[0];
        }
        return java.util.Arrays.stream(files)
                .filter(f -> f != null && !f.isEmpty())
                .toArray(MultipartFile[]::new);
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadMyEvidence(UUID userAccountId, UUID passengerEntitlementId, Long evidenceId) {
        log.info("[PassengerEntitlementApplicationService.downloadMyEvidence] user={} entitlement={} evidence={}",
                userAccountId, passengerEntitlementId, evidenceId);
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        PassengerEntitlement entitlement = passengerEntitlementRepository.findById(passengerEntitlementId)
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_APPLICATION_NOT_FOUND));
        if (!passenger.getPassengerId().equals(entitlement.getPassengerId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        EntitlementEvidence evidence = entitlementEvidenceRepository
                .findByPassengerEntitlementIdAndEvidenceId(passengerEntitlementId, evidenceId)
                .orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));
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

    private void assertVerifiedEnough(Passenger passenger) {
        PassengerVerificationLevel level = passenger.getVerificationLevel();
        if (level != PassengerVerificationLevel.EKYC_ID && level != PassengerVerificationLevel.COUNTER_VERIFIED) {
            throw new AppException(ErrorCode.ENTITLEMENT_VERIFICATION_REQUIRED);
        }
    }

    private void validateContact(
            String fullName, LocalDate dateOfBirth, String phoneNumber, String entitlementCode, String issuerName) {
        if (fullName == null || fullName.isBlank() || fullName.length() > 150) {
            throw new AppException(ErrorCode.FULL_NAME_REQUIRED);
        }
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new AppException(ErrorCode.PHONE_NUMBER_REQUIRED);
        }
        if (dateOfBirth == null) {
            throw new AppException(ErrorCode.DATE_OF_BIRTH_INVALID);
        }
        LocalDate today = LocalDate.now(clock);
        if (!dateOfBirth.isBefore(today) || dateOfBirth.isBefore(today.minusYears(MAX_AGE_YEARS))) {
            throw new AppException(ErrorCode.DATE_OF_BIRTH_INVALID);
        }
        if (requiresIssuerName(entitlementCode) && (issuerName == null || issuerName.isBlank())) {
            throw new AppException(ErrorCode.ENTITLEMENT_ISSUER_REQUIRED);
        }
    }

    private static boolean requiresIssuerName(String entitlementCode) {
        return "PRIORITY_STUDENT".equals(entitlementCode)
                || "FREE_POOR".equals(entitlementCode)
                || "FREE_DISABLED".equals(entitlementCode)
                || "FREE_MERIT".equals(entitlementCode)
                || "PRIORITY_IZ_WORKER".equals(entitlementCode);
    }

    private void validateImage(MultipartFile evidenceFile) {
        if (evidenceFile == null || evidenceFile.isEmpty()) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_EMPTY);
        }
        String contentType = evidenceFile.getContentType() == null ? "" : evidenceFile.getContentType().toLowerCase(Locale.ROOT);
        if (!IMAGE_TYPES.contains(contentType)) {
            throw new AppException(ErrorCode.ENTITLEMENT_EVIDENCE_IMAGE_ONLY);
        }
        EvidenceValidator.validateContentType(evidenceFile.getContentType(), evidenceFile.getOriginalFilename());
    }

    private void applyPassengerContact(
            Passenger passenger, String fullName, LocalDate dateOfBirth, String phoneNumber, UUID userAccountId) {
        passenger.setFullName(fullName.strip());
        if (passenger.getDateOfBirth() == null) {
            passenger.setDateOfBirth(dateOfBirth);
        }
        if (passenger.getPhoneHash() == null) {
            String normalized = phoneNumber.strip();
            passenger.setPhoneHash(phoneHasher.hash(normalized));
            passenger.setPhoneNumberEnc(phoneEncryptor.encrypt(normalized));
        }
        passenger.setUpdatedBy(userAccountId);
    }

    private EntitlementApplicationResponse toResponse(PassengerEntitlement entitlement, String passengerFullName) {
        EntitlementType type = entitlementTypeRepository.findById(entitlement.getEntitlementTypeId())
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_TYPE_NOT_FOUND));
        List<EntitlementEvidenceResponse> evidence = entitlementEvidenceRepository
                .findByPassengerEntitlementIdOrderByEvidenceIdAsc(entitlement.getPassengerEntitlementId())
                .stream()
                .map(passengerEntitlementMapper::toEvidenceResponse)
                .toList();
        return passengerEntitlementMapper.toApplicationResponse(
                entitlement, type.getEntitlementCode(), type.getEntitlementClass(), passengerFullName, evidence);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String clip(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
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
        return "image/jpeg";
    }
}
