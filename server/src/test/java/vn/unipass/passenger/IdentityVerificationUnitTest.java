package vn.unipass.passenger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import vn.unipass.config.PassengerPiiProperties;
import vn.unipass.config.PhysicalCardProperties;
import vn.unipass.dto.response.identity.IdentityReviewResponse;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.IdentityType;
import vn.unipass.enums.IdentityVerifiedMethod;
import vn.unipass.enums.PassengerStatus;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.PassengerIdentityMapper;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.security.IdNumberEncryptor;
import vn.unipass.security.IdNumberHasher;
import vn.unipass.service.PhotoStorageService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.impl.IdentityReviewServiceImpl;
import vn.unipass.service.impl.PassengerIdentityApplicationServiceImpl;

/**
 * UNI-103 unit behaviors U1–U8. Source: .vibe/UNI-103/TEST.md.
 */
@ExtendWith(MockitoExtension.class)
class IdentityVerificationUnitTest {

    private static final Instant FIXED = Instant.parse("2026-11-06T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(FIXED, ZoneOffset.UTC);
    private static final String CCCD = "012345678901";

    @Mock
    PassengerRepository passengerRepository;
    @Mock
    PassengerIdentityRepository passengerIdentityRepository;
    @Mock
    PhotoStorageService photoStorageService;
    @Mock
    PassengerIdentityMapper passengerIdentityMapper;
    @Mock
    SystemLogService systemLogService;
    @Mock
    StaffRepository staffRepository;
    @Mock
    vn.unipass.service.CccdOcrService cccdOcrService;
    @Mock
    vn.unipass.service.impl.EntitlementDerivationServiceImpl entitlementDerivationService;

    IdNumberHasher idNumberHasher;
    IdNumberEncryptor idNumberEncryptor;
    PassengerIdentityApplicationServiceImpl applicationService;
    IdentityReviewServiceImpl reviewService;

    @BeforeEach
    void setUp() {
        // The reader returns a card whose number is the one the tests type, in date (UNI-90 Q27 reads the card at submit).
        org.mockito.Mockito.lenient().when(cccdOcrService.extract(any(), any())).thenReturn(
                vn.unipass.dto.response.identity.CccdOcrResponse.builder().idNumber(CCCD).fullName("Nguyen Van A")
                        .dateOfBirth("01/01/1990").expiryDate("01/01/2040").build());
        PassengerPiiProperties pii = new PassengerPiiProperties(
                "test-passenger-phone-pepper-32chars!!",
                Base64.getEncoder().encodeToString(new byte[32]));
        PhysicalCardProperties card = new PhysicalCardProperties(
                "/tmp/unipass-identity-unit", "test-physical-card-id-pepper-32chars!!!!");
        idNumberHasher = new IdNumberHasher(card);
        idNumberEncryptor = new IdNumberEncryptor(pii);
        applicationService = new PassengerIdentityApplicationServiceImpl(
                passengerRepository,
                passengerIdentityRepository,
                photoStorageService,
                idNumberHasher,
                idNumberEncryptor,
                passengerIdentityMapper,
                systemLogService,
                org.mockito.Mockito.mock(vn.unipass.service.NotificationPublisher.class),
                cccdOcrService,
                entitlementDerivationService,
                CLOCK);
        reviewService = new IdentityReviewServiceImpl(
                passengerIdentityRepository,
                passengerRepository,
                staffRepository,
                photoStorageService,
                passengerIdentityMapper,
                systemLogService,
                CLOCK,
                org.mockito.Mockito.mock(vn.unipass.service.NotificationPublisher.class),
                entitlementDerivationService,
                org.mockito.Mockito.mock(vn.unipass.repository.PassengerEntitlementRepository.class),
                org.mockito.Mockito.mock(vn.unipass.repository.EntitlementTypeRepository.class));
    }

    @Test
    @DisplayName("U1 Q27: a matching card is approved at once as EKYC_OCR and the passenger becomes EKYC_ID")
    void u1_submitApprovesByEkyc() {
        UUID userId = UUID.randomUUID();
        Passenger pax = passenger(userId, PassengerVerificationLevel.EMAIL_OTP);
        when(passengerRepository.findByUserAccountId(userId)).thenReturn(Optional.of(pax));
        when(passengerIdentityRepository.existsByPassengerIdAndReviewStatus(pax.getPassengerId(), IdentityReviewStatus.PENDING))
                .thenReturn(false);
        when(passengerIdentityRepository.findByIdentityTypeAndIdNumberHash(eq(IdentityType.CCCD), any()))
                .thenReturn(Optional.empty());
        when(photoStorageService.storeAll(any())).thenReturn(java.util.List.of("photo.png", "photo.png"));
        ArgumentCaptor<PassengerIdentity> saved = ArgumentCaptor.forClass(PassengerIdentity.class);
        when(passengerIdentityRepository.saveAndFlush(saved.capture())).thenAnswer(inv -> {
            PassengerIdentity row = inv.getArgument(0);
            row.setPassengerIdentityId(9L);
            return row;
        });
        when(passengerIdentityMapper.toStatusResponse(any(), eq(PassengerVerificationLevel.EKYC_ID), eq(true)))
                .thenReturn(PassengerIdentityStatusResponse.builder().reviewStatus(IdentityReviewStatus.APPROVED).build());

        PassengerIdentityStatusResponse status = applicationService.submit(userId, CCCD, png(), png());

        assertThat(status.getReviewStatus()).isEqualTo(IdentityReviewStatus.APPROVED);
        assertThat(pax.getVerificationLevel()).isEqualTo(PassengerVerificationLevel.EKYC_ID);
        assertThat(saved.getValue().getReviewStatus()).isEqualTo(IdentityReviewStatus.APPROVED);
        assertThat(saved.getValue().getVerifiedMethod()).isEqualTo(vn.unipass.enums.IdentityVerifiedMethod.EKYC_OCR);
    }

    @Test
    @DisplayName("U2 approve PENDING → COUNTER_VERIFIED + COUNTER_MANUAL")
    void u2_approveSetsCounterVerified() {
        UUID staffId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        PassengerIdentity pending = pendingIdentity(passengerId);
        Passenger pax = passenger(UUID.randomUUID(), PassengerVerificationLevel.EMAIL_OTP);
        pax.setPassengerId(passengerId);
        when(staffRepository.existsById(staffId)).thenReturn(true);
        when(passengerIdentityRepository.findById(1L)).thenReturn(Optional.of(pending));
        when(passengerRepository.findById(passengerId)).thenReturn(Optional.of(pax));
        when(passengerIdentityMapper.toReviewResponse(any(), any(), any()))
                .thenAnswer(inv -> IdentityReviewResponse.builder()
                        .reviewStatus(IdentityReviewStatus.APPROVED)
                        .verifiedMethod(IdentityVerifiedMethod.COUNTER_MANUAL)
                        .verifiedAt(OffsetDateTime.now(CLOCK))
                        .verificationLevel(PassengerVerificationLevel.COUNTER_VERIFIED)
                        .build());

        IdentityReviewResponse out = reviewService.approve(1L, staffId);
        assertThat(out.getReviewStatus()).isEqualTo(IdentityReviewStatus.APPROVED);
        assertThat(out.getVerifiedMethod()).isEqualTo(IdentityVerifiedMethod.COUNTER_MANUAL);
        assertThat(pending.getVerifiedMethod()).isEqualTo(IdentityVerifiedMethod.COUNTER_MANUAL);
        assertThat(pax.getVerificationLevel()).isEqualTo(PassengerVerificationLevel.COUNTER_VERIFIED);
        verify(passengerRepository).saveAndFlush(pax);
    }

    @Test
    @DisplayName("U3 approve when already EKYC_ID → level stays EKYC_ID")
    void u3_approveDoesNotDowngradeEkyc() {
        UUID staffId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        PassengerIdentity pending = pendingIdentity(passengerId);
        Passenger pax = passenger(UUID.randomUUID(), PassengerVerificationLevel.EKYC_ID);
        pax.setPassengerId(passengerId);
        when(staffRepository.existsById(staffId)).thenReturn(true);
        when(passengerIdentityRepository.findById(1L)).thenReturn(Optional.of(pending));
        when(passengerRepository.findById(passengerId)).thenReturn(Optional.of(pax));
        when(passengerIdentityMapper.toReviewResponse(any(), any(), any()))
                .thenAnswer(inv -> IdentityReviewResponse.builder()
                        .reviewStatus(IdentityReviewStatus.APPROVED)
                        .verificationLevel(PassengerVerificationLevel.EKYC_ID)
                        .build());

        reviewService.approve(1L, staffId);
        assertThat(pax.getVerificationLevel()).isEqualTo(PassengerVerificationLevel.EKYC_ID);
        verify(passengerRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("U4 reject PENDING → REJECTED; level unchanged")
    void u4_rejectKeepsLevel() {
        UUID staffId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        PassengerIdentity pending = pendingIdentity(passengerId);
        Passenger pax = passenger(UUID.randomUUID(), PassengerVerificationLevel.EMAIL_OTP);
        pax.setPassengerId(passengerId);
        when(staffRepository.existsById(staffId)).thenReturn(true);
        when(passengerIdentityRepository.findById(1L)).thenReturn(Optional.of(pending));
        when(passengerRepository.findById(passengerId)).thenReturn(Optional.of(pax));
        when(passengerIdentityMapper.toReviewResponse(any(), any(), any()))
                .thenAnswer(inv -> IdentityReviewResponse.builder()
                        .reviewStatus(IdentityReviewStatus.REJECTED)
                        .rejectReason("Ảnh mờ")
                        .verificationLevel(PassengerVerificationLevel.EMAIL_OTP)
                        .build());

        IdentityReviewResponse out = reviewService.reject(1L, staffId, "Ảnh mờ");
        assertThat(out.getReviewStatus()).isEqualTo(IdentityReviewStatus.REJECTED);
        assertThat(pending.getReviewStatus()).isEqualTo(IdentityReviewStatus.REJECTED);
        assertThat(pax.getVerificationLevel()).isEqualTo(PassengerVerificationLevel.EMAIL_OTP);
    }

    @Test
    @DisplayName("U5 second PENDING submit → IDENTITY_PENDING_EXISTS")
    void u5_pendingExists() {
        UUID userId = UUID.randomUUID();
        Passenger pax = passenger(userId, PassengerVerificationLevel.EMAIL_OTP);
        when(passengerRepository.findByUserAccountId(userId)).thenReturn(Optional.of(pax));
        when(passengerIdentityRepository.existsByPassengerIdAndReviewStatus(pax.getPassengerId(), IdentityReviewStatus.PENDING))
                .thenReturn(true);
        assertThatThrownBy(() -> applicationService.submit(userId, CCCD, png(), png()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.IDENTITY_PENDING_EXISTS);
    }

    @Test
    @DisplayName("U6 PDF → IDENTITY_PHOTO_INVALID")
    void u6_pdfRejected() {
        UUID userId = UUID.randomUUID();
        Passenger pax = passenger(userId, PassengerVerificationLevel.EMAIL_OTP);
        when(passengerRepository.findByUserAccountId(userId)).thenReturn(Optional.of(pax));
        when(passengerIdentityRepository.existsByPassengerIdAndReviewStatus(
                        any(UUID.class), eq(IdentityReviewStatus.PENDING)))
                .thenReturn(false);
        MockMultipartFile pdf = new MockMultipartFile("photo", "x.pdf", "application/pdf", new byte[] {1});
        assertThatThrownBy(() -> applicationService.submit(userId, CCCD, pdf, png()))
                .isInstanceOf(AppException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.IDENTITY_PHOTO_INVALID);
    }

    @Test
    @DisplayName("U7 demo submit always persists IdentityType CCCD (Q12 b)")
    void u7_demoOnlyCccd() {
        // Oracle: Q12 b — API cố định CCCD; không cho PASSPORT trong demo
        UUID userId = UUID.randomUUID();
        Passenger pax = passenger(userId, PassengerVerificationLevel.EMAIL_OTP);
        when(passengerRepository.findByUserAccountId(userId)).thenReturn(Optional.of(pax));
        when(passengerIdentityRepository.existsByPassengerIdAndReviewStatus(
                        any(UUID.class), eq(IdentityReviewStatus.PENDING)))
                .thenReturn(false);
        when(passengerIdentityRepository.findByIdentityTypeAndIdNumberHash(eq(IdentityType.CCCD), any()))
                .thenReturn(Optional.empty());
        when(photoStorageService.storeAll(any())).thenReturn(java.util.List.of("p.png", "p.png"));
        ArgumentCaptor<PassengerIdentity> captor = ArgumentCaptor.forClass(PassengerIdentity.class);
        when(passengerIdentityRepository.saveAndFlush(captor.capture())).thenAnswer(inv -> {
            PassengerIdentity row = inv.getArgument(0);
            row.setPassengerIdentityId(3L);
            return row;
        });
        when(passengerIdentityMapper.toStatusResponse(
                        any(PassengerIdentity.class),
                        eq(PassengerVerificationLevel.EKYC_ID),
                        eq(true)))
                .thenReturn(PassengerIdentityStatusResponse.builder().build());

        applicationService.submit(userId, CCCD, png(), png());
        assertThat(captor.getValue().getIdentityType()).isEqualTo(IdentityType.CCCD);
        assertThat(ErrorCode.IDENTITY_TYPE_NOT_ALLOWED).isNotNull();
    }

    @Test
    @DisplayName("U8 mapper toStatusResponse maps last4 + reviewStatus + level")
    void u8_mapperStatus() {
        PassengerIdentity identity = pendingIdentity(UUID.randomUUID());
        identity.setIdNumberLast4("8901");
        identity.setPassengerIdentityId(5L);
        PassengerIdentityMapper real = org.mapstruct.factory.Mappers.getMapper(PassengerIdentityMapper.class);
        PassengerIdentityStatusResponse dto =
                real.toStatusResponse(identity, PassengerVerificationLevel.EMAIL_OTP, false);
        assertThat(dto.getIdNumberLast4()).isEqualTo("8901");
        assertThat(dto.getReviewStatus()).isEqualTo(IdentityReviewStatus.PENDING);
        assertThat(dto.getVerificationLevel()).isEqualTo(PassengerVerificationLevel.EMAIL_OTP);
        assertThat(dto.getPassengerIdentityId()).isEqualTo(5L);
        assertThat(dto.isVerifiedEnoughForEntitlement()).isFalse();
    }

    private static Passenger passenger(UUID userId, PassengerVerificationLevel level) {
        return Passenger.builder()
                .passengerId(UUID.randomUUID())
                .userAccountId(userId)
                .fullName("Pax")
                .verificationLevel(level)
                .status(PassengerStatus.ACTIVE)
                .preferredLanguage("vi")
                .createdBy(userId)
                .updatedBy(userId)
                .build();
    }

    private static PassengerIdentity pendingIdentity(UUID passengerId) {
        return PassengerIdentity.builder()
                .passengerIdentityId(1L)
                .passengerId(passengerId)
                .identityType(IdentityType.CCCD)
                .idNumberHash(new byte[] {1})
                .idNumberEnc(new byte[] {2})
                .idNumberLast4("8901")
                .isPrimary(false)
                .photoStorageKey("p.png")
                .photoSha256("a".repeat(64))
                .reviewStatus(IdentityReviewStatus.PENDING)
                .createdBy(UUID.randomUUID())
                .updatedBy(UUID.randomUUID())
                .build();
    }

    private static MockMultipartFile png() {
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");
        return new MockMultipartFile("photo", "cccd.png", "image/png", png);
    }
}
