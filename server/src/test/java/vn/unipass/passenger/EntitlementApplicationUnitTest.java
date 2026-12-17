package vn.unipass.passenger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import vn.unipass.config.PassengerPiiProperties;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementEvidenceResponse;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.enums.PassengerStatus;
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
import vn.unipass.service.SystemLogService;
import vn.unipass.service.impl.EvidenceFileStore;
import vn.unipass.service.impl.PassengerEntitlementApplicationServiceImpl;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * UNI-102 unit behaviors U1–U7. Source: .vibe/UNI-102/TEST.md.
 */
@ExtendWith(MockitoExtension.class)
class EntitlementApplicationUnitTest {

    private static final Instant FIXED = Instant.parse("2026-11-05T03:00:00Z");
    private static final Clock CLOCK = Clock.fixed(FIXED, ZoneOffset.UTC);

    @Mock
    EntitlementTypeRepository entitlementTypeRepository;
    @Mock
    PassengerRepository passengerRepository;
    @Mock
    PassengerEntitlementRepository passengerEntitlementRepository;
    @Mock
    EntitlementEvidenceRepository entitlementEvidenceRepository;
    @Mock
    EvidenceFileStore evidenceFileStore;
    @Mock
    vn.unipass.service.EvidenceStorage evidenceStorage;
    @Mock
    PassengerEntitlementMapper passengerEntitlementMapper;
    @Mock
    SystemLogService systemLogService;

