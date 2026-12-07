package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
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
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.IdentityReviewService;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.SystemLogService;

/**
 * UNI-97 TEST.md §4.15 T-EL1..T-EL5: approving or rejecting a FREE_ELDERLY application together with the pending citizen ID.
 * Source: .vibe/UNI-97/SPECS.md §4.15 Q102, Q104; PLAN §15.8 D34, D35. Age rule: 60 and above (CLAUDE.md, "from 60 not above").
 */
class EntitlementReviewSeniorTest {

    private static final UUID ENTITLEMENT = UUID.randomUUID();
    private static final UUID PASSENGER = UUID.randomUUID();
    private static final UUID REVIEWER = UUID.randomUUID();
    private static final Long IDENTITY_ID = 77L;
    // 07/12/2026 in Vietnam (UTC+7): the review day used by every case below.
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-07T03:00:00Z"), ZoneOffset.UTC);

    private PassengerEntitlementRepository entitlements;
    private PassengerIdentityRepository identities;
    private PassengerRepository passengers;
    private IdentityReviewService identityReview;
    private SystemLogService systemLog;
    private EntitlementReviewServiceImpl service;
    private PassengerEntitlement entitlement;
    private PassengerIdentity identity;
    private Passenger passenger;

    @BeforeEach
    void setUp() {
        entitlements = mock(PassengerEntitlementRepository.class);
        identities = mock(PassengerIdentityRepository.class);
        passengers = mock(PassengerRepository.class);
        identityReview = mock(IdentityReviewService.class);
        systemLog = mock(SystemLogService.class);
        EntitlementTypeRepository types = mock(EntitlementTypeRepository.class);
        StaffRepository staff = mock(StaffRepository.class);
        PassengerEntitlementMapper mapper = mock(PassengerEntitlementMapper.class);
        entitlement = PassengerEntitlement.builder().passengerEntitlementId(ENTITLEMENT).passengerId(PASSENGER)
                .entitlementTypeId((short) 1).approvalStatus("PENDING").sourceChannel("COUNTER").build();
        EntitlementType type = EntitlementType.builder().entitlementTypeId((short) 1).entitlementCode("FREE_ELDERLY")
                .entitlementName("Miễn phí người cao tuổi").entitlementClass("FREE").build();
        identity = PassengerIdentity.builder().passengerIdentityId(IDENTITY_ID).passengerId(PASSENGER)
                .idDateOfBirth(LocalDate.of(1960, 1, 1)).reviewStatus(IdentityReviewStatus.PENDING).build();
        passenger = Passenger.builder().passengerId(PASSENGER).fullName("Nguyen Van A").dateOfBirth(LocalDate.of(1960, 1, 1)).build();
        when(staff.existsById(REVIEWER)).thenReturn(true);
        when(entitlements.findById(ENTITLEMENT)).thenReturn(Optional.of(entitlement));
        when(types.findById((short) 1)).thenReturn(Optional.of(type));
        when(passengers.findById(PASSENGER)).thenReturn(Optional.of(passenger));
        when(identities.findFirstByPassengerIdOrderByCreatedAtDesc(PASSENGER)).thenReturn(Optional.of(identity));
        when(mapper.toApplicationResponse(any(), any(), any(), any(), any())).thenReturn(new EntitlementApplicationResponse());
        service = new EntitlementReviewServiceImpl(entitlements, mock(EntitlementEvidenceRepository.class), types, passengers, identities,
                identityReview, staff, mock(EvidenceStorage.class), mapper, systemLog, CLOCK, mock(NotificationPublisher.class),
                mock(ConcessionRefundService.class), mock(EntitlementFacePhotoReuse.class));
    }

    @Test
    @DisplayName("T-EL1 approving FREE_ELDERLY for a rider aged 66 approves the pending citizen ID in the same action")
    void approveAlsoApprovesPendingIdentity() {
        service.approve(ENTITLEMENT, REVIEWER);

        assertThat(entitlement.getApprovalStatus()).isEqualTo("APPROVED");
        verify(identityReview).approve(IDENTITY_ID, REVIEWER);
    }

