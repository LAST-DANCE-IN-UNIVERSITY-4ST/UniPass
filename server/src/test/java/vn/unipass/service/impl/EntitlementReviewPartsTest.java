package vn.unipass.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
import vn.unipass.dto.request.entitlement.EntitlementRejectPart;
import vn.unipass.dto.request.entitlement.RejectPart;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.entity.EntitlementEvidence;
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
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.IdentityReviewService;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.SystemLogService;

/**
 * UNI-97 TEST.md T-PR1..T-PR5: staff judge a concession application part by part (citizen ID, proof paper, face photo), each failed
 * part with its own note; the parts that passed are kept. Source: .vibe/UNI-97/SPECS.md §4.18 Q125 to Q130.
 */
class EntitlementReviewPartsTest {

    private static final UUID ENTITLEMENT = UUID.randomUUID();
    private static final UUID PASSENGER = UUID.randomUUID();
    private static final UUID REVIEWER = UUID.randomUUID();
    private static final Long IDENTITY_ID = 88L;
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T03:00:00Z"), ZoneOffset.UTC);

    private PassengerEntitlementRepository entitlements;
    private EntitlementEvidenceRepository evidences;
    private IdentityReviewService identityReview;
    private EntitlementReviewServiceImpl service;
    private PassengerEntitlement entitlement;
    private PassengerIdentity identity;
    private EntitlementEvidence proof;
    private EntitlementEvidence face;

    @BeforeEach
    void setUp() {
        entitlements = mock(PassengerEntitlementRepository.class);
        evidences = mock(EntitlementEvidenceRepository.class);
        identityReview = mock(IdentityReviewService.class);
        PassengerIdentityRepository identities = mock(PassengerIdentityRepository.class);
        PassengerRepository passengers = mock(PassengerRepository.class);
        EntitlementTypeRepository types = mock(EntitlementTypeRepository.class);
        StaffRepository staff = mock(StaffRepository.class);
        PassengerEntitlementMapper mapper = mock(PassengerEntitlementMapper.class);
        entitlement = PassengerEntitlement.builder().passengerEntitlementId(ENTITLEMENT).passengerId(PASSENGER)
                .entitlementTypeId((short) 2).approvalStatus("PENDING").sourceChannel("APP").build();
        EntitlementType type = EntitlementType.builder().entitlementTypeId((short) 2).entitlementCode("PRIORITY_STUDENT")
                .entitlementName("Học sinh, sinh viên").entitlementClass("PRIORITY").build();
        identity = PassengerIdentity.builder().passengerIdentityId(IDENTITY_ID).passengerId(PASSENGER)
                .reviewStatus(IdentityReviewStatus.PENDING).build();
        proof = EntitlementEvidence.builder().evidenceId(1L).passengerEntitlementId(ENTITLEMENT).documentType("STUDENT_CARD").build();
        face = EntitlementEvidence.builder().evidenceId(2L).passengerEntitlementId(ENTITLEMENT).documentType("FACE_PHOTO").build();
        when(staff.existsById(REVIEWER)).thenReturn(true);
        when(entitlements.findById(ENTITLEMENT)).thenReturn(Optional.of(entitlement));
        when(types.findById((short) 2)).thenReturn(Optional.of(type));
        when(passengers.findById(PASSENGER)).thenReturn(Optional.of(Passenger.builder().passengerId(PASSENGER).fullName("Tran Van Minh").build()));
        when(identities.findFirstByPassengerIdOrderByCreatedAtDesc(PASSENGER)).thenReturn(Optional.of(identity));
        when(evidences.findByPassengerEntitlementIdOrderByEvidenceIdAsc(ENTITLEMENT)).thenReturn(List.of(proof, face));
        when(mapper.toApplicationResponse(any(), any(), any(), any(), any())).thenReturn(new EntitlementApplicationResponse());
        service = new EntitlementReviewServiceImpl(entitlements, evidences, types, passengers, identities, identityReview, staff,
                mock(EvidenceStorage.class), mapper, mock(SystemLogService.class), CLOCK, mock(NotificationPublisher.class),
                mock(EntitlementFacePhotoReuse.class));
    }

    private static RejectPart part(EntitlementRejectPart which, String reason) {
        return new RejectPart(which, reason);
    }

