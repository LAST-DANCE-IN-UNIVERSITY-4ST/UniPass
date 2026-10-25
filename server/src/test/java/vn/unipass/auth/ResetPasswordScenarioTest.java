package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 10: POST auth/forgot-password/verify-otp and auth/reset-password (T75–T82). */
class ResetPasswordScenarioTest extends AuthScenarioSupport {

    private static final String NEW_PASSWORD = "Newpass1!";

    private String requestResetCode(String email) throws Exception {
        mvc.perform(post("/forgot-password", Map.of("email", email))).andExpect(status().isOk());
        return otp.lastTo(email).code();
    }

    private ResultActions verifyResetOtp(String email, String code) throws Exception {
        return mvc.perform(post("/forgot-password/verify-otp", Map.of("email", email, "code", code)));
    }

    private ResultActions resetPassword(String email, String code, String newPassword) throws Exception {
        return mvc.perform(post("/reset-password", Map.of("email", email, "code", code, "newPassword", newPassword)));
    }

    @Test
    @DisplayName("T75 verify keeps the code; a wrong code counts once (Q79 (a))")
    void t75_verifyDoesNotConsume() throws Exception {
        insertPassenger("pax75@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        String code = requestResetCode("pax75@x.com");

        verifyResetOtp("pax75@x.com", code)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.RESET_OTP_VALID.getMessage()));
        verifyResetOtp("pax75@x.com", wrongCode(code))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_INVALID.getMessage()));

        assertThat(factor("pax75@x.com").get("otphash")).isNotNull();
        assertThat(((Number) factor("pax75@x.com").get("otpfailedcount")).intValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("T76 reset unlocks a locked account and clears counters; the new password logs in (UP-IAM-13)")
    void t76_resetUnlocks() throws Exception {
        insertPassenger("pax76@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        times(5, () -> login("pax76@x.com", "Wrong-pass1!").andExpect(status().isUnauthorized()));
        String code = requestResetCode("pax76@x.com");

        resetPassword("pax76@x.com", code, NEW_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.PASSWORD_RESET_SUCCESS.getMessage()));

        assertThat(failedLoginCount("pax76@x.com")).isZero();
        assertThat(account("pax76@x.com").get("lockeduntil")).isNull();
        assertThat(account("pax76@x.com").get("mustchangepassword")).isEqualTo(false);
        login("pax76@x.com", NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T77 reset at +3m01s: OTP_EXPIRED, password unchanged (UP-IAM-13)")
    void t77_expiredCode() throws Exception {
        insertPassenger("pax77@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        String code = requestResetCode("pax77@x.com");
        Object hashBefore = account("pax77@x.com").get("passwordhash");
        clock.advance(Duration.ofMinutes(3).plusSeconds(1));

        resetPassword("pax77@x.com", code, NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_EXPIRED.getMessage()));

        assertThat(account("pax77@x.com").get("passwordhash")).isEqualTo(hashBefore);
    }

    @Test
    @DisplayName("T78 five wrong codes at verify, then reset with the right code: OTP_NOT_AVAILABLE (UP-IAM-13)")
    void t78_fiveWrongCodesCancel() throws Exception {
        insertPassenger("pax78@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        String code = requestResetCode("pax78@x.com");
        times(5, () -> verifyResetOtp("pax78@x.com", wrongCode(code)).andExpect(status().isBadRequest()));

        resetPassword("pax78@x.com", code, NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_NOT_AVAILABLE.getMessage()));
    }

    @Test
    @DisplayName("T79 the same code after a successful reset: OTP_NOT_AVAILABLE (UP-IAM-13)")
    void t79_codeWorksOnce() throws Exception {
        insertPassenger("pax79@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        String code = requestResetCode("pax79@x.com");
        resetPassword("pax79@x.com", code, NEW_PASSWORD).andExpect(status().isOk());

        resetPassword("pax79@x.com", code, "Another1!")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_NOT_AVAILABLE.getMessage()));
    }

    @Test
    @DisplayName("T80 a LOGIN code sent to reset-password: OTP_NOT_AVAILABLE, password unchanged (UP-IAM-22)")
    void t80_loginCodeCannotReset() throws Exception {
        String email = seedEmail(FMC_004);
        login(email, seedPassword()).andExpect(status().isOk());
        Object hashBefore = account(email).get("passwordhash");

        resetPassword(email, otp.lastTo(email).code(), NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_NOT_AVAILABLE.getMessage()));

        assertThat(account(email).get("passwordhash")).isEqualTo(hashBefore);
    }

    @Test
    @DisplayName("T81 reset deletes every session of the account and logs PASSWORD_CHANGED (UP-IAM-25, Q49)")
    void t81_resetRevokesSessions() throws Exception {
        insertPassenger("pax81@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        Cookie session = passengerLogin("pax81@x.com", PAX_PASSWORD);
        String code = requestResetCode("pax81@x.com");

        resetPassword("pax81@x.com", code, NEW_PASSWORD).andExpect(status().isOk());

        mvc.perform(get("/me", session)).andExpect(status().isUnauthorized());
        assertThat(systemLogCount("reason=PASSWORD_CHANGED")).isEqualTo(1);
    }

    @Test
    @DisplayName("T82 weak new password is refused and the code stays usable (PLAN §4)")
    void t82_weakPasswordKeepsCode() throws Exception {
        insertPassenger("pax82@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        String code = requestResetCode("pax82@x.com");

        resetPassword("pax82@x.com", code, "Abcde1!")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.PASSWORD_POLICY_VIOLATION.getMessage()));
        resetPassword("pax82@x.com", code, NEW_PASSWORD).andExpect(status().isOk());
    }
}
