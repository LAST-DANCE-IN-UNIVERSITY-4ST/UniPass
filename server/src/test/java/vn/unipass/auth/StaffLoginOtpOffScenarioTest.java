package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.exception.ErrorCode;

/** UNI-76 TEST.md T1–T10: staff login with AUTH_STAFF_LOGIN_OTP_ENABLED=false (demo mode). */
@TestPropertySource(properties = "unipass.auth.staff-login-otp-enabled=false")
class StaffLoginOtpOffScenarioTest extends AuthScenarioSupport {

    @Test
    @DisplayName("T1 right password: session at once, otpRequired false, user returned, no mail (Q5, Q6)")
    void t1_rightPasswordStartsSession() throws Exception {
        String email = seedEmail(FMC_004);

        MvcResult result = login(email, seedPassword())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.LOGIN_SUCCESS.getMessage()))
                .andExpect(jsonPath("$.data.otpRequired").value(false))
                .andExpect(jsonPath("$.data.user.email").exists())
                .andReturn();

        assertThat(result.getResponse().getCookie("SESSION")).isNotNull();
        assertThat(otp.count()).isZero();
    }

    @Test
    @DisplayName("T2 wrong password: 401 LOGIN_FAILED and FailedLoginCount 1 (Q5, UP-IAM-12)")
    void t2_wrongPasswordCounts() throws Exception {
        String email = seedEmail(FMC_004);

        login(email, "Wrong-pass1!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(ErrorCode.LOGIN_FAILED.getMessage()));

        assertThat(failedLoginCount(email)).isEqualTo(1);
    }

    @Test
    @DisplayName("T3 five wrong passwords lock the account; the right password is then refused (Q5, UP-IAM-12)")
    void t3_lockStillApplies() throws Exception {
        String email = seedEmail(FMC_004);
        times(5, () -> login(email, "Wrong-pass1!").andExpect(status().isUnauthorized()));

        login(email, seedPassword())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACCOUNT_LOCKED.getMessage()));
    }

    @Test
    @DisplayName("T4 MustChangePassword stays true in the answer (Q5, UP-IAM-27)")
    void t4_mustChangePassword() throws Exception {
        String email = seedEmail(FMC_004);
        admin().update("update tblUserAccount set MustChangePassword = true where LoginIdentifier = ?::citext", email);

        login(email, seedPassword())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.mustChangePassword").value(true));
    }

    @Test
    @DisplayName("T5 DISABLED staff: refused, no session (Q5)")
    void t5_disabledStaff() throws Exception {
        String email = seedEmail(FMC_004);
        admin().update("update tblUserAccount set Status = 'DISABLED' where LoginIdentifier = ?::citext", email);

        MvcResult result = login(email, seedPassword())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACCOUNT_DISABLED.getMessage()))
                .andReturn();

        assertThat(result.getResponse().getCookie("SESSION")).isNull();
    }

    @Test
    @DisplayName("T6 verify-otp: 400 OTP_NOT_AVAILABLE; resend-otp: 200 and no mail (Q7)")
    void t6_otpEndpointsOff() throws Exception {
        String email = seedEmail(FMC_004);

        verifyLoginOtp(email, "123456")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_NOT_AVAILABLE.getMessage()));
        mvc.perform(post("/login/resend-otp", Map.of("email", email))).andExpect(status().isOk());

        assertThat(otp.count()).isZero();
    }

    @Test
    @DisplayName("T7 passenger sign-up still mails a REGISTER code (UP-IAM-18)")
    void t7_registerStillNeedsOtp() throws Exception {
        register("pax76@x.com", PAX_PASSWORD, "Nguyễn Thị Mai").andExpect(status().isOk());

        assertThat(otp.lastTo("pax76@x.com").purpose()).isEqualTo(OtpPurpose.REGISTER);
        assertThat(account("pax76@x.com").get("status")).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("T8 staff forgot-password still mails a RESET_PASSWORD code (UP-IAM-13)")
    void t8_forgotPasswordStillNeedsOtp() throws Exception {
        String email = seedEmail(FMC_004);

        mvc.perform(post("/forgot-password", Map.of("email", email))).andExpect(status().isOk());

        assertThat(otp.lastTo(email).purpose()).isEqualTo(OtpPurpose.RESET_PASSWORD);
    }

    @Test
    @DisplayName("T9 IsVerified stays false after a login without OTP (Q9)")
    void t9_isVerifiedUnchanged() throws Exception {
        String email = seedEmail(FMC_004);

        login(email, seedPassword()).andExpect(status().isOk());

        assertThat(factor(email).get("isverified")).isEqualTo(false);
    }

    @Test
    @DisplayName("T10 tblSystemLog records the login without OTP (Q9)")
    void t10_logWritten() throws Exception {
        login(seedEmail(FMC_004), seedPassword()).andExpect(status().isOk());

        assertThat(admin().queryForObject(
                "select count(*) from tblSystemLog where Message like '%Staff logged in without OTP%'", Integer.class))
                .isEqualTo(1);
    }
}
