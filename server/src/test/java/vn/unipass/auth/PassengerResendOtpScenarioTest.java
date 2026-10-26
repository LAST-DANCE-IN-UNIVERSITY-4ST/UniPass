package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 7: POST auth/register/resend-otp (T60–T62). */
class PassengerResendOtpScenarioTest extends AuthScenarioSupport {

    private static final String NAME = "Nguyễn Thị Mai";

    @Test
    @DisplayName("T60 resend after 30 s: OTP_RESEND_TOO_SOON, no new mail (UP-IAM-22)")
    void t60_resendTooSoon() throws Exception {
        register("pax60@x.com", PAX_PASSWORD, NAME).andExpect(status().isOk());
        clock.advance(Duration.ofSeconds(30));

        mvc.perform(post("/register/resend-otp", Map.of("email", "pax60@x.com")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_RESEND_TOO_SOON.getMessage()));

        assertThat(otp.sentTo("pax60@x.com")).hasSize(1);
    }

    @Test
    @DisplayName("T61 resend after 60 s: new code; old code invalid; new code works (UP-IAM-22)")
    void t61_resendReplacesCode() throws Exception {
        register("pax61@x.com", PAX_PASSWORD, NAME).andExpect(status().isOk());
        String oldCode = otp.lastTo("pax61@x.com").code();
        clock.advance(Duration.ofSeconds(60));

        mvc.perform(post("/register/resend-otp", Map.of("email", "pax61@x.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.REGISTER_OTP_SENT.getMessage()));

        String newCode = otp.lastTo("pax61@x.com").code();
        assertThat(otp.sentTo("pax61@x.com")).hasSize(2);
        verifyRegistration("pax61@x.com", oldCode, NAME)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_INVALID.getMessage()));
        verifyRegistration("pax61@x.com", newCode, NAME).andExpect(status().isOk());
    }

    @Test
    @DisplayName("T62 resend for an ACTIVE or unknown email: NO_PENDING_REGISTRATION (PLAN §4)")
    void t62_noPendingRegistration() throws Exception {
        insertPassenger("pax62@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);

        mvc.perform(post("/register/resend-otp", Map.of("email", "pax62@x.com")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.NO_PENDING_REGISTRATION.getMessage()));
        mvc.perform(post("/register/resend-otp", Map.of("email", "nobody@x.com")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.NO_PENDING_REGISTRATION.getMessage()));
    }
}
