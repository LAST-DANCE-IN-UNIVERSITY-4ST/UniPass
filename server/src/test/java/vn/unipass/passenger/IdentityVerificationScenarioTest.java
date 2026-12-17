package vn.unipass.passenger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Base64;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.PassengerEntitlementApplicationService;
import vn.unipass.service.PassengerIdentityApplicationService;

/**
 * Citizen ID verification in the eKYC model (UNI-90 Q27): the server reads both photos at submit; a matching, in-date card is
 * approved at once with no staff step; a number that differs, an expired card or an ID already used by another account is refused and
 * nothing is kept. The card reader is the fake of {@link FakeCccdOcrService}: it "reads" the digits in the photo's file name.
 */
class IdentityVerificationScenarioTest extends EntitlementScenarioSupport {

    private static final String CCCD = "012345678901";
    private static final PathHolder PHOTO_DIR = new PathHolder();

    private static final class PathHolder {
        java.nio.file.Path path;
    }

    @DynamicPropertySource
    static void identityPhotoStorage(DynamicPropertyRegistry registry) throws Exception {
        if (PHOTO_DIR.path == null) {
            PHOTO_DIR.path = Files.createTempDirectory("unipass-identity-photo-");
        }
        registry.add("unipass.physical-card.upload-dir", () -> PHOTO_DIR.path.toString());
        registry.add("unipass.physical-card.id-number-pepper", () -> "test-physical-card-id-pepper-32chars!!!!");
    }

    @Autowired
    PassengerIdentityApplicationService identityApplicationService;

    @Autowired
    PassengerEntitlementApplicationService entitlementApplicationService;

    @AfterEach
    void resetReader() {
        FakeCccdOcrService.reset();
    }

    // A card photo whose file name carries the number the fake reader will "read".
    private MockMultipartFile card(String idNumber) {
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");
        return new MockMultipartFile("photo", "cccd-" + idNumber + ".png", "image/png", png);
    }

    private PassengerIdentityStatusResponse submit(Pax pax, String idNumber) {
        return identityApplicationService.submit(pax.userId(), idNumber, card(idNumber), card(idNumber));
    }

    @Test
    @DisplayName("T1 Q27: a matching, in-date card is approved at once as EKYC_OCR; the level becomes EKYC_ID and the name and birth date come from the card")
    void T1() {
        Pax pax = newPassenger("EMAIL_OTP");

        PassengerIdentityStatusResponse status = submit(pax, CCCD);

        assertThat(status.getReviewStatus()).isEqualTo(IdentityReviewStatus.APPROVED);
        assertThat(status.getVerificationLevel()).isEqualTo(PassengerVerificationLevel.EKYC_ID);
        assertThat(status.isVerifiedEnoughForEntitlement()).isTrue();
        assertThat(status.getIdNumberLast4()).isEqualTo("8901");
        assertThat(admin().queryForObject("select VerifiedMethod from tblPassengerIdentity where PassengerIdentityId = ?", String.class,
                status.getPassengerIdentityId())).isEqualTo("EKYC_OCR");
        assertThat(admin().queryForObject("select PhotoStorageKey is not null and PhotoBackStorageKey is not null "
                + "from tblPassengerIdentity where PassengerIdentityId = ?", Boolean.class, status.getPassengerIdentityId())).isTrue();
        assertThat(admin().queryForObject("select FullName from tblPassenger where PassengerId = ?", String.class, pax.passengerId()))
                .isEqualTo("Nguyen Van A");
        assertThat(admin().queryForObject("select DateOfBirth from tblPassenger where PassengerId = ?", LocalDate.class, pax.passengerId()))
                .isEqualTo(LocalDate.of(1990, 1, 1));
    }

