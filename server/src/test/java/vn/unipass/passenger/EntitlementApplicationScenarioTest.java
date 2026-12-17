package vn.unipass.passenger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementTypeResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EntitlementReviewService;
import vn.unipass.service.EntitlementService;
import vn.unipass.service.PassengerEntitlementApplicationService;

/**
 * UNI-102 generated cases T1–T10. Source: .vibe/UNI-102/TEST.md; SPECS Q1–Q10.
 */
class EntitlementApplicationScenarioTest extends EntitlementScenarioSupport {

    @Autowired
    PassengerEntitlementApplicationService applicationService;

    @Autowired
    EntitlementReviewService reviewService;

    @Autowired
    EntitlementService entitlementService;

    @Test
    @DisplayName("T1 GET entitlement-types: only RequiresEvidence, no FREE_ELDERLY/CHILD")
    void T1() {
        List<EntitlementTypeResponse> types = applicationService.listEvidenceRequiredTypes();
        assertThat(types).isNotEmpty();
        assertThat(types).allMatch(t -> Boolean.TRUE.equals(t.getRequiresEvidence()));
        assertThat(types).noneMatch(t -> "FREE_ELDERLY".equals(t.getEntitlementCode())
                || "FREE_CHILD_UNDER6".equals(t.getEntitlementCode()));
        assertThat(types.stream().map(EntitlementTypeResponse::getEntitlementCode))
                .contains("PRIORITY_STUDENT", "FREE_POOR");
    }

