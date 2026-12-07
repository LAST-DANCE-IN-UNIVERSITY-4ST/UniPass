package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.PassengerEntitlement;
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
 * UNI-90 TEST.md TR-11 (REVIEW-2 M2): a refund that keeps failing never undoes the approval, is tried three times and is logged as an ERROR.
 * Source: .vibe/UNI-90/SPECS.md 4b R5 ("lỗi hoàn không chặn việc duyệt, ghi log").
 */
class EntitlementReviewRefundFailureTest {

    private static final UUID ENTITLEMENT = UUID.randomUUID();
    private static final UUID REVIEWER = UUID.randomUUID();

    @Test
    @DisplayName("TR-11 a refund that fails every time leaves the entitlement APPROVED, is tried 3 times and writes one ERROR row to the system log")
    void failingRefundNeverUndoesTheApproval() {
        PassengerEntitlementRepository entitlements = mock(PassengerEntitlementRepository.class);
        EntitlementTypeRepository types = mock(EntitlementTypeRepository.class);
        StaffRepository staff = mock(StaffRepository.class);
        SystemLogService systemLog = mock(SystemLogService.class);
        ConcessionRefundService refunds = mock(ConcessionRefundService.class);
        PassengerEntitlementMapper mapper = mock(PassengerEntitlementMapper.class);
        PassengerEntitlement entitlement = PassengerEntitlement.builder().passengerEntitlementId(ENTITLEMENT).passengerId(UUID.randomUUID())
                .entitlementTypeId((short) 4).approvalStatus("PENDING").sourceChannel("COUNTER").build();
        EntitlementType type = EntitlementType.builder().entitlementTypeId((short) 4).entitlementCode("PRIORITY_STUDENT")
                .entitlementName("Học sinh, sinh viên").entitlementClass("PRIORITY").build();
        when(staff.existsById(REVIEWER)).thenReturn(true);
        when(entitlements.findById(ENTITLEMENT)).thenReturn(Optional.of(entitlement));
        when(types.findById((short) 4)).thenReturn(Optional.of(type));
        when(refunds.refundOnApproval(any(), any(), any())).thenThrow(new IllegalStateException("ledger down"));
        when(mapper.toApplicationResponse(any(), any(), any(), any(), any())).thenReturn(mock(EntitlementApplicationResponse.class));
        Clock clock = Clock.fixed(Instant.parse("2026-11-10T03:00:00Z"), ZoneOffset.UTC);
        EntitlementReviewServiceImpl service = new EntitlementReviewServiceImpl(entitlements, mock(EntitlementEvidenceRepository.class), types,
                mock(PassengerRepository.class), mock(PassengerIdentityRepository.class), mock(IdentityReviewService.class), staff,
                mock(EvidenceStorage.class), mapper, systemLog, clock, mock(NotificationPublisher.class),
                refunds, mock(EntitlementFacePhotoReuse.class));

        EntitlementApplicationResponse response = service.approve(ENTITLEMENT, REVIEWER);

        assertThat(response).isNotNull();
        assertThat(entitlement.getApprovalStatus()).isEqualTo("APPROVED");
        verify(refunds, times(3)).refundOnApproval(eq(entitlement), eq(type), eq(REVIEWER));
        verify(systemLog).log(eq("EntitlementReviewService"), eq("refundAfterCommit"), eq("ERROR"), any(String.class));
    }
}
