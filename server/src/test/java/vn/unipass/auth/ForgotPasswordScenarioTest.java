package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.exception.ErrorCode;

/** UNI-13 TEST.md slice 9: POST auth/forgot-password, shared by staff and passengers (T70–T74). */
class ForgotPasswordScenarioTest extends AuthScenarioSupport {

    private MvcResult forgot(String email) throws Exception {
        return mvc.perform(post("/forgot-password", Map.of("email", email))).andReturn();
    }

    @Test
    @DisplayName("T70 ACTIVE passenger: 200 RESET_OTP_SENT_IF_EXISTS and a RESET_PASSWORD code (UP-IAM-13)")
    void t70_resetCodeSent() throws Exception {
        insertPassenger("pax70@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);

        mvc.perform(post("/forgot-password", Map.of("email", "pax70@x.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(ResponseMessage.RESET_OTP_SENT_IF_EXISTS.getMessage()));

        assertThat(otp.lastTo("pax70@x.com").purpose()).isEqualTo(OtpPurpose.RESET_PASSWORD);
    }

    @Test
    @DisplayName("T71 unknown email: same status and body as T70, no mail (UP-IAM-13)")
    void t71_unknownEmailSameAnswer() throws Exception {
        insertPassenger("pax71@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        MvcResult known = forgot("pax71@x.com");

        MvcResult unknown = forgot("nobody@x.com");

        assertThat(unknown.getResponse().getStatus()).isEqualTo(known.getResponse().getStatus());
        assertThat(unknown.getResponse().getContentAsString()).isEqualTo(known.getResponse().getContentAsString());
        assertThat(otp.sentTo("nobody@x.com")).isEmpty();
    }

    @Test
    @DisplayName("T72 sixth request in 15 minutes: same answer, no sixth mail, refusal logged (UP-IAM-22, Q66)")
    void t72_sendLimitIsSilent() throws Exception {
        insertPassenger("pax72@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        MvcResult first = forgot("pax72@x.com");
        times(4, () -> {
            clock.advance(Duration.ofSeconds(60));
            forgot("pax72@x.com");
        });
        clock.advance(Duration.ofSeconds(60));

        MvcResult sixth = forgot("pax72@x.com");

        assertThat(sixth.getResponse().getStatus()).isEqualTo(first.getResponse().getStatus());
        assertThat(sixth.getResponse().getContentAsString()).isEqualTo(first.getResponse().getContentAsString());
        assertThat(otp.sentTo("pax72@x.com")).hasSize(5);
        assertThat(systemLogCount("OTP send refused: SEND_LIMIT_EXCEEDED")).isEqualTo(1);
    }

    @Test
    @DisplayName("T73 forgot password replaces a pending LOGIN code; the old code is refused at login (UP-IAM-13, Q54)")
    void t73_resetCodeReplacesLoginCode() throws Exception {
        String email = seedEmail(FMC_004);
        login(email, seedPassword()).andExpect(status().isOk());
        String loginCode = otp.lastTo(email).code();
        clock.advance(Duration.ofSeconds(60));
        forgot(email);

        verifyLoginOtp(email, loginCode)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.OTP_NOT_AVAILABLE.getMessage()));
    }

    @Test
    @DisplayName("T74 staff use the same endpoint and get a RESET_PASSWORD code; 'system' gets the same body and no mail (UP-IAM-13, 26 v0.5)")
    void t74_sharedEndpoint() throws Exception {
        String staffEmail = seedEmail(FMC_004);
        insertPassenger("pax74@x.com", "ACTIVE", clock.instant(), PAX_PASSWORD);
        String passengerBody = forgot("pax74@x.com").getResponse().getContentAsString();

        String staffBody = forgot(staffEmail).getResponse().getContentAsString();
        String systemBody = forgot("system").getResponse().getContentAsString();

        assertThat(staffBody).isEqualTo(passengerBody);
        assertThat(systemBody).isEqualTo(passengerBody);
        assertThat(otp.lastTo(staffEmail).purpose()).isEqualTo(OtpPurpose.RESET_PASSWORD);
        assertThat(otp.sentTo("system")).isEmpty();
    }
}