    @Test
    @DisplayName("T-EL2 rejecting FREE_ELDERLY also rejects the pending citizen ID with the same reason, so the rider can send it again")
    void rejectAlsoRejectsPendingIdentity() {
        service.reject(ENTITLEMENT, REVIEWER, "Ảnh mặt không khớp");

        assertThat(entitlement.getApprovalStatus()).isEqualTo("REJECTED");
        verify(identityReview).reject(IDENTITY_ID, REVIEWER, "Ảnh mặt không khớp");
    }

    @Test
    @DisplayName("T-EL2b rejecting leaves a citizen ID that is not PENDING alone")
    void rejectKeepsAnApprovedIdentity() {
        identity.setReviewStatus(IdentityReviewStatus.APPROVED);

        service.reject(ENTITLEMENT, REVIEWER, "Ảnh mặt không khớp");

        verify(identityReview, never()).reject(any(), any(), anyString());
    }

    @Test
    @DisplayName("T-EL3 a corrected date of birth that makes the rider under 60 is refused with ENTITLEMENT_SENIOR_UNDER_AGE and nothing changes")
    void correctedDateOfBirthUnder60IsRefused() {
        LocalDate under60 = LocalDate.of(1970, 1, 1);

        assertThatThrownBy(() -> service.approve(ENTITLEMENT, REVIEWER, under60))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_SENIOR_UNDER_AGE));

        assertThat(entitlement.getApprovalStatus()).isEqualTo("PENDING");
        assertThat(identity.getIdDateOfBirth()).isEqualTo(LocalDate.of(1960, 1, 1));
        verify(identityReview, never()).approve(any(), any());
    }

    @Test
    @DisplayName("T-EL4 a rider whose 60th birthday is today is eligible (60 and above, not above 60)")
    void sixtiethBirthdayTodayIsEligible() {
        LocalDate sixtyToday = LocalDate.of(1966, 12, 7);

        service.approve(ENTITLEMENT, REVIEWER, sixtyToday);

        assertThat(entitlement.getApprovalStatus()).isEqualTo("APPROVED");
    }

    @Test
    @DisplayName("T-EL4b a rider whose 60th birthday is tomorrow is not eligible yet")
    void sixtiethBirthdayTomorrowIsRefused() {
        LocalDate sixtyTomorrow = LocalDate.of(1966, 12, 8);

        assertThatThrownBy(() -> service.approve(ENTITLEMENT, REVIEWER, sixtyTomorrow))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_SENIOR_UNDER_AGE));
    }

    @Test
    @DisplayName("T-EL5 a corrected date of birth is written to the citizen ID and the profile, and one log row names the old and new dates")
    void correctedDateOfBirthIsSavedAndLogged() {
        LocalDate corrected = LocalDate.of(1959, 5, 20);

        service.approve(ENTITLEMENT, REVIEWER, corrected);

        assertThat(identity.getIdDateOfBirth()).isEqualTo(corrected);
        assertThat(passenger.getDateOfBirth()).isEqualTo(corrected);
        verify(systemLog).log(eq("EntitlementReviewService"), eq("approve"), eq("INFO"), contains("old=1960-01-01 new=1959-05-20"));
    }

    @Test
    @DisplayName("T-EL5b the same date as the stored one writes nothing to the log")
    void sameDateOfBirthIsNotLogged() {
        service.approve(ENTITLEMENT, REVIEWER, LocalDate.of(1960, 1, 1));

        verify(systemLog, never()).log(anyString(), anyString(), anyString(), contains("date of birth corrected"));
    }

    @Test
    @DisplayName("T-EL6 no stored date of birth and none sent: refused with ENTITLEMENT_SENIOR_UNDER_AGE")
    void missingDateOfBirthIsRefused() {
        identity.setIdDateOfBirth(null);
        passenger.setDateOfBirth(null);

        assertThatThrownBy(() -> service.approve(ENTITLEMENT, REVIEWER))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_SENIOR_UNDER_AGE));
    }
}
