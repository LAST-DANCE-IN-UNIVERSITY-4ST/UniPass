package vn.unipass.passenger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.nio.file.Files;
import java.util.Base64;
import java.util.UUID;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.identity.IdentityReviewResponse;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.IdentityVerifiedMethod;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.IdentityReviewService;
import vn.unipass.service.PassengerEntitlementApplicationService;
import vn.unipass.service.PassengerIdentityApplicationService;

/**
 * UNI-103 generated cases T1–T13. Source: .vibe/UNI-103/TEST.md; SPECS Q1–Q12.
 */
class IdentityVerificationScenarioTest extends EntitlementScenarioSupport {

    private static final String CCCD = "012345678901";
    private static final String CCCD_ALT = "012345678902";
    private static PathHolder PHOTO_DIR = new PathHolder();

    private static final class PathHolder {
        java.nio.file.Path path;
    }

    @DynamicPropertySource
    static void identityPhotoStorage(DynamicPropertyRegistry registry) throws Exception {
        if (PHOTO_DIR.path == null) {
            PHOTO_DIR.path = Files.createTempDirectory("unipass-identity-photo-");
        }
        registry.add("unipass.physical-card.upload-dir", () -> PHOTO_DIR.path.toString());
        registry.add("unipass.physical-card.id-number-pepper",
                () -> "test-physical-card-id-pepper-32chars!!!!");
    }

    @Autowired
    PassengerIdentityApplicationService identityApplicationService;

    @Autowired
    IdentityReviewService identityReviewService;

    @Autowired
    PassengerEntitlementApplicationService entitlementApplicationService;

    private MockMultipartFile identityPng() {
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");
        return new MockMultipartFile("photo", "cccd.png", "image/png", png);
    }

    private UUID sysAdminId() {
        return admin().queryForObject(
                "select UserAccountId from tblUserAccount where LoginIdentifier like 'metro.operator-staff@%'", UUID.class);
    }

    @Test
    @DisplayName("T1 EMAIL_OTP submit CCCD+PNG → PENDING; level stays EMAIL_OTP")
    void T1() {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse status =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        assertThat(status.getReviewStatus()).isEqualTo(IdentityReviewStatus.PENDING);
        assertThat(status.getVerificationLevel()).isEqualTo(PassengerVerificationLevel.EMAIL_OTP);
        assertThat(status.getIdNumberLast4()).isEqualTo("8901");
        String photoKey = admin().queryForObject(
                "select PhotoStorageKey from tblPassengerIdentity where PassengerIdentityId = ?",
                String.class,
                status.getPassengerIdentityId());
        assertThat(photoKey).isNotBlank();
        String photoBackKey = admin().queryForObject(
                "select PhotoBackStorageKey from tblPassengerIdentity where PassengerIdentityId = ?",
                String.class,
                status.getPassengerIdentityId());
        assertThat(photoBackKey).isNotBlank();
        String level = admin().queryForObject(
                "select VerificationLevel from tblPassenger where PassengerId = ?", String.class, pax.passengerId());
        assertThat(level).isEqualTo("EMAIL_OTP");
    }

