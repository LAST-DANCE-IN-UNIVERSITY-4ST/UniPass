package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockCookie;
import org.springframework.test.web.servlet.MvcResult;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 6: POST auth/register/verify-otp (T56–T59). */
class PassengerVerifyScenarioTest extends AuthScenarioSupport {

    private static final String NAME = "Nguyễn Thị Mai";

    @Test
    @DisplayName("T56 right code: ACTIVE, PASSENGER role by SYSTEM, tblPassenger EMAIL_OTP/vi, 30-day session at once (UP-IAM-18, 24, Q44, Q48, Q70)")
    void t56_verifyActivatesAndLogsIn() throws Exception {
        register("pax1@x.com", PAX_PASSWORD, NAME).andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(1));

        MvcResult result = verifyRegistration("pax1@x.com", otp.lastTo("pax1@x.com").code(), NAME)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.REGISTER_VERIFIED.getMessage()))
                .andReturn();

        UUID id = accountId("pax1@x.com");
        MockCookie cookie = (MockCookie) result.getResponse().getCookie("SESSION");
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getMaxAge()).isEqualTo(2_592_000); // UP-IAM-24: 30 days
        assertThat(account("pax1@x.com").get("status")).isEqualTo("ACTIVE");
        assertThat(factor("pax1@x.com").get("isverified")).isEqualTo(true);
        Map<String, Object> role = admin().queryForMap("select r.RoleCode, ur.GrantedBy from tblUserRole ur "
                + "join tblRole r on r.RoleId = ur.RoleId where ur.UserAccountId = ?", id);
        assertThat(role.get("rolecode")).isEqualTo("PASSENGER");
        assertThat(role.get("grantedby")).isEqualTo(SYSTEM_ID);
        Map<String, Object> passenger = admin().queryForMap("select * from tblPassenger where UserAccountId = ?", id);
        assertThat(passenger.get("fullname")).isEqualTo(NAME);
        assertThat(passenger.get("email")).isEqualTo("pax1@x.com");
        assertThat(passenger.get("verificationlevel")).isEqualTo("EMAIL_OTP");
        assertThat(passenger.get("status")).isEqualTo("ACTIVE");
        assertThat(passenger.get("preferredlanguage")).isEqualTo("vi");
        assertThat(passenger.get("createdby")).isEqualTo(id);
        Cookie session = new Cookie("SESSION", cookie.getValue());
        assertThat(admin().queryForObject("select MAX_INACTIVE_INTERVAL from tblUserSession where SESSION_ID = ?",
                Integer.class, sessionId(session))).isEqualTo(2_592_000);
        mvc.perform(get("/me", session)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T57 five wrong codes cancel the code; FailedLoginCount stays 0; no tblPassenger (UP-IAM-18, 01 §4.5)")
    void t57_fiveWrongCodes() throws Exception {
        register("pax57@x.com", PAX_PASSWORD, NAME).andExpect(status().isOk());
        String code = otp.lastTo("pax57@x.com").code();
        times(5, () -> verifyRegistration("pax57@x.com", wrongCode(code), NAME).andExpect(status().isBadRequest()));

        verifyRegistration("pax57@x.com", code, NAME)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_NOT_AVAILABLE.getMessage()));

        assertThat(failedLoginCount("pax57@x.com")).isZero();
        assertThat(admin().queryForObject("select count(*) from tblPassenger", Integer.class)).isZero();
    }

    @Test
    @DisplayName("T58 right code at +3m01s: OTP_EXPIRED, still PENDING (UP-IAM-18, 13)")
    void t58_expiredCode() throws Exception {
        register("pax58@x.com", PAX_PASSWORD, NAME).andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(3).plusSeconds(1));

        verifyRegistration("pax58@x.com", otp.lastTo("pax58@x.com").code(), NAME)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_EXPIRED.getMessage()));

        assertThat(account("pax58@x.com").get("status")).isEqualTo("PENDING");
    }

    @Test
    @DisplayName("T59 verify for an email without a PENDING account: NO_PENDING_REGISTRATION (PLAN §4)")
    void t59_noPendingRegistration() throws Exception {
        verifyRegistration("nobody@x.com", "123456", NAME)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.NO_PENDING_REGISTRATION.getMessage()));
    }
}
