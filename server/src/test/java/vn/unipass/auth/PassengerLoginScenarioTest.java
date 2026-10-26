package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockCookie;
import org.springframework.test.web.servlet.MvcResult;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 8: POST auth/login, passenger branch (T63–T69). */
class PassengerLoginScenarioTest extends AuthScenarioSupport {

    private static final String NAME = "Nguyễn Thị Mai";

    @Test
    @DisplayName("T63 verified passenger: otpRequired false, user PASSENGER, 30-day HttpOnly cookie, no mail (UP-IAM-02, 18, 24, 26)")
    void t63_passengerLogsInWithoutOtp() throws Exception {
        register("pax63@x.com", PAX_PASSWORD, NAME).andExpect(status().isOk());
        verifyRegistration("pax63@x.com", otp.lastTo("pax63@x.com").code(), NAME).andExpect(status().isOk());
        int mailsBefore = otp.count();

        MvcResult result = login("pax63@x.com", PAX_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.LOGIN_SUCCESS.getMessage()))
                .andExpect(jsonPath("$.data.otpRequired").value(false))
                .andExpect(jsonPath("$.data.user.userType").value("PASSENGER"))
                .andReturn();

        MockCookie cookie = (MockCookie) result.getResponse().getCookie("SESSION");
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getMaxAge()).isEqualTo(2_592_000); // UP-IAM-24
        assertThat(otp.count()).isEqualTo(mailsBefore);
    }

    @Test
    @DisplayName("T64 PENDING passenger with the right password: 403 ACCOUNT_PENDING_VERIFICATION, no tblPassenger (UP-IAM-18, Q68)")
    void t64_pendingPassenger() throws Exception {
        register("pax64@x.com", PAX_PASSWORD, NAME).andExpect(status().isOk());

        login("pax64@x.com", PAX_PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACCOUNT_PENDING_VERIFICATION.getMessage()));

        assertThat(admin().queryForObject("select count(*) from tblPassenger", Integer.class)).isZero();
    }

    @Test
    @DisplayName("T65 five wrong passwords, then the right one: 403 ACCOUNT_LOCKED (UP-IAM-12)")
    void t65_passengerLock() throws Exception {
        insertPassenger("pax65@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        times(5, () -> login("pax65@x.com", "Wrong-pass1!").andExpect(status().isUnauthorized()));

        login("pax65@x.com", PAX_PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACCOUNT_LOCKED.getMessage()));
    }

    @Test
    @DisplayName("T66 two browsers: both sessions work (UP-IAM-24, Q47)")
    void t66_manyPassengerSessions() throws Exception {
        insertPassenger("pax66@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        Cookie a = passengerLogin("pax66@x.com", PAX_PASSWORD);
        Cookie b = passengerLogin("pax66@x.com", PAX_PASSWORD);

        mvc.perform(get("/me", a)).andExpect(status().isOk());
        mvc.perform(get("/me", b)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T67 passenger session created 30 days 1 minute ago: 401 (UP-IAM-24)")
    void t67_passengerMaximumLifetime() throws Exception {
        insertPassenger("pax67@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        Cookie session = passengerLogin("pax67@x.com", PAX_PASSWORD);
        long created = clock.millis() - Duration.ofDays(30).plusMinutes(1).toMillis();
        admin().update("update tblUserSession set CREATION_TIME = ?, LAST_ACCESS_TIME = ? where SESSION_ID = ?", created,
                System.currentTimeMillis(), sessionId(session));

        mvc.perform(get("/me", session)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("T68 DISABLED passenger: wrong password 401 LOGIN_FAILED, right password 403 ACCOUNT_DISABLED (Q68, UP-IAM-26 v0.5)")
    void t68_disabledPassenger() throws Exception {
        insertPassenger("pax68@x.com", "DISABLED", clock.instant(), PAX_PASSWORD);

        login("pax68@x.com", "Wrong-pass1!")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(ErrorCode.LOGIN_FAILED.getMessage()));
        MvcResult right = login("pax68@x.com", PAX_PASSWORD)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACCOUNT_DISABLED.getMessage()))
                .andReturn();

        assertThat(right.getResponse().getCookie("SESSION")).isNull();
    }

    @Test
    @DisplayName("T69 change password in A: A keeps working, B gets 401, PASSWORD_CHANGED logged (UP-IAM-25, Q49)")
    void t69_changePasswordKeepsOnlyCurrentSession() throws Exception {
        insertPassenger("pax69@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        Cookie a = passengerLogin("pax69@x.com", PAX_PASSWORD);
        Cookie b = passengerLogin("pax69@x.com", PAX_PASSWORD);

        mvc.perform(post("/change-password", Map.of("currentPassword", PAX_PASSWORD, "newPassword", "Changed1!"), a))
                .andExpect(status().isOk());

        mvc.perform(get("/me", a)).andExpect(status().isOk());
        mvc.perform(get("/me", b)).andExpect(status().isUnauthorized());
        assertThat(systemLogCount("reason=PASSWORD_CHANGED")).isEqualTo(1);
    }
}
