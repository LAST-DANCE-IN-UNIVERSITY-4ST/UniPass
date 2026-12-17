package vn.unipass.passenger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.response.identity.IdentityReviewResponse;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.entity.PassengerIdentity;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.mapper.PassengerIdentityMapper;
import vn.unipass.repository.EntitlementTypeRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerIdentityRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.PhotoStorageService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.impl.EntitlementDerivationServiceImpl;
import vn.unipass.service.impl.IdentityReviewServiceImpl;

/**
 * UNI-97 TEST.md T-RJ7: staff reject a citizen ID on the identity review screen while a concession application of the same rider
 * waits; the application is rejected with it, so the rider is never left on the waiting screen. Source: .vibe/UNI-97/SPECS.md §4.18 Q123.
 */
class IdentityRejectCascadeTest {

    private static final UUID STAFF = UUID.randomUUID();
    private static final UUID PASSENGER = UUID.randomUUID();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T03:00:00Z"), ZoneOffset.UTC);

    private PassengerEntitlementRepository entitlements;
    private NotificationPublisher publisher;
    private IdentityReviewServiceImpl service;
    private PassengerIdentity identity;

    @BeforeEach
    void setUp() {
        PassengerIdentityRepository identities = mock(PassengerIdentityRepository.class);
        PassengerRepository passengers = mock(PassengerRepository.class);
        StaffRepository staff = mock(StaffRepository.class);
        PassengerIdentityMapper mapper = mock(PassengerIdentityMapper.class);
        EntitlementTypeRepository types = mock(EntitlementTypeRepository.class);
        entitlements = mock(PassengerEntitlementRepository.class);
        publisher = mock(NotificationPublisher.class);
        identity = PassengerIdentity.builder().passengerIdentityId(5L).passengerId(PASSENGER)
                .reviewStatus(IdentityReviewStatus.PENDING).build();
        when(staff.existsById(STAFF)).thenReturn(true);
        when(identities.findById(5L)).thenReturn(Optional.of(identity));
        when(passengers.findById(PASSENGER)).thenReturn(Optional.of(Passenger.builder().passengerId(PASSENGER).build()));
        when(mapper.toReviewResponse(any(), any(), any())).thenReturn(IdentityReviewResponse.builder().build());
        when(types.findAllById(any())).thenReturn(List.of(
                EntitlementType.builder().entitlementTypeId((short) 2).entitlementName("Học sinh, sinh viên").build()));
        service = new IdentityReviewServiceImpl(identities, passengers, staff, mock(PhotoStorageService.class), mapper,
                mock(SystemLogService.class), CLOCK, publisher, mock(EntitlementDerivationServiceImpl.class), entitlements, types);
    }

    private PassengerEntitlement application() {
        return PassengerEntitlement.builder().passengerEntitlementId(UUID.randomUUID()).passengerId(PASSENGER)
                .entitlementTypeId((short) 2).approvalStatus("PENDING").build();
    }

    @Test
    @DisplayName("T-RJ7 rejecting the citizen ID rejects the pending concession application with the same reason and tells the rider")
    void rejectingTheCardRejectsThePendingApplication() {
        PassengerEntitlement waiting = application();
        when(entitlements.findByPassengerIdAndApprovalStatus(PASSENGER, "PENDING")).thenReturn(List.of(waiting));

        service.reject(5L, STAFF, "Ảnh mờ");

        assertThat(identity.getReviewStatus()).isEqualTo(IdentityReviewStatus.REJECTED);
        assertThat(waiting.getApprovalStatus()).isEqualTo("REJECTED");
        assertThat(waiting.getRejectReason()).isEqualTo("Ảnh mờ");
        assertThat(waiting.getReviewedBy()).isEqualTo(STAFF);
        verify(entitlements).saveAllAndFlush(List.of(waiting));
        // One notice for the citizen ID and one for the application.
        verify(publisher, org.mockito.Mockito.times(2)).publish(any());
    }

    @Test
    @DisplayName("T-RJ7 with no pending application rejecting the citizen ID touches no application")
    void rejectingTheCardWithoutApplicationChangesNothingElse() {
        when(entitlements.findByPassengerIdAndApprovalStatus(PASSENGER, "PENDING")).thenReturn(List.of());

        service.reject(5L, STAFF, "Ảnh mờ");

        assertThat(identity.getReviewStatus()).isEqualTo(IdentityReviewStatus.REJECTED);
        verify(entitlements, never()).saveAllAndFlush(any());
    }
}
