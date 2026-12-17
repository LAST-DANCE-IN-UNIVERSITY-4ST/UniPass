package vn.unipass.service.impl;

import vn.unipass.service.calculator.IdentityMatchCalculator;
import vn.unipass.service.EntitlementOcrService;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.dto.response.entitlement.EntitlementOcrResponse;
import java.util.Optional;
import java.util.ArrayList;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Period;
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
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementEvidenceResponse;
import vn.unipass.dto.response.entitlement.EntitlementTypeResponse;
import vn.unipass.entity.EntitlementEvidence;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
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
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.calculator.NotificationFormats;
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
    private static final String FACE_PHOTO = "FACE_PHOTO";
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");


    EntitlementTypeRepository entitlementTypeRepository;
    PassengerRepository passengerRepository;
    PassengerEntitlementRepository passengerEntitlementRepository;
    EntitlementEvidenceRepository entitlementEvidenceRepository;
    EvidenceFileStore evidenceFileStore;
    EvidenceStorage evidenceStorage;
    PassengerEntitlementMapper passengerEntitlementMapper;
    PhoneHasher phoneHasher;
    EntitlementOcrService entitlementOcrService;
    PassengerIdentityRepository passengerIdentityRepository;
    PhoneEncryptor phoneEncryptor;
    SystemLogService systemLogService;
    Clock clock;
    NotificationPublisher notificationPublisher;
    EntitlementFacePhotoReuse entitlementFacePhotoReuse;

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
    @Transactional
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
    public EntitlementApplicationResponse openSeniorFaceReview(UUID userAccountId) {
        log.info("[PassengerEntitlementApplicationService.openSeniorFaceReview] user {}", userAccountId);
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        PassengerIdentity card = passengerIdentityRepository.findFirstByPassengerIdOrderByCreatedAtDesc(passenger.getPassengerId())
                .orElseThrow(() -> new AppException(ErrorCode.IDENTITY_NOT_FOUND));
        LocalDate dob = card.getIdDateOfBirth() != null ? card.getIdDateOfBirth() : passenger.getDateOfBirth();
        boolean senior = dob != null && Period.between(dob, LocalDate.now(clock)).getYears() >= 60;
        boolean cardFiled = card.getReviewStatus() == IdentityReviewStatus.PENDING
                || card.getReviewStatus() == IdentityReviewStatus.APPROVED;
        if (!senior || !cardFiled) {
            throw new AppException(ErrorCode.ENTITLEMENT_SENIOR_ONLY);
        }
        EntitlementType elderly = entitlementTypeRepository.findByEntitlementCode("FREE_ELDERLY")
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_TYPE_NOT_FOUND));
        LocalDate today = LocalDate.now(clock);
        List<PassengerEntitlement> pending = passengerEntitlementRepository
                .findByPassengerIdAndApprovalStatus(passenger.getPassengerId(), "PENDING");
        Optional<PassengerEntitlement> seniorPending = pending.stream()
                .filter(row -> elderly.getEntitlementTypeId().equals(row.getEntitlementTypeId()))
                .findFirst();
        if (seniorPending.isPresent()) {
            return toResponse(seniorPending.get(), passenger.getFullName());
        }
        if (!pending.isEmpty()) {
            throw new AppException(ErrorCode.ENTITLEMENT_PENDING_EXISTS);
        }
        if (passengerEntitlementRepository.existsActiveApproved(passenger.getPassengerId(), elderly.getEntitlementTypeId(), today)) {
            return passengerEntitlementRepository.findByPassengerIdAndApprovalStatus(passenger.getPassengerId(), "APPROVED").stream()
                    .filter(row -> elderly.getEntitlementTypeId().equals(row.getEntitlementTypeId()))
                    .findFirst()
                    .map(row -> toResponse(row, passenger.getFullName()))
                    .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_ACTIVE_EXISTS));
        }
        PassengerEntitlement created = passengerEntitlementRepository.saveAndFlush(PassengerEntitlement.builder()
                .passengerId(passenger.getPassengerId())
                .entitlementTypeId(elderly.getEntitlementTypeId())
                .approvalStatus("PENDING")
                .validFrom(today)
                .sourceChannel("APP")
                .matchNote("Người cao tuổi: căn cước và ảnh khuôn mặt. Không giấy tờ khác.")
                .createdBy(userAccountId)
                .updatedBy(userAccountId)
                .build());
        systemLogService.log("PassengerEntitlementApplicationService", "openSeniorFaceReview", "INFO",
                "passenger=" + passenger.getPassengerId() + " entitlement=" + created.getPassengerEntitlementId());
        return toResponse(created, passenger.getFullName());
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
            MultipartFile photoEvidence,
            MultipartFile photoExtra,
            UUID reuseFromEntitlementId) {
        log.info("[PassengerEntitlementApplicationService.submitApplication] user {} code {} reuse {}", userAccountId, entitlementCode,
                reuseFromEntitlementId);
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        assertIdentityOnFile(passenger);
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
        // The citizen ID is the root: its name and date of birth replace what the form carried (UNI-90 Q27).
        PassengerIdentity card = passengerIdentityRepository.findByPassengerIdOrderByCreatedAtDesc(passenger.getPassengerId()).stream()
                .filter(identity -> identity.getReviewStatus() != IdentityReviewStatus.REJECTED && identity.getIdFullName() != null)
                .findFirst().orElse(null);
        // Sending again after a part-by-part rejection: the parts that passed come from the rejected application (SPECS §4.18 Q129).
        PassengerEntitlement reused = reuseFromEntitlementId == null ? null : requireOwnRejected(reuseFromEntitlementId, passenger);
        boolean newProof = photoEvidence != null && !photoEvidence.isEmpty();
        if (!newProof && reused == null) {
            validateImage(photoEvidence);
        }
        List<EntitlementEvidence> keptProof = newProof ? List.of() : passedProofOf(reused, type);
        boolean contactSent = fullName != null && !fullName.isBlank();
        String contactName = card != null ? card.getIdFullName() : fullName;
        LocalDate contactBirth = card != null && card.getIdDateOfBirth() != null ? card.getIdDateOfBirth() : dateOfBirth;
        // A new proof always carries the contact fields; only a reused proof may leave them out (REVIEW R4).
        if (contactSent || reused == null || newProof) {
            validateContact(contactName, contactBirth, phoneNumber, type.getEntitlementCode(), newProof ? issuerName : reused.getIssuerName());
        }
        if (newProof) {
            validateImage(photoEvidence);
        }
        boolean allowExtra = allowsSecondPage(type.getEntitlementCode());
        if (photoExtra != null && !photoExtra.isEmpty()) {
            if (!allowExtra || !newProof) {
                throw new AppException(ErrorCode.ENTITLEMENT_EVIDENCE_IMAGE_ONLY);
            }
            validateImage(photoExtra);
        }
        if (!newProof) {
            issuerName = reused.getIssuerName();
            issuerReference = reused.getIssuerReference();
            documentExpiry = reused.getDocumentExpiry();
        }

        String matchNote = newProof
                ? compareProof(card, type.getEntitlementCode(), photoEvidence, photoExtra, documentExpiry)
                : reused.getMatchNote();
        if (contactSent || reused == null || newProof) {
            applyPassengerContact(passenger, contactName, contactBirth, phoneNumber, userAccountId);
            passengerRepository.save(passenger);
        }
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
                .matchNote(matchNote)
                .createdBy(userAccountId)
                .updatedBy(userAccountId)
                .build();
        entitlement = passengerEntitlementRepository.saveAndFlush(entitlement);

        String prefix = "entitlements/" + entitlement.getPassengerEntitlementId() + "/";
        OffsetDateTime uploadedAt = OffsetDateTime.now(clock);
        if (newProof) {
            EvidenceFileStore.StoredFile primaryStored = evidenceFileStore.validateAndStore(photoEvidence, 0, prefix);
            entitlementEvidenceRepository.saveAndFlush(EntitlementEvidence.builder()
                    .passengerEntitlementId(entitlement.getPassengerEntitlementId())
                    .documentType(documentType)
                    .storageKey(primaryStored.storageKey())
                    .sha256(primaryStored.sha256())
                    .uploadedAt(uploadedAt)
                    .build());
        } else {
            copyFiles(keptProof, entitlement.getPassengerEntitlementId());
        }
        if (reused != null) {
            copyFiles(passedFacesOf(reused), entitlement.getPassengerEntitlementId());
        }
        if (photoExtra != null && !photoExtra.isEmpty()) {
            EvidenceFileStore.StoredFile extraStored = evidenceFileStore.validateAndStore(photoExtra, 1, prefix);
            entitlementEvidenceRepository.saveAndFlush(EntitlementEvidence.builder()
                    .passengerEntitlementId(entitlement.getPassengerEntitlementId())
                    .documentType(documentType + "_EXTRA")
                    .storageKey(extraStored.storageKey())
                    .sha256(extraStored.sha256())
                    .uploadedAt(uploadedAt)
                    .build());
        }

        // Tells the staff who review entitlements that a new application waits (UNI-81 B15, Q7; permission ENTITLEMENT:REVIEW).
        notificationPublisher.publishToPermissionHolders("ENTITLEMENT:REVIEW", NotificationTemplateCode.ENTITLEMENT_SUBMITTED,
                Map.of("passengerName", passenger.getFullName() == null || passenger.getFullName().isBlank() ? "một hành khách" : passenger.getFullName().strip(),
                        "entitlementName", type.getEntitlementName(),
                        "submittedAt", NotificationFormats.dateTime(entitlement.getCreatedAt()),
                        "evidenceLine", evidenceLine(photoExtra)),
                Map.of("passengerEntitlementId", entitlement.getPassengerEntitlementId().toString()));
        // Confirms to the passenger that the application was received (UNI-81 B15; in the app only, like the top-up).
        notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.ENTITLEMENT_RECEIVED, passenger.getPassengerId(),
                Map.of("entitlementName", type.getEntitlementName(),
                        "submittedAt", NotificationFormats.dateTime(entitlement.getCreatedAt()),
                        "evidenceLine", evidenceLine(photoExtra)), Map.of(),
                Map.of("passengerEntitlementId", entitlement.getPassengerEntitlementId().toString())));
        systemLogService.log("PassengerEntitlementApplicationService", "submitApplication", "INFO",
                "passenger=" + passenger.getPassengerId() + " type=" + entitlementCode);
        log.info("[PassengerEntitlementApplicationService.submitApplication] created {}", entitlement.getPassengerEntitlementId());
        return toResponse(entitlement, passenger.getFullName());
    }

    // Reads the proof on the server and sorts it in three levels (UNI-90 Q28):
    //  1. name, date of birth and province all match: noted as matching, staff approve quickly;
    //  2. anything differs (abbreviated or reordered name, another date, another province): staff look closely, the lines say what differs;
    //  3. clear technical faults are refused at once: the proof is expired, the photo cannot be read or is the wrong document.
    // A reading service that is down is not the rider's fault: the application goes to staff with a note. Staff always decide.
    private String compareProof(PassengerIdentity card, String entitlementCode, MultipartFile primary, MultipartFile extra,
            String typedExpiry) {
        if (card == null) {
            return "Chưa có dữ liệu căn cước để đối chiếu.";
        }
        if (isPdf(primary) || isPdf(extra)) {
            return "Giấy tờ PDF, cần nhân viên đối chiếu.";
        }
        EntitlementOcrResponse document;
        try {
            document = entitlementOcrService.extract(entitlementCode, primary, extra);
        } catch (AppException ex) {
            ErrorCode code = ex.getErrorCode();
            if (code == ErrorCode.IDENTITY_OCR_UNAVAILABLE || code == ErrorCode.IDENTITY_OCR_NOT_CONFIGURED) {
                log.info("[PassengerEntitlementApplicationService.compareProof] reading service not available, staff compare by eye");
                return "Chưa đọc được giấy tờ tự động, cần nhân viên đối chiếu.";
            }
            if (code == ErrorCode.IDENTITY_OCR_FAILED) {
                throw new AppException(ErrorCode.ENTITLEMENT_DOC_UNREADABLE);
            }
            throw ex;
        }
        LocalDate today = LocalDate.now(clock);
        for (String printed : new String[] {document.getConfirmationValidTo(), document.getCourseOrExpiry(), typedExpiry}) {
            if (IdentityMatchCalculator.parseDate(printed).map(date -> date.isBefore(today)).orElse(false)) {
                throw new AppException(ErrorCode.ENTITLEMENT_DOC_EXPIRED);
            }
        }
        List<String> lines = new ArrayList<>();
        boolean allMatch = true;
        if (document.getFullName() == null || document.getFullName().isBlank()) {
            lines.add("! Họ tên: chưa đọc được trên giấy tờ");
            allMatch = false;
        } else if (IdentityMatchCalculator.sameName(card.getIdFullName(), document.getFullName())) {
            lines.add("✓ Họ tên: khớp với căn cước");
        } else {
            lines.add("! Họ tên: giấy tờ ghi “" + document.getFullName().strip() + "”, căn cước ghi “" + card.getIdFullName() + "”");
            allMatch = false;
        }
        Optional<LocalDate> documentBirth = IdentityMatchCalculator.parseDate(document.getDateOfBirth());
        if (documentBirth.isEmpty()) {
            lines.add("✓ Ngày sinh: giấy tờ không in hoặc chưa đọc được");
        } else if (card.getIdDateOfBirth() == null || documentBirth.get().equals(card.getIdDateOfBirth())) {
            lines.add("✓ Ngày sinh: khớp với căn cước");
        } else {
            lines.add("! Ngày sinh: giấy tờ ghi " + documentBirth.get() + ", căn cước ghi " + card.getIdDateOfBirth());
            allMatch = false;
        }
        String documentPlace = document.getHouseholdAddress();
        if (documentPlace == null || documentPlace.isBlank() || card.getIdPlaceOfOrigin() == null) {
            lines.add("✓ Quê quán, địa chỉ: không có đủ dữ liệu để so");
        } else if (IdentityMatchCalculator.samePlace(card.getIdPlaceOfOrigin(), documentPlace)) {
            lines.add("✓ Quê quán, địa chỉ: cùng tỉnh, thành với căn cước");
        } else {
            lines.add("! Quê quán, địa chỉ: khác tỉnh, thành với căn cước");
            allMatch = false;
        }
        lines.add(0, allMatch ? "KHỚP: có thể duyệt nhanh" : "CẦN KIỂM TRA KỸ: có điểm không khớp");
        return clip(String.join("\n", lines), 400);
    }

    // " kèm 2 tệp minh chứng": the primary photo plus the extra one when the passenger sent it.
    private static String evidenceLine(MultipartFile photoExtra) {
        int files = photoExtra != null && !photoExtra.isEmpty() ? 2 : 1;
        return " kèm " + files + " tệp minh chứng";
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadMyEvidence(UUID userAccountId, UUID passengerEntitlementId, Long evidenceId) {
        log.info("[PassengerEntitlementApplicationService.downloadMyEvidence] user={} entitlement={} evidence={}",
                userAccountId, passengerEntitlementId, evidenceId);
        EntitlementEvidence evidence = findOwnEvidence(userAccountId, passengerEntitlementId, evidenceId);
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

    // Gives a signed URL after the same ownership check as the download (UNI-86 Q12).
    @Override
    @Transactional(readOnly = true)
    public EvidenceUrlResponse myEvidenceUrl(UUID userAccountId, UUID passengerEntitlementId, Long evidenceId) {
        log.info("[PassengerEntitlementApplicationService.myEvidenceUrl] user={} entitlement={} evidence={}",
                userAccountId, passengerEntitlementId, evidenceId);
        return evidenceStorage.createSignedUrl(findOwnEvidence(userAccountId, passengerEntitlementId, evidenceId).getStorageKey());
    }

    // The evidence row of an application the caller owns (UNI-102 Q3 b).
    private EntitlementEvidence findOwnEvidence(UUID userAccountId, UUID passengerEntitlementId, Long evidenceId) {
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        PassengerEntitlement entitlement = passengerEntitlementRepository.findById(passengerEntitlementId)
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_APPLICATION_NOT_FOUND));
        if (!passenger.getPassengerId().equals(entitlement.getPassengerId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        return entitlementEvidenceRepository
                .findByPassengerEntitlementIdAndEvidenceId(passengerEntitlementId, evidenceId)
                .orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));
    }

    // A concession application needs a citizen ID on file: verified, or waiting for staff (a rider aged 60 or more), in which case
    // staff approve it with the application. Source: UNI-90; UNI-97 SPECS §4.18 Q130, Q134.
    private void assertIdentityOnFile(Passenger passenger) {
        PassengerVerificationLevel level = passenger.getVerificationLevel();
        if (level == PassengerVerificationLevel.EKYC_ID || level == PassengerVerificationLevel.COUNTER_VERIFIED) {
            return;
        }
        boolean waiting = passengerIdentityRepository.findFirstByPassengerIdOrderByCreatedAtDesc(passenger.getPassengerId())
                .map(identity -> identity.getReviewStatus() == IdentityReviewStatus.PENDING)
                .orElse(false);
        if (!waiting) {
            throw new AppException(ErrorCode.ENTITLEMENT_VERIFICATION_REQUIRED);
        }
    }

    // The passenger's own rejected application whose passed parts are carried over. Source: UNI-97 SPECS §4.18 Q129.
    private PassengerEntitlement requireOwnRejected(UUID passengerEntitlementId, Passenger passenger) {
        PassengerEntitlement reused = passengerEntitlementRepository.findById(passengerEntitlementId)
                .orElseThrow(() -> new AppException(ErrorCode.ENTITLEMENT_APPLICATION_NOT_FOUND));
        if (!passenger.getPassengerId().equals(reused.getPassengerId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        if (!"REJECTED".equals(reused.getApprovalStatus())) {
            throw new AppException(ErrorCode.ENTITLEMENT_REUSE_INVALID);
        }
        return reused;
    }

    // The proof files of the rejected application when none of them was rejected (passed, or never judged because only the citizen
    // ID was rejected) and it is the same type; otherwise the proof must be sent again. Source: UNI-97 SPECS §4.18 Q123, Q129.
    private List<EntitlementEvidence> passedProofOf(PassengerEntitlement reused, EntitlementType type) {
        if (reused == null || !type.getEntitlementTypeId().equals(reused.getEntitlementTypeId())) {
            throw new AppException(ErrorCode.ENTITLEMENT_REUSE_INVALID);
        }
        List<EntitlementEvidence> proof = liveFilesOf(reused).stream().filter(file -> !FACE_PHOTO.equals(file.getDocumentType())).toList();
        if (proof.isEmpty() || proof.stream().anyMatch(file -> "REJECTED".equals(file.getReviewStatus()))) {
            throw new AppException(ErrorCode.ENTITLEMENT_REUSE_INVALID);
        }
        return proof;
    }

    // The face photos of the rejected application that staff did not reject. Source: UNI-97 SPECS §4.18 Q129.
    private List<EntitlementEvidence> passedFacesOf(PassengerEntitlement reused) {
        return liveFilesOf(reused).stream()
                .filter(file -> FACE_PHOTO.equals(file.getDocumentType()) && !"REJECTED".equals(file.getReviewStatus()))
                .toList();
    }

    // The files of an application that are not deleted.
    private List<EntitlementEvidence> liveFilesOf(PassengerEntitlement application) {
        return entitlementEvidenceRepository.findByPassengerEntitlementIdOrderByEvidenceIdAsc(application.getPassengerEntitlementId()).stream()
                .filter(file -> file.getDeletedAt() == null)
                .toList();
    }

    // Copies files onto a new application; the stored object is shared, nothing is uploaded again (as EntitlementFacePhotoReuse does).
    private void copyFiles(List<EntitlementEvidence> files, UUID passengerEntitlementId) {
        if (files.isEmpty()) {
            return;
        }
        entitlementEvidenceRepository.saveAllAndFlush(files.stream().map(file -> EntitlementEvidence.builder()
                .passengerEntitlementId(passengerEntitlementId)
                .documentType(file.getDocumentType())
                .storageKey(file.getStorageKey())
                .sha256(file.getSha256())
                .uploadedAt(file.getUploadedAt())
                .retentionUntil(file.getRetentionUntil())
                .build()).toList());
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

    /** Second page is optional: a one-sided letter must not block submit. */
    private static boolean allowsSecondPage(String entitlementCode) {
        return "FREE_POOR".equals(entitlementCode)
                || "FREE_DISABLED".equals(entitlementCode)
                || "FREE_MERIT".equals(entitlementCode)
                || "PRIORITY_STUDENT".equals(entitlementCode)
                || "PRIORITY_IZ_WORKER".equals(entitlementCode);
    }

    private static boolean isPdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return false;
        }
        String type = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        return "application/pdf".equals(type) || name.endsWith(".pdf");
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
        if (isPdf(evidenceFile)) {
            EvidenceValidator.validateContentType(
                    contentType.isBlank() ? "application/pdf" : contentType,
                    evidenceFile.getOriginalFilename());
            EvidenceValidator.validateSize(evidenceFile.getSize(), 5L * 1024 * 1024);
            return;
        }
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
        entitlementFacePhotoReuse.copyOnto(entitlement.getPassengerId(), entitlement.getPassengerEntitlementId());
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
        if (".webp".equals(ext)) {
            return "image/webp";
        }
        if (".pdf".equals(ext)) {
            return "application/pdf";
        }
        return "image/jpeg";
    }
}
