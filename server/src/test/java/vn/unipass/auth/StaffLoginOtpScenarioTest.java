package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockCookie;
import org.springframework.test.web.servlet.MvcResult;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 2: POST auth/login/verify-otp and auth/login/resend-otp (T24–T33). */
class StaffLoginOtpScenarioTest extends AuthScenarioSupport {

    @Test
    @DisplayName("T24 right code at +2m59s: session cookie without Max-Age, PRINCIPAL_NAME = id, idle 1800 s (UP-IAM-14, 21, 23)")
    void t24_rightCodeCreatesStaffSession() throws Exception {
        String email = seedEmail(FMC_004);
        login(email, seedPassword()).andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(2).plusSeconds(59));

        MvcResult result = verifyLoginOtp(email, otp.lastTo(email).code())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.LOGIN_SUCCESS.getMessage()))
                .andExpect(jsonPath("$.data.mustChangePassword").value(false))
                .andReturn();

        MockCookie cookie = (MockCookie) result.getResponse().getCookie("SESSION");
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("Lax");
        assertThat(cookie.getMaxAge()).isEqualTo(-1);
        assertThat(cookie.getExpires()).isNull();
        Map<String, Object> session = admin().queryForMap("select * from tblUserSession where SESSION_ID = ?",
                sessionId(new Cookie("SESSION", cookie.getValue())));
        assertThat(session.get("principal_name")).isEqualTo(accountId(email).toString());
        assertThat(session.get("max_inactive_interval")).isEqualTo(1800); // UP-IAM-23 (2)
        assertThat(factor(email).get("isverified")).isEqualTo(true);
        assertThat(failedLoginCount(email)).isZero();
    }

    @Test
    @DisplayName("T25 right code at +3m01s: OTP_EXPIRED, no session (UP-IAM-13, UP-IAM-21)")
    void t25_expiredCode() throws Exception {
        String email = seedEmail(FMC_004);
        login(email, seedPassword()).andExpect(status().isOk());
        clock.advance(Duration.ofMinutes(3).plusSeconds(1));

        MvcResult result = verifyLoginOtp(email, otp.lastTo(email).code())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_EXPIRED.getMessage()))
                .andReturn();

        assertThat(result.getResponse().getCookie("SESSION")).isNull();
    }

    @Test
    @DisplayName("T26 five wrong codes delete the code and lock the account; the right code is refused (UP-IAM-12)")
    void t26_fiveWrongCodesLock() throws Exception {
        String email = seedEmail(FMC_004);
        login(email, seedPassword()).andExpect(status().isOk());
        String code = otp.lastTo(email).code();
        Instant t = clock.instant();
        times(5, () -> verifyLoginOtp(email, wrongCode(code)));

        verifyLoginOtp(email, code)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACCOUNT_LOCKED.getMessage()));

        assertThat(factor(email).get("otphash")).isNull();
        assertThat(((Timestamp) account(email).get("lockeduntil")).toInstant())
                .isEqualTo(t.plus(Duration.ofMinutes(15))); // UP-IAM-12
    }

    @Test
    @DisplayName("T27 four wrong passwords, right password, one wrong code: locked (UP-IAM-12)")
    void t27_passwordAndCodeFailuresCountTogether() throws Exception {
        String email = seedEmail(FMC_004);
        times(4, () -> login(email, "Wrong-pass1!").andExpect(status().isUnauthorized()));
        login(email, seedPassword()).andExpect(status().isOk());
        verifyLoginOtp(email, wrongCode(otp.lastTo(email).code())).andExpect(status().isBadRequest());
        clock.advance(Duration.ofSeconds(61));

        login(email, seedPassword())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.ACCOUNT_LOCKED.getMessage()));
    }

    @Test
    @DisplayName("T28 resend after 60 s: new code mailed, old code invalid, new code works (UP-IAM-22)")
    void t28_resendReplacesCode() throws Exception {
        String email = seedEmail(FMC_004);
        login(email, seedPassword()).andExpect(status().isOk());
        String oldCode = otp.lastTo(email).code();
        clock.advance(Duration.ofSeconds(60));

        mvc.perform(post("/login/resend-otp", Map.of("email", email))).andExpect(status().isOk());

        assertThat(otp.sentTo(email)).hasSize(2);
        String newCode = otp.lastTo(email).code();
        verifyLoginOtp(email, oldCode)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_INVALID.getMessage()));
        verifyLoginOtp(email, newCode).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T29 resend after 30 s: 200 OTP_RESENT_IF_PENDING, no new mail, old code still works (UP-IAM-22, Q64b)")
    void t29_resendTooSoonIsSilent() throws Exception {
        String email = seedEmail(FMC_004);
        login(email, seedPassword()).andExpect(status().isOk());
        String code = otp.lastTo(email).code();
        clock.advance(Duration.ofSeconds(30));

        mvc.perform(post("/login/resend-otp", Map.of("email", email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.OTP_RESENT_IF_PENDING.getMessage()));

        assertThat(otp.sentTo(email)).hasSize(1);
        verifyLoginOtp(email, code).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T30 resend without a pending code, or for an unknown email: same 200, no mail (Q64b)")
    void t30_resendWithoutPendingCode() throws Exception {
        String noPending = mvc.perform(post("/login/resend-otp", Map.of("email", seedEmail(FMC_006))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String unknown = mvc.perform(post("/login/resend-otp", Map.of("email", "nobody@x.com")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(unknown).isEqualTo(noPending);
        assertThat(otp.count()).isZero();
    }

    @Test
    @DisplayName("T31 at most 5 sends in 15 minutes: the resend at +300 s sends no sixth mail (UP-IAM-22)")
    void t31_sendLimitPerWindow() throws Exception {
        String email = seedEmail(FMC_004);
        login(email, seedPassword()).andExpect(status().isOk());
        times(5, () -> {
            clock.advance(Duration.ofSeconds(60));
            mvc.perform(post("/login/resend-otp", Map.of("email", email)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value(ResponseMessage.OTP_RESENT_IF_PENDING.getMessage()));
        });

        assertThat(otp.sentTo(email)).hasSize(5);
    }

    @Test
    @DisplayName("T32 verify without step 1: OTP_NOT_AVAILABLE (UP-IAM-21)")
    void t32_noCodeWithoutStepOne() throws Exception {
        verifyLoginOtp(seedEmail(FMC_006), "123456")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_NOT_AVAILABLE.getMessage()));
    }

    @Test
    @DisplayName("T33 a second login deletes the first session and logs NEW_LOGIN (UP-IAM-23 (4), UP-IAM-25)")
    void t33_newLoginReplacesOldSession() throws Exception {
        String email = seedEmail(FMC_004);
        Cookie first = staffSession(FMC_004);

        Cookie second = staffSession(FMC_004);

        List<String> sessions = admin().queryForList("select SESSION_ID from tblUserSession where PRINCIPAL_NAME = ?",
                String.class, accountId(email).toString());
        assertThat(sessions).containsExactly(sessionId(second));
        assertThat(sessions).doesNotContain(sessionId(first));
        assertThat(systemLogCount("reason=NEW_LOGIN")).isEqualTo(1);
    }
}