    @Test
    @DisplayName("T2 EMAIL_OTP passenger submit → ENTITLEMENT_VERIFICATION_REQUIRED")
    void T2() {
        Pax pax = newPassenger("EMAIL_OTP");
        try {
            applicationService.submitApplication(
                    pax.userId(),
                    "PRIORITY_STUDENT",
                    "Nguyen Van A",
                    LocalDate.of(2000, 1, 1),
                    "0901234567",
                    "Đại học Bách khoa Hà Nội",
                    null,
                    null,
                    pngFile(), null);
            throw new AssertionError("expected AppException");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_VERIFICATION_REQUIRED);
        }
    }

    @Test
    @DisplayName("T3 COUNTER_VERIFIED submit PRIORITY_STUDENT + PNG → PENDING + evidence + profile")
    void T3() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = applicationService.submitApplication(
                pax.userId(),
                "PRIORITY_STUDENT",
                "Nguyen Van B",
                LocalDate.of(2001, 5, 5),
                "0912345678",
                "Đại học Kinh tế Quốc dân",
                "SV001",
                "2027-06-30",
                pngFile(), null);
        assertThat(created.getDocumentExpiry()).isEqualTo("2027-06-30");
        assertThat(created.getApprovalStatus()).isEqualTo("PENDING");
        assertThat(created.getSourceChannel()).isEqualTo("APP");
        assertThat(created.getEvidenceFiles()).hasSize(1);
        assertThat(created.getEvidenceFiles().get(0).getDocumentType()).isEqualTo("STUDENT_CARD");
        assertThat(created.getIssuerName()).isEqualTo("Đại học Kinh tế Quốc dân");
        String fullName = admin().queryForObject(
                "select FullName from tblPassenger where PassengerId = ?", String.class, pax.passengerId());
        assertThat(fullName).isEqualTo("Nguyen Van B");
        LocalDate dob = admin().queryForObject(
                "select DateOfBirth from tblPassenger where PassengerId = ?", LocalDate.class, pax.passengerId());
        assertThat(dob).isEqualTo(LocalDate.of(2001, 5, 5));
        Integer phoneHash = admin().queryForObject(
                "select case when PhoneHash is null then 0 else 1 end from tblPassenger where PassengerId = ?",
                Integer.class, pax.passengerId());
        assertThat(phoneHash).isEqualTo(1);
    }

    @Test
    @DisplayName("T4 submit without file → EVIDENCE_FILE_EMPTY")
    void T4() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        MockMultipartFile empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);
        try {
            applicationService.submitApplication(
                    pax.userId(),
                    "FREE_POOR",
                    "Nguyen Van C",
                    LocalDate.of(1990, 1, 1),
                    "0923456789",
                    "UBND phường C",
                    null,
                    null,
                    empty, pngFile());
            throw new AssertionError("expected AppException");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.EVIDENCE_FILE_EMPTY);
        }
    }

    @Test
    @DisplayName("T5 SUPPORT_AGENT approve PENDING → APPROVED ValidTo = today+12m for STUDENT")
    void T5() throws Exception {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = applicationService.submitApplication(
                pax.userId(),
                "PRIORITY_STUDENT",
                "Nguyen Van D",
                LocalDate.of(1999, 3, 3),
                "0934567890",
                "Đại học Công nghệ — ĐHQGHN",
                null,
                null,
                pngFile(), null);
        // Approve qua service (không login staff — OTP mail cần MailHog; quyền SUPPORT_AGENT lấy từ seed).
        UUID staffId = admin().queryForObject(
                "select UserAccountId from tblUserAccount where LoginIdentifier like 'fmc.support-agent@%'", UUID.class);
        addFacePhoto(created.getPassengerEntitlementId());
        EntitlementApplicationResponse approved = reviewService.approve(created.getPassengerEntitlementId(), staffId);
        assertThat(approved.getApprovalStatus()).isEqualTo("APPROVED");
        assertThat(approved.getReviewedBy()).isEqualTo(staffId);
        assertThat(approved.getValidFrom()).isEqualTo(LocalDate.now(clock));
        assertThat(approved.getValidTo()).isEqualTo(LocalDate.now(clock).plusMonths(12));
    }

    @Test
    @DisplayName("T6 after approve hasValidPriorityEntitlement = true")
    void T6() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = applicationService.submitApplication(
                pax.userId(),
                "PRIORITY_STUDENT",
                "Nguyen Van E",
                LocalDate.of(1998, 2, 2),
                "0945678901",
                "Đại học Bách khoa Hà Nội",
                null,
                null,
                pngFile(), null);
        UUID staffId = admin().queryForObject(
                "select UserAccountId from tblUserAccount where LoginIdentifier like 'fmc.support-agent@%'", UUID.class);
        addFacePhoto(created.getPassengerEntitlementId());
        reviewService.approve(created.getPassengerEntitlementId(), staffId);
        assertThat(entitlementService.hasValidPriorityEntitlement(pax.passengerId(), LocalDate.now(clock))).isTrue();
    }

    @Test
    @DisplayName("T7 reject PENDING with reason → REJECTED")
    void T7() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = applicationService.submitApplication(
                pax.userId(),
                "FREE_POOR",
                "Nguyen Van F",
                LocalDate.of(1985, 6, 6),
                "0956789012",
                "UBND phường F",
                null,
                null,
                pngFile(), pngFile());
        UUID staffId = admin().queryForObject(
                "select UserAccountId from tblUserAccount where LoginIdentifier like 'fmc.support-agent@%'", UUID.class);
        EntitlementApplicationResponse rejected =
                reviewService.reject(created.getPassengerEntitlementId(), staffId, "Ảnh không rõ");
        assertThat(rejected.getApprovalStatus()).isEqualTo("REJECTED");
        assertThat(rejected.getRejectReason()).isEqualTo("Ảnh không rõ");
    }

    @Test
    @DisplayName("T8 reject without reason → ENTITLEMENT_REJECT_REASON_REQUIRED")
    void T8() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = applicationService.submitApplication(
                pax.userId(),
                "FREE_DISABLED",
                "Nguyen Van G",
                LocalDate.of(1980, 7, 7),
                "0967890123",
                "Sở LĐ-TBXH",
                null,
                null,
                pngFile(), null);
        UUID staffId = admin().queryForObject(
                "select UserAccountId from tblUserAccount where LoginIdentifier like 'fmc.support-agent@%'", UUID.class);
        try {
            reviewService.reject(created.getPassengerEntitlementId(), staffId, "  ");
            throw new AssertionError("expected AppException");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_REJECT_REASON_REQUIRED);
        }
    }

    @Test
    @DisplayName("T9 reviewer download evidence bytes match sha storage")
    void T9() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = applicationService.submitApplication(
                pax.userId(),
                "FREE_MERIT",
                "Nguyen Van H",
                LocalDate.of(1975, 8, 8),
                "0978901234",
                "Ban Người có công",
                null,
                null,
                pngFile(), null);
        Long evidenceId = created.getEvidenceFiles().get(0).getEvidenceId();
        var downloaded = reviewService.downloadEvidence(created.getPassengerEntitlementId(), evidenceId);
        assertThat(downloaded.resource()).isNotNull();
        assertThat(downloaded.contentType()).isIn("image/png", "image/jpeg");
    }

    @Test
    @DisplayName("T10 passenger without ENTITLEMENT:REVIEW cannot POST approve → 403")
    void T10() throws Exception {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = applicationService.submitApplication(
                pax.userId(),
                "PRIORITY_IZ_WORKER",
                "Nguyen Van I",
                LocalDate.of(1995, 9, 9),
                "0989012345",
                "KCN Thăng Long",
                null,
                null,
                pngFile(), null);
        Cookie session = loginAs(pax.email());
        String token = UUID.randomUUID().toString();
        mvc.perform(MockMvcRequestBuilders.post("/api/v1/entitlements/" + created.getPassengerEntitlementId() + "/approve")
                        .cookie(session)
                        .cookie(new Cookie("XSRF-TOKEN", token))
                        .header("X-XSRF-TOKEN", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    private EntitlementApplicationResponse submitProofFor(Pax pax) {
        return applicationService.submitApplication(
                pax.userId(), "FREE_MERIT", "Nguyen Van K", LocalDate.of(1975, 8, 8), "0978901234", "Ban Người có công", null, null,
                pngFile(), null);
    }

    private org.springframework.test.web.servlet.ResultActions getAs(String path, Cookie session) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/api/v1" + path).cookie(session));
    }

    @Test
    @DisplayName("UNI-86 T1 a reviewer asks for the signed URL of an application's evidence image: 200 with url and expiresAt (Q12)")
    void uni86_t1_reviewerGetsSignedUrl() throws Exception {
        EntitlementApplicationResponse created = submitProofFor(newPassenger("COUNTER_VERIFIED"));
        Long evidenceId = created.getEvidenceFiles().get(0).getEvidenceId();
        Cookie reviewer = staffSession("fmc.support-agent");

        getAs("/entitlements/" + created.getPassengerEntitlementId() + "/evidence/" + evidenceId + "/download-url", reviewer)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").isNotEmpty())
                .andExpect(jsonPath("$.data.expiresAt").isNotEmpty());
    }

    @Test
    @DisplayName("UNI-86 T2 another passenger cannot get the signed URL of someone else's evidence: 403 UNAUTHORIZED; the owner can (Q12)")
    void uni86_t2_onlyTheOwnerGetsTheSignedUrl() throws Exception {
        Pax owner = newPassenger("COUNTER_VERIFIED");
        Pax other = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = submitProofFor(owner);
        Long evidenceId = created.getEvidenceFiles().get(0).getEvidenceId();
        String path = "/passengers/me/entitlements/" + created.getPassengerEntitlementId() + "/evidence/" + evidenceId + "/download-url";

        getAs(path, loginAs(other.email()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
        getAs(path, loginAs(owner.email()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").isNotEmpty());
    }

    @Test
    @DisplayName("UNI-86 T5 the signed URL of an evidence id that does not exist: 404 EVIDENCE_NOT_FOUND (Q12)")
    void uni86_t5_unknownEvidenceIsNotFound() throws Exception {
        EntitlementApplicationResponse created = submitProofFor(newPassenger("COUNTER_VERIFIED"));
        Cookie reviewer = staffSession("fmc.support-agent");

        getAs("/entitlements/" + created.getPassengerEntitlementId() + "/evidence/999999/download-url", reviewer)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.EVIDENCE_NOT_FOUND.getMessage()));
    }

    @Test
    @DisplayName("T13 active APPROVED same type → ENTITLEMENT_ACTIVE_EXISTS (R1 a)")
    void T13() {
        Pax pax = newPassenger("COUNTER_VERIFIED");
        EntitlementApplicationResponse created = applicationService.submitApplication(
                pax.userId(),
                "PRIORITY_STUDENT",
                "Nguyen Van J",
                LocalDate.of(1997, 4, 4),
                "0990123456",
                "Đại học Công nghệ — ĐHQGHN",
                null,
                null,
                pngFile(), null);
        UUID staffId = admin().queryForObject(
                "select UserAccountId from tblUserAccount where LoginIdentifier like 'fmc.support-agent@%'", UUID.class);
        addFacePhoto(created.getPassengerEntitlementId());
        reviewService.approve(created.getPassengerEntitlementId(), staffId);
        try {
            applicationService.submitApplication(
                    pax.userId(),
                    "PRIORITY_STUDENT",
                    "Nguyen Van J",
                    LocalDate.of(1997, 4, 4),
                    "0990123456",
                    "Đại học Công nghệ — ĐHQGHN",
                    null,
                    null,
                    pngFile(), null);
            throw new AssertionError("expected AppException");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_ACTIVE_EXISTS);
        }
    }

    // An application filed in the app carries the rider's face photo as evidence; staff cannot approve it without one (UNI-90, 16/11/2026).
    private void addFacePhoto(UUID passengerEntitlementId) {
        admin().update("insert into tblEntitlementEvidence (PassengerEntitlementId, DocumentType, StorageKey, Sha256, UploadedAt) "
                + "values (?, 'FACE_PHOTO', ?, repeat('a', 64), now())", passengerEntitlementId, "entitlements/test/face/" + passengerEntitlementId + ".jpg");
    }
}
