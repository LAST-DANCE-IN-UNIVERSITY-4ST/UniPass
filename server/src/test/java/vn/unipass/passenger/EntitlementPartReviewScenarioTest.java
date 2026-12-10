package vn.unipass.passenger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.dto.request.entitlement.EntitlementRejectPart;
import vn.unipass.dto.request.entitlement.RejectPart;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EntitlementReviewService;
import vn.unipass.service.PassengerEntitlementApplicationService;

/**
 * UNI-97 TEST.md T-PR6, T-PR7: after a part-by-part rejection the rider sends again only the rejected part and the server copies
 * the parts that were not rejected; a concession application is accepted while the rider's citizen ID waits for staff.
 * Source: .vibe/UNI-97/SPECS.md §4.18 Q126 to Q130, Q134. On a real PostgreSQL.
 */
class EntitlementPartReviewScenarioTest extends EntitlementScenarioSupport {

    @Autowired
    PassengerEntitlementApplicationService applicationService;

    @Autowired
    EntitlementReviewService reviewService;

    private EntitlementApplicationResponse fileStudentApplication(Pax pax) {
        EntitlementApplicationResponse created = applicationService.submitApplication(
                pax.userId(), "PRIORITY_STUDENT", "Tran Van Minh", LocalDate.of(2003, 4, 4), "0911222333",
                "Đại học Bách khoa Hà Nội", "SV123", "2027-06-30", pngFile(), null);
        admin().update("insert into tblEntitlementEvidence (PassengerEntitlementId, DocumentType, StorageKey, Sha256, UploadedAt) "
                + "values (?, 'FACE_PHOTO', ?, repeat('a', 64), now())",
                created.getPassengerEntitlementId(), "entitlements/test/face/" + created.getPassengerEntitlementId() + ".jpg");
        return created;
    }

    private UUID staffId() {
        return admin().queryForObject("select UserAccountId from tblUserAccount where LoginIdentifier like 'fmc.support-agent@%'", UUID.class);
    }

    @Test
    @DisplayName("T-PR6 only the face photo was rejected: sending again without a new proof copies the proof, not the rejected face")
    void resubmitKeepsTheProofThatPassed() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse first = fileStudentApplication(pax);
        reviewService.reject(first.getPassengerEntitlementId(), staffId(), List.of(new RejectPart(EntitlementRejectPart.FACE, "Ảnh mờ")));

        EntitlementApplicationResponse again = applicationService.submitApplication(
                pax.userId(), "PRIORITY_STUDENT", null, null, null, null, null, null, null, null, first.getPassengerEntitlementId());

        assertThat(again.getApprovalStatus()).isEqualTo("PENDING");
        assertThat(again.getPassengerEntitlementId()).isNotEqualTo(first.getPassengerEntitlementId());
        assertThat(again.getIssuerName()).isEqualTo("Đại học Bách khoa Hà Nội");
        assertThat(again.getEvidenceFiles()).hasSize(1);
        assertThat(again.getEvidenceFiles().get(0).getDocumentType()).isEqualTo("STUDENT_CARD");
        // The copied proof is not judged again: staff review the new application from the start.
        assertThat(again.getEvidenceFiles().get(0).getReviewStatus()).isNull();
    }

    @Test
    @DisplayName("T-PR6 the proof paper was rejected: sending again without a new proof is refused with ENTITLEMENT_REUSE_INVALID")
    void resubmitWithoutNewProofAfterProofRejectedIsRefused() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse first = fileStudentApplication(pax);
        reviewService.reject(first.getPassengerEntitlementId(), staffId(),
                List.of(new RejectPart(EntitlementRejectPart.PROOF, "Thẻ hết hạn")));

        assertThatThrownBy(() -> applicationService.submitApplication(
                pax.userId(), "PRIORITY_STUDENT", null, null, null, null, null, null, null, null, first.getPassengerEntitlementId()))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_REUSE_INVALID));
    }

    @Test
    @DisplayName("T-PR6 a new proof sent without the contact fields is refused even when an old application is reused")
    void newProofNeedsTheContactFields() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse first = fileStudentApplication(pax);
        reviewService.reject(first.getPassengerEntitlementId(), staffId(),
                List.of(new RejectPart(EntitlementRejectPart.PROOF, "Thẻ hết hạn")));

        assertThatThrownBy(() -> applicationService.submitApplication(
                pax.userId(), "PRIORITY_STUDENT", null, null, null, "Đại học Bách khoa Hà Nội", null, null, pngFile(), null,
                first.getPassengerEntitlementId()))
                .isInstanceOf(AppException.class);
    }

    @Test
    @DisplayName("T-PR6 an application of another rider cannot be reused")
    void anotherRidersApplicationCannotBeReused() {
        Pax owner = newPassenger("COUNTER_VERIFIED");
        Pax other = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse first = fileStudentApplication(owner);
        reviewService.reject(first.getPassengerEntitlementId(), staffId(), List.of(new RejectPart(EntitlementRejectPart.FACE, "Ảnh mờ")));

        assertThatThrownBy(() -> applicationService.submitApplication(
                other.userId(), "PRIORITY_STUDENT", null, null, null, null, null, null, null, null, first.getPassengerEntitlementId()))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED));
    }

    @Test
    @DisplayName("T-PR7 a rider whose citizen ID still waits for staff can file the application, and approving it approves the card")
    void applicationIsAcceptedWhileTheCardWaitsForStaff() {
        Pax pax = newPassenger("EMAIL_OTP");
        byte[] hash = new byte[32];
        new java.security.SecureRandom().nextBytes(hash);
        admin().update("insert into tblPassengerIdentity (PassengerId, IdentityType, IdNumberHash, IdNumberEnc, IdNumberLast4, IsPrimary, "
                + "PhotoStorageKey, PhotoSha256, ReviewStatus, CreatedBy, UpdatedBy) "
                + "values (?, 'CCCD', ?, decode('bb','hex'), '0000', true, 'seed.png', repeat('a', 64), 'PENDING', ?, ?)",
                pax.passengerId(), hash, pax.userId(), pax.userId());

        EntitlementApplicationResponse created = fileStudentApplication(pax);
        assertThat(created.getApprovalStatus()).isEqualTo("PENDING");

        reviewService.approve(created.getPassengerEntitlementId(), staffId());

        String cardStatus = admin().queryForObject(
                "select ReviewStatus from tblPassengerIdentity where PassengerId = ?", String.class, pax.passengerId());
        assertThat(cardStatus).isEqualTo("APPROVED");
    }

    @Test
    @DisplayName("T-PR7 a rider with no citizen ID at all is still refused with ENTITLEMENT_VERIFICATION_REQUIRED")
    void applicationWithoutAnyCardIsRefused() {
        Pax pax = newPassenger("EMAIL_OTP");

        assertThatThrownBy(() -> applicationService.submitApplication(
                pax.userId(), "PRIORITY_STUDENT", "Tran Van Minh", LocalDate.of(2003, 4, 4), "0911222333",
                "Đại học Bách khoa Hà Nội", null, null, pngFile(), null))
                .isInstanceOfSatisfying(AppException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_VERIFICATION_REQUIRED));
    }
}