    @Test
    @DisplayName("T2 Q27: a rider who is verified already cannot submit again: IDENTITY_ALREADY_VERIFIED")
    void T2() {
        Pax pax = newPassenger("EMAIL_OTP");
        submit(pax, CCCD);

        assertThatThrownBy(() -> submit(pax, CCCD)).isInstanceOfSatisfying(AppException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_ALREADY_VERIFIED));
    }

    @Test
    @DisplayName("T3 UNI-103: a rider who is only EMAIL_OTP cannot apply for a concession: ENTITLEMENT_VERIFICATION_REQUIRED")
    void T3() {
        Pax pax = newPassenger("EMAIL_OTP");

        assertThatThrownBy(() -> entitlementApplicationService.submitApplication(pax.userId(), "FREE_POOR", "Nguyen Van A",
                LocalDate.of(1990, 1, 1), "0901234567", "UBND phường A", null, null, pngFile(), pngFile()))
                .isInstanceOfSatisfying(AppException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.ENTITLEMENT_VERIFICATION_REQUIRED));
    }

    @Test
    @DisplayName("T4 Q27: the number typed differs from the one on the photo: IDENTITY_NOT_MATCHED and nothing is kept")
    void T4() {
        Pax pax = newPassenger("EMAIL_OTP");

        assertThatThrownBy(() -> identityApplicationService.submit(pax.userId(), "012345678999", card(CCCD), card(CCCD)))
                .isInstanceOfSatisfying(AppException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_NOT_MATCHED));
        assertThat(admin().queryForObject("select count(*) from tblPassengerIdentity where PassengerId = ?", Integer.class, pax.passengerId()))
                .isZero();
        assertThat(admin().queryForObject("select VerificationLevel from tblPassenger where PassengerId = ?", String.class, pax.passengerId()))
                .isEqualTo("EMAIL_OTP");
    }

    @Test
    @DisplayName("T5 Q27: an expired card is refused: IDENTITY_CARD_EXPIRED, nothing is kept")
    void T5() {
        Pax pax = newPassenger("EMAIL_OTP");
        FakeCccdOcrService.expiryDate = "01/01/2020";

        assertThatThrownBy(() -> submit(pax, CCCD)).isInstanceOfSatisfying(AppException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_CARD_EXPIRED));
        assertThat(admin().queryForObject("select count(*) from tblPassengerIdentity where PassengerId = ?", Integer.class, pax.passengerId()))
                .isZero();
    }

    @Test
    @DisplayName("T6 Q27: a number already bound to another account is refused: IDENTITY_ID_NUMBER_TAKEN")
    void T6() {
        submit(newPassenger("EMAIL_OTP"), "012345678777");
        Pax other = newPassenger("EMAIL_OTP");

        assertThatThrownBy(() -> submit(other, "012345678777")).isInstanceOfSatisfying(AppException.class,
                ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_ID_NUMBER_TAKEN));
    }

    @Test
    @DisplayName("T7 UNI-103 T5: after eKYC the rider passes the gate to apply for a concession")
    void T7() {
        Pax pax = newPassenger("EMAIL_OTP");
        submit(pax, CCCD);

        EntitlementApplicationResponse created = entitlementApplicationService.submitApplication(pax.userId(), "FREE_POOR", "Nguyen Van A",
                LocalDate.of(1990, 1, 1), "0912345678", "UBND phường B", null, null, pngFile(), pngFile());

        assertThat(created.getApprovalStatus()).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("UNI-86 T6 the owner downloads the ID photo through the API with a private cache of 300 seconds (Q12 C, Q14)")
    void uni86_t6_photoHasPrivateCacheHeader() throws Exception {
        Pax pax = newPassenger("EMAIL_OTP");
        PassengerIdentityStatusResponse submitted = submit(pax, CCCD);
        byte[] png = card(CCCD).getBytes();

        byte[] ownerBody = mvc.perform(MockMvcRequestBuilders
                        .get("/api/v1/passengers/me/identity/" + submitted.getPassengerIdentityId() + "/photo/download?side=back")
                        .cookie(loginAs(pax.email())))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", Matchers.allOf(
                        Matchers.containsString("private"), Matchers.containsString("max-age=300"))))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(ownerBody).isEqualTo(png);
    }

    @Test
    @DisplayName("UNI-86 T7 another passenger cannot download someone else's ID photo: 403 UNAUTHORIZED (Q12 C)")
    void uni86_t7_otherPassengerCannotDownloadThePhoto() throws Exception {
        PassengerIdentityStatusResponse submitted = submit(newPassenger("EMAIL_OTP"), CCCD);
        Pax other = newPassenger("EMAIL_OTP");

        mvc.perform(MockMvcRequestBuilders
                        .get("/api/v1/passengers/me/identity/" + submitted.getPassengerIdentityId() + "/photo/download?side=front")
                        .cookie(loginAs(other.email())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
    }

    @Test
    @DisplayName("T11 a PDF in place of a photo: IDENTITY_PHOTO_INVALID")
    void T11() {
        Pax pax = newPassenger("EMAIL_OTP");
        MockMultipartFile pdf = new MockMultipartFile("photo", "cccd-" + CCCD + ".pdf", "application/pdf", new byte[] {1, 2, 3});

        assertThatThrownBy(() -> identityApplicationService.submit(pax.userId(), CCCD, pdf, card(CCCD)))
                .isInstanceOfSatisfying(AppException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.IDENTITY_PHOTO_INVALID));
    }
}