    @Test
    @DisplayName("T-PR1 rejecting only the proof paper marks that file REJECTED with its note, the face photo ACCEPTED, the citizen ID untouched")
    void rejectProofKeepsFaceAndIdentity() {
        service.reject(ENTITLEMENT, REVIEWER, List.of(part(EntitlementRejectPart.PROOF, "Thẻ sinh viên đã hết hạn")));

        assertThat(entitlement.getApprovalStatus()).isEqualTo("REJECTED");
        assertThat(entitlement.getRejectReason()).contains("giấy tờ minh chứng").contains("Thẻ sinh viên đã hết hạn");
        assertThat(proof.getReviewStatus()).isEqualTo("REJECTED");
        assertThat(proof.getRejectReason()).isEqualTo("Thẻ sinh viên đã hết hạn");
        assertThat(face.getReviewStatus()).isEqualTo("ACCEPTED");
        assertThat(face.getRejectReason()).isNull();
        verify(identityReview, never()).reject(any(), any(), anyString());
    }

    @Test
    @DisplayName("T-PR2 rejecting the citizen ID that waits for staff rejects it with the note of its own frame, and the files that passed stay ACCEPTED")
    void rejectIdentityRejectsThePendingCard() {
        service.reject(ENTITLEMENT, REVIEWER, List.of(part(EntitlementRejectPart.IDENTITY, "Ảnh căn cước bị mờ")));

        assertThat(entitlement.getApprovalStatus()).isEqualTo("REJECTED");
        verify(identityReview).reject(IDENTITY_ID, REVIEWER, "Ảnh căn cước bị mờ");
        assertThat(proof.getReviewStatus()).isEqualTo("ACCEPTED");
        assertThat(face.getReviewStatus()).isEqualTo("ACCEPTED");
    }

    @Test
    @DisplayName("T-PR3 rejecting the citizen ID after it was approved is refused with ENTITLEMENT_REJECT_IDENTITY_NOT_PENDING and nothing changes")
    void rejectIdentityAfterApprovalIsRefused() {
        identity.setReviewStatus(IdentityReviewStatus.APPROVED);

        assertThatThrownBy(() -> service.reject(ENTITLEMENT, REVIEWER, List.of(part(EntitlementRejectPart.IDENTITY, "Ảnh căn cước bị mờ"))))
                .isInstanceOfSatisfying(AppException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_REJECT_IDENTITY_NOT_PENDING));

        assertThat(entitlement.getApprovalStatus()).isEqualTo("PENDING");
        assertThat(proof.getReviewStatus()).isNull();
        verify(identityReview, never()).reject(any(), any(), anyString());
    }

    @Test
    @DisplayName("T-PR4 a part with no file, a part listed twice, a blank note and an empty list are refused")
    void invalidPartsAreRefused() {
        when(evidences.findByPassengerEntitlementIdOrderByEvidenceIdAsc(ENTITLEMENT)).thenReturn(List.of(face));

        assertThatThrownBy(() -> service.reject(ENTITLEMENT, REVIEWER, List.of(part(EntitlementRejectPart.PROOF, "Thiếu giấy"))))
                .isInstanceOfSatisfying(AppException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_REJECT_PART_INVALID));
        assertThatThrownBy(() -> service.reject(ENTITLEMENT, REVIEWER, List.of(part(EntitlementRejectPart.FACE, "  "))))
                .isInstanceOfSatisfying(AppException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_REJECT_PART_INVALID));
        assertThatThrownBy(() -> service.reject(ENTITLEMENT, REVIEWER,
                List.of(part(EntitlementRejectPart.FACE, "Mờ"), part(EntitlementRejectPart.FACE, "Tối"))))
                .isInstanceOfSatisfying(AppException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_REJECT_PART_INVALID));
        assertThatThrownBy(() -> service.reject(ENTITLEMENT, REVIEWER, List.<RejectPart>of()))
                .isInstanceOfSatisfying(AppException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_REJECT_REASON_REQUIRED));

        assertThat(entitlement.getApprovalStatus()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("T-PR4 a note longer than 300 characters is refused with ENTITLEMENT_REJECT_PART_INVALID")
    void aTooLongNoteIsRefused() {
        String tooLong = "x".repeat(301);

        assertThatThrownBy(() -> service.reject(ENTITLEMENT, REVIEWER, List.of(part(EntitlementRejectPart.PROOF, tooLong))))
                .isInstanceOfSatisfying(AppException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_REJECT_PART_INVALID));
        assertThat(entitlement.getApprovalStatus()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("T-PR5 approving a non-elderly application approves the pending citizen ID with it and marks every file ACCEPTED")
    void approveApprovesThePendingCardAndAcceptsTheFiles() {
        service.approve(ENTITLEMENT, REVIEWER);

        assertThat(entitlement.getApprovalStatus()).isEqualTo("APPROVED");
        verify(identityReview).approve(IDENTITY_ID, REVIEWER);
        assertThat(proof.getReviewStatus()).isEqualTo("ACCEPTED");
        assertThat(face.getReviewStatus()).isEqualTo("ACCEPTED");
    }
}
