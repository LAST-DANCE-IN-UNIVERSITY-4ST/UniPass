package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 1: POST auth/login, staff branch (T15–T23). */
class StaffLoginScenarioTest extends AuthScenarioSupport {

    @Test
    @DisplayName("T15 right password: otpRequired, no session, one 6-digit LOGIN code mailed (UP-IAM-21, UP-IAM-26)")
    void t15_rightPasswordSendsLoginCode() throws Exception {
        String email = seedEmail(FMC_004);

        MvcResult result = login(email, seedPassword())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.LOGIN_OTP_SENT.getMessage()))
                .andExpect(jsonPath("$.data.otpRequired").value(true))
                .andExpect(jsonPath("$.data.user").doesNotExist())
                .andReturn();

        assertThat(result.getResponse().getCookie("SESSION")).isNull();
        assertThat(otp.sentTo(email)).singleElement().satisfies(sent -> {
            assertThat(sent.purpose()).isEqualTo(OtpPurpose.LOGIN);
            assertThat(sent.code()).matches("\\d{6}");
        });
    }

    @Test
    @DisplayName("T16 wrong password: 401 LOGIN_FAILED, FailedLoginCount 1, no mail (UP-IAM-02, UP-IAM-12)")
    void t16_wrongPasswordCounts() throws Exception {
        String email = seedEmail(FMC_004);

        login(email, "Wrong-pass1!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(ErrorCode.LOGIN_FAILED.getMessage()));

        assertThat(failedLoginCount(email)).isEqualTo(1);
        assertThat(otp.count()).isZero();
    }

    @Test
    @DisplayName("T17 unknown email reads exactly like a wrong password (Q68)")
    void t17_unknownEmailSameAsWrongPassword() throws Exception {
        String wrongPassword = login(seedEmail(FMC_004), "Wrong-pass1!").andReturn().getResponse().getContentAsString();

        String unknownEmail = login("nobody@x.com", "Wrong-pass1!")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknownEmail).isEqualTo(wrongPassword);
    }

    @Test
    @DisplayName("T18 fifth wrong password locks for 15 minutes; the right password is then refused (UP-IAM-12)")
    void t18_fifthFailureLocks() throws Exception {
        String email = seedEmail(FMC_004);
        Instant t = clock.instant();
        times(5, () -> login(email, "Wrong-pass1!").andExpect(status().isUnauthorized()));

        login(email, seedPassword())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACCOUNT_LOCKED.getMessage()));

        Instant lockedUntil = ((Timestamp) account(email).get("lockeduntil")).toInstant();
        assertThat(lockedUntil).isEqualTo(t.plus(Duration.ofMinutes(15))); // UP-IAM-12
        assertThat(otp.count()).isZero();
    }

    @Test
    @DisplayName("T19 after 15 minutes and 1 second the right password works again (UP-IAM-12)")
    void t19_lockOpensByItself() throws Exception {
        String email = seedEmail(FMC_004);
        times(5, () -> login(email, "Wrong-pass1!").andExpect(status().isUnauthorized()));
        clock.advance(Duration.ofMinutes(15).plusSeconds(1));

        login(email, seedPassword())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.LOGIN_OTP_SENT.getMessage()));
    }

    @Test
    @DisplayName("T20 disabled staff with the right password: 403 ACCOUNT_DISABLED (Q68)")
    void t20_disabledStaff() throws Exception {
        String email = seedEmail(FMC_005);
        admin().update("update tblUserAccount set Status = 'DISABLED' where LoginIdentifier = ?", email);

        login(email, seedPassword())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACCOUNT_DISABLED.getMessage()));
    }

    @Test
    @DisplayName("T21 wrong password reads the same for staff and passenger (UP-IAM-26 v0.5)")
    void t21_wrongPasswordSameForStaffAndPassenger() throws Exception {
        insertPassenger("pax-t21@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);

        MvcResult staff = login(seedEmail(FMC_004), "Wrong-pass1!").andReturn();
        MvcResult passenger = login("pax-t21@x.com", "Wrong-pass1!").andReturn();

        assertThat(staff.getResponse().getStatus()).isEqualTo(401);
        assertThat(passenger.getResponse().getStatus()).isEqualTo(401);
        assertThat(passenger.getResponse().getContentAsString()).isEqualTo(staff.getResponse().getContentAsString());
    }

    @Test
    @DisplayName("T22 the SYSTEM login 'system' is refused as a wrong password (UP-IAM-06, UP-IAM-26 v0.5)")
    void t22_systemCannotLogIn() throws Exception {
        login("system", "Any-pass1!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(ErrorCode.LOGIN_FAILED.getMessage()));
    }

    @Test
    @DisplayName("T23 right password again after 30 seconds: OTP_RESEND_TOO_SOON, still one mail (UP-IAM-22)")
    void t23_secondStepOneTooSoon() throws Exception {
        String email = seedEmail(FMC_004);
        login(email, seedPassword()).andExpect(status().isOk());
        clock.advance(Duration.ofSeconds(30));

        login(email, seedPassword())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_RESEND_TOO_SOON.getMessage()));

        assertThat(otp.sentTo(email)).hasSize(1);
    }
}