    @Test
    @DisplayName("T2 second submit while PENDING → IDENTITY_PENDING_EXISTS")
    void T2() {
        Pax pax = newPassenger("EMAIL_OTP");
        identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        try {
            identityApplicationService.submit(pax.userId(), CCCD_ALT, identityPng(), identityPng());
            throw new AssertionError("expected AppException");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_PENDING_EXISTS);
        }
    }

    @Test
    @DisplayName("T3 EMAIL_OTP entitlement submit → ENTITLEMENT_VERIFICATION_REQUIRED")
    void T3() {
        Pax pax = newPassenger("EMAIL_OTP");
        try {
            entitlementApplicationService.submitApplication(
                    pax.userId(),
                    "FREE_POOR",
                    "Nguyen Van A",
                    java.time.LocalDate.of(1990, 1, 1),
                    "0901234567",
                    "UBND phường A",
                    null,
                    null,
                    pngFile(),
                    pngFile());
            throw new AssertionError("expected AppException");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_VERIFICATION_REQUIRED);
        }
    }

    @Test
    @DisplayName("UNI-86 T6 the CCCD photo goes through the API with a private cache of 300 seconds, for staff and for its owner (Q12 C, Q14)")
    void uni86_t6_photoHasPrivateCacheHeader() throws Exception {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse submitted =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        byte[] png = identityPng().getBytes();

        byte[] staffBody = mvc.perform(MockMvcRequestBuilders
                        .get("/api/v1/identities/" + submitted.getPassengerIdentityId() + "/photo/download?side=front")
                        .cookie(staffSession("metro.operator-staff")))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", Matchers.allOf(
                        Matchers.containsString("private"), Matchers.containsString("max-age=300"),
                        Matchers.not(Matchers.containsString("no-store")))))
                .andReturn().getResponse().getContentAsByteArray();
        byte[] ownerBody = mvc.perform(MockMvcRequestBuilders
                        .get("/api/v1/passengers/me/identity/" + submitted.getPassengerIdentityId() + "/photo/download?side=back")
                        .cookie(loginAs(pax.email())))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", Matchers.allOf(
                        Matchers.containsString("private"), Matchers.containsString("max-age=300"))))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(staffBody).isEqualTo(png);
        assertThat(ownerBody).isEqualTo(png);
    }

    @Test
    @DisplayName("UNI-86 T7 another passenger cannot download someone else's CCCD photo: 403 UNAUTHORIZED (Q12 C)")
    void uni86_t7_otherPassengerCannotDownloadThePhoto() throws Exception {
        PassengerIdentityStatusResponse submitted =
                identityApplicationService.submit(newPassenger("EMAIL_OTP").userId(), CCCD, identityPng(), identityPng());
        Pax other = newPassenger("EMAIL_OTP");

        mvc.perform(MockMvcRequestBuilders
                        .get("/api/v1/passengers/me/identity/" + submitted.getPassengerIdentityId() + "/photo/download?side=front")
                        .cookie(loginAs(other.email())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
    }

    @Test
    @DisplayName("T4 staff approve → COUNTER_VERIFIED + COUNTER_MANUAL")
    void T4() {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse submitted =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        IdentityReviewResponse approved =
                identityReviewService.approve(submitted.getPassengerIdentityId(), sysAdminId());
        assertThat(approved.getReviewStatus()).isEqualTo(IdentityReviewStatus.APPROVED);
        assertThat(approved.getVerifiedMethod()).isEqualTo(IdentityVerifiedMethod.COUNTER_MANUAL);
        assertThat(approved.getVerifiedAt()).isNotNull();
        String level = admin().queryForObject(
                "select VerificationLevel from tblPassenger where PassengerId = ?", String.class, pax.passengerId());
        assertThat(level).isEqualTo("COUNTER_VERIFIED");
    }

    @Test
    @DisplayName("T5 after approve, entitlement submit passes verification gate")
    void T5() {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse submitted =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        identityReviewService.approve(submitted.getPassengerIdentityId(), sysAdminId());
        EntitlementApplicationResponse created = entitlementApplicationService.submitApplication(
                pax.userId(),
                "FREE_POOR",
                "Nguyen Van B",
                java.time.LocalDate.of(1988, 2, 2),
                "0912345678",
                "UBND phường B",
                null,
                null,
                pngFile(),
                pngFile());
        assertThat(created.getApprovalStatus()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("T6 reject PENDING → REJECTED; level unchanged")
    void T6() {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse submitted =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        IdentityReviewResponse rejected = identityReviewService.reject(
                submitted.getPassengerIdentityId(), sysAdminId(), "Ảnh mờ");
        assertThat(rejected.getReviewStatus()).isEqualTo(IdentityReviewStatus.REJECTED);
        assertThat(rejected.getRejectReason()).isEqualTo("Ảnh mờ");
        String level = admin().queryForObject(
                "select VerificationLevel from tblPassenger where PassengerId = ?", String.class, pax.passengerId());
        assertThat(level).isEqualTo("EMAIL_OTP");
    }

    @Test
    @DisplayName("T7 after REJECTED, resubmit same CCCD → PENDING")
    void T7() {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse submitted =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        identityReviewService.reject(submitted.getPassengerIdentityId(), sysAdminId(), "Ảnh mờ");
        PassengerIdentityStatusResponse again =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        assertThat(again.getReviewStatus()).isEqualTo(IdentityReviewStatus.PENDING);
        assertThat(again.getPassengerIdentityId()).isEqualTo(submitted.getPassengerIdentityId());
    }

    @Test
    @DisplayName("T8 reject without reason → IDENTITY_REJECT_REASON_REQUIRED")
    void T8() {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse submitted =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        try {
            identityReviewService.reject(submitted.getPassengerIdentityId(), sysAdminId(), "  ");
            throw new AssertionError("expected AppException");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_REJECT_REASON_REQUIRED);
        }
    }

    @Test
    @DisplayName("T9 approve when not PENDING → IDENTITY_NOT_PENDING")
    void T9() {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse submitted =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        identityReviewService.approve(submitted.getPassengerIdentityId(), sysAdminId());
        try {
            identityReviewService.approve(submitted.getPassengerIdentityId(), sysAdminId());
            throw new AssertionError("expected AppException");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_NOT_PENDING);
        }
    }

    @Test
    @DisplayName("T10 passenger GET /identities → 403")
    void T10() throws Exception {
        Pax pax = newPassenger("EMAIL_OTP");
        Cookie session = loginAs(pax.email());
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/identities")
                        .cookie(session))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("T11 PDF upload → IDENTITY_PHOTO_INVALID")
    void T11() {
        Pax pax = newPassenger("EMAIL_OTP");
        MockMultipartFile pdf = new MockMultipartFile("photo", "x.pdf", "application/pdf", new byte[] {1, 2, 3});
        try {
            identityApplicationService.submit(pax.userId(), CCCD, pdf, identityPng());
            throw new AssertionError("expected AppException");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_PHOTO_INVALID);
        }
    }

    @Test
    @DisplayName("T12 staff download identity photo from PhotoStorage")
    void T12() throws Exception {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse submitted =
                identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
        DownloadedEvidence downloaded = identityReviewService.downloadPhoto(submitted.getPassengerIdentityId(), "front");
        assertThat(downloaded.resource()).isNotNull();
        assertThat(downloaded.contentType()).isIn("image/png", "image/jpeg");
        Resource resource = downloaded.resource();
        assertThat(resource.contentLength()).isGreaterThan(0);
    }

    @Test
    @DisplayName("T13 approve when passenger already EKYC_ID → level stays EKYC_ID")
    void T13() {
        Pax pax = newPassenger("EKYC_ID");
        // Force a PENDING row despite already verified: insert via service would block — use JDBC then approve
        try {
            identityApplicationService.submit(pax.userId(), CCCD, identityPng(), identityPng());
            throw new AssertionError("expected IDENTITY_ALREADY_VERIFIED");
        } catch (AppException ex) {
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_ALREADY_VERIFIED);
        }
        // Seed a PENDING identity for EKYC passenger to exercise approve branch
        admin().update(
                "insert into tblPassengerIdentity (PassengerId, IdentityType, IdNumberHash, IdNumberEnc, IdNumberLast4, "
                        + "IsPrimary, PhotoStorageKey, PhotoSha256, ReviewStatus, CreatedBy, UpdatedBy) "
                        + "values (?, 'CCCD', decode('aa','hex'), decode('bb','hex'), '8901', false, 'seed.png', "
                        + "repeat('a',64), 'PENDING', ?, ?)",
                pax.passengerId(),
                pax.userId(),
                pax.userId());
        // Write a real photo file for download path optional; approve only needs PENDING
        Long id = admin().queryForObject(
                "select PassengerIdentityId from tblPassengerIdentity where PassengerId = ?",
                Long.class,
                pax.passengerId());
        // Photo key must exist for disk if download; for approve create empty file
        try {
            Files.writeString(PHOTO_DIR.path.resolve("seed.png"), "x");
        } catch (Exception e) {
            throw new AssertionError(e);
        }
        IdentityReviewResponse approved = identityReviewService.approve(id, sysAdminId());
        assertThat(approved.getReviewStatus()).isEqualTo(IdentityReviewStatus.APPROVED);
        String level = admin().queryForObject(
                "select VerificationLevel from tblPassenger where PassengerId = ?", String.class, pax.passengerId());
        assertThat(level).isEqualTo("EKYC_ID");
    }
}