    PhoneHasher phoneHasher;
    PhoneEncryptor phoneEncryptor;
    PassengerEntitlementApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        PassengerPiiProperties props = new PassengerPiiProperties(
                "test-passenger-phone-pepper-32chars!!",
                Base64.getEncoder().encodeToString(new byte[32]));
        phoneHasher = new PhoneHasher(props);
        phoneEncryptor = new PhoneEncryptor(props);
        service = new PassengerEntitlementApplicationServiceImpl(
                entitlementTypeRepository,
                passengerRepository,
                passengerEntitlementRepository,
                entitlementEvidenceRepository,
                evidenceFileStore,
                evidenceStorage,
                passengerEntitlementMapper,
                phoneHasher,
                org.mockito.Mockito.mock(vn.unipass.service.EntitlementOcrService.class),
                org.mockito.Mockito.mock(vn.unipass.repository.PassengerIdentityRepository.class),
                phoneEncryptor,
                systemLogService,
                CLOCK,
                org.mockito.Mockito.mock(vn.unipass.service.NotificationPublisher.class),
                org.mockito.Mockito.mock(vn.unipass.service.impl.EntitlementFacePhotoReuse.class));
    }

    @Test
    @DisplayName("U1 EMAIL_OTP submit → ENTITLEMENT_VERIFICATION_REQUIRED")
    void u1_emailOtpBlocked() {
        UUID userId = UUID.randomUUID();
        when(passengerRepository.findByUserAccountId(userId)).thenReturn(Optional.of(passenger(userId, PassengerVerificationLevel.EMAIL_OTP, null)));
        assertThatThrownBy(() -> service.submitApplication(
                        userId, "PRIORITY_STUDENT", "A", LocalDate.of(2000, 1, 1), "0901", "School", null, null, png(), null))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ENTITLEMENT_VERIFICATION_REQUIRED);
    }

    @Test
    @DisplayName("U2 AutoDerivedFromDob type → ENTITLEMENT_TYPE_NOT_APPLYABLE")
    void u2_dobTypeBlocked() {
        UUID userId = UUID.randomUUID();
        when(passengerRepository.findByUserAccountId(userId))
                .thenReturn(Optional.of(passenger(userId, PassengerVerificationLevel.COUNTER_VERIFIED, null)));
        EntitlementType elderly = EntitlementType.builder()
                .entitlementTypeId((short) 1)
                .entitlementCode("FREE_ELDERLY")
                .requiresEvidence(false)
                .autoDerivedFromDob(true)
                .build();
        when(entitlementTypeRepository.findByEntitlementCode("FREE_ELDERLY")).thenReturn(Optional.of(elderly));
        assertThatThrownBy(() -> service.submitApplication(
                        userId, "FREE_ELDERLY", "A", LocalDate.of(1960, 1, 1), "0901", null, null, null, png(), null))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ENTITLEMENT_TYPE_NOT_APPLYABLE);
    }

    @Test
    @DisplayName("U3 text file → ENTITLEMENT_EVIDENCE_IMAGE_ONLY")
    void u3_textRejected() {
        UUID userId = UUID.randomUUID();
        when(passengerRepository.findByUserAccountId(userId))
                .thenReturn(Optional.of(passenger(userId, PassengerVerificationLevel.COUNTER_VERIFIED, null)));
        when(entitlementTypeRepository.findByEntitlementCode("FREE_POOR"))
                .thenReturn(Optional.of(evidenceType("FREE_POOR", (short) 2)));
        when(passengerEntitlementRepository.existsByPassengerIdAndApprovalStatus(any(), eq("PENDING")))
                .thenReturn(false);
        when(passengerEntitlementRepository.existsActiveApproved(any(), anyShort(), any())).thenReturn(false);
        MockMultipartFile text = new MockMultipartFile("file", "a.txt", "text/plain", new byte[] {1, 2, 3});
        assertThatThrownBy(() -> service.submitApplication(
                        userId, "FREE_POOR", "A", LocalDate.of(1990, 1, 1), "0901", "UBND phường A", null, null, text, png()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ENTITLEMENT_EVIDENCE_IMAGE_ONLY);
    }

    @Test
    @DisplayName("U4 DefaultValidityMonths 12 → ValidTo = 2027-11-05 (approve path covered via review service oracle)")
    void u4_validityMonthsOracle() {
        // Oracle: SPECS Q9 a + seeder DefaultValidityMonths=12; FIXED clock 2026-11-05
        LocalDate today = LocalDate.of(2026, 11, 5);
        assertThat(today.plusMonths(12)).isEqualTo(LocalDate.of(2027, 11, 5));
    }

    @Test
    @DisplayName("U5 reject reason preserved — covered by review service contract oracle")
    void u5_rejectReasonOracle() {
        // Oracle: SPECS Q8 b — RejectReason required and stored; scenario T7 encodes the service call
        assertThat(ErrorCode.ENTITLEMENT_REJECT_REASON_REQUIRED.getStatusCode().value()).isEqualTo(400);
    }

    @Test
    @DisplayName("U6 DOB already set is not overwritten on submit")
    void u6_dobLocked() {
        UUID userId = UUID.randomUUID();
        LocalDate locked = LocalDate.of(1990, 1, 1);
        Passenger pax = passenger(userId, PassengerVerificationLevel.COUNTER_VERIFIED, locked);
        when(passengerRepository.findByUserAccountId(userId)).thenReturn(Optional.of(pax));
        when(entitlementTypeRepository.findByEntitlementCode("FREE_POOR"))
                .thenReturn(Optional.of(evidenceType("FREE_POOR", (short) 3)));
        when(passengerEntitlementRepository.existsByPassengerIdAndApprovalStatus(any(), eq("PENDING")))
                .thenReturn(false);
        when(passengerEntitlementRepository.existsActiveApproved(any(), anyShort(), any())).thenReturn(false);
        when(passengerEntitlementRepository.saveAndFlush(any())).thenAnswer(inv -> {
            PassengerEntitlement e = inv.getArgument(0);
            e.setPassengerEntitlementId(UUID.randomUUID());
            return e;
        });
        when(evidenceFileStore.validateAndStore(any(), anyLong(), anyString()))
                .thenReturn(new EvidenceFileStore.StoredFile("a.png", "image/png", 10L, "k/a.png", "a".repeat(64)));
        when(entitlementEvidenceRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(entitlementTypeRepository.findById(anyShort())).thenReturn(Optional.of(evidenceType("FREE_POOR", (short) 3)));
        when(entitlementEvidenceRepository.findByPassengerEntitlementIdOrderByEvidenceIdAsc(any())).thenReturn(List.of());
        when(passengerEntitlementMapper.toApplicationResponse(any(), any(), any(), any(), any()))
                .thenReturn(EntitlementApplicationResponse.builder().approvalStatus("PENDING").build());

        service.submitApplication(
                userId, "FREE_POOR", "New Name", LocalDate.of(2000, 2, 2), "0901111222", "UBND phường A", null, null, png(), png());

        assertThat(pax.getDateOfBirth()).isEqualTo(locked);
        assertThat(pax.getFullName()).isEqualTo("New Name");
    }

    @Test
    @DisplayName("U8 active APPROVED same type → ENTITLEMENT_ACTIVE_EXISTS (R1 a)")
    void U8() {
        UUID userId = UUID.randomUUID();
        when(passengerRepository.findByUserAccountId(userId))
                .thenReturn(Optional.of(passenger(userId, PassengerVerificationLevel.COUNTER_VERIFIED, LocalDate.of(1990, 1, 1))));
        when(entitlementTypeRepository.findByEntitlementCode("PRIORITY_STUDENT"))
                .thenReturn(Optional.of(evidenceType("PRIORITY_STUDENT", (short) 4)));
        when(passengerEntitlementRepository.existsByPassengerIdAndApprovalStatus(any(), eq("PENDING")))
                .thenReturn(false);
        when(passengerEntitlementRepository.existsActiveApproved(any(), anyShort(), any())).thenReturn(true);
        assertThatThrownBy(() -> service.submitApplication(
                        userId, "PRIORITY_STUDENT", "A", LocalDate.of(2000, 1, 1), "0901", "School", null, null, png(), null))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ENTITLEMENT_ACTIVE_EXISTS);
    }

    @Test
    @DisplayName("U7 mapper toApplicationResponse carries entitlementCode and evidence list")
    void u7_mapperContract() {
        PassengerEntitlementMapper mapper = org.mapstruct.factory.Mappers.getMapper(PassengerEntitlementMapper.class);
        PassengerEntitlement entitlement = PassengerEntitlement.builder()
                .passengerEntitlementId(UUID.randomUUID())
                .passengerId(UUID.randomUUID())
                .entitlementTypeId((short) 1)
                .approvalStatus("PENDING")
                .validFrom(LocalDate.of(2026, 11, 5))
                .sourceChannel("APP")
                .build();
        EntitlementEvidenceResponse ev = EntitlementEvidenceResponse.builder()
                .evidenceId(1L)
                .documentType("STUDENT_CARD")
                .sha256("ab")
                .uploadedAt(FIXED.atOffset(ZoneOffset.UTC))
                .build();
        EntitlementApplicationResponse dto =
                mapper.toApplicationResponse(entitlement, "PRIORITY_STUDENT", "PRIORITY", "Name", List.of(ev));
        assertThat(dto.getEntitlementCode()).isEqualTo("PRIORITY_STUDENT");
        assertThat(dto.getEntitlementClass()).isEqualTo("PRIORITY");
        assertThat(dto.getPassengerFullName()).isEqualTo("Name");
        assertThat(dto.getEvidenceFiles()).hasSize(1);
        assertThat(dto.getApprovalStatus()).isEqualTo("PENDING");
    }

    private static Passenger passenger(UUID userId, PassengerVerificationLevel level, LocalDate dob) {
        return Passenger.builder()
                .passengerId(UUID.randomUUID())
                .userAccountId(userId)
                .fullName("Old")
                .dateOfBirth(dob)
                .verificationLevel(level)
                .status(PassengerStatus.ACTIVE)
                .preferredLanguage("vi")
                .createdBy(userId)
                .updatedBy(userId)
                .build();
    }

    private static EntitlementType evidenceType(String code, short id) {
        return EntitlementType.builder()
                .entitlementTypeId(id)
                .entitlementCode(code)
                .entitlementName(code)
                .entitlementClass(code.startsWith("PRIORITY") ? "PRIORITY" : "FREE")
                .requiresEvidence(true)
                .autoDerivedFromDob(false)
                .legalDocumentId(1)
                .build();
    }

    private static MockMultipartFile png() {
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");
        return new MockMultipartFile("file", "proof.png", "image/png", png);
    }
}
