package vn.unipass.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.exception.ErrorCode;
import vn.unipass.exception.GlobalExceptionHandler;
import vn.unipass.service.AuthService;
import vn.unipass.service.SystemLogService;

class AuthDemoRegistrationTest {

    private static final String OWNER = "owner@example.test";
    private static final String OTHER = "passenger@example.test";
    private static final String REGISTER = "/auth/register";
    private static final String RESEND = REGISTER + "/resend-otp";
    private final AuthService service = mock(AuthService.class);

    private MockMvc controller(String demoEmail) {
        return MockMvcBuilders.standaloneSetup(new AuthController(service, demoEmail))
                .setControllerAdvice(new GlobalExceptionHandler(mock(SystemLogService.class)))
                .build();
    }

    private ResultActions submit(MockMvc mvc, String path, String email) throws Exception {
        String body = REGISTER.equals(path)
                ? """
                  {"fullName":"Test Passenger","email":"%s","password":"Abcdef1!"}
                  """
                : """
                  {"email":"%s"}
                  """;
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body.formatted(email)));
    }

    @Test
    void rejectsOtherRecipientsBeforeRegistrationOrResendWithoutDisclosingOwner() throws Exception {
        MockMvc mvc = controller(OWNER);
        for (String path : new String[]{REGISTER, RESEND}) {
            submit(mvc, path, OTHER)
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.code").value(422))
                    .andExpect(jsonPath("$.message").value(ErrorCode.DEMO_REGISTRATION_EMAIL_ONLY.getMessage()))
                    .andExpect(content().string(not(containsString(OWNER))));
        }
        verifyNoInteractions(service);
    }

    @Test
    void acceptsOwnerRegardlessOfCaseAndSurroundingSpaces() throws Exception {
        assertAllowed(controller(OWNER), "  OwnEr@Example.Test  ");
    }

    @Test
    void blankSettingDoesNotRestrictRegistrationOrResend() throws Exception {
        assertAllowed(controller("  "), OTHER);
    }

    private void assertAllowed(MockMvc mvc, String email) throws Exception {
        for (String path : new String[]{REGISTER, RESEND}) {
            submit(mvc, path, email)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.message").value(ResponseMessage.REGISTER_OTP_SENT.getMessage()));
        }
        verify(service).register(any());
        verify(service).resendRegistrationOtp(any());
    }

    @Test
    void reportsServiceUnavailableForRegistrationDeliveryFailureWithoutProviderDetails() throws Exception {
        MockMvc mvc = controller(OWNER);
        doThrow(new MailSendException("Provider rejected " + OWNER)).when(service).register(any());
        doThrow(new MailSendException("Provider rejected " + OWNER)).when(service).resendRegistrationOtp(any());
        for (String path : new String[]{REGISTER, RESEND}) {
            submit(mvc, path, OWNER)
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.code").value(503))
                    .andExpect(jsonPath("$.message").value(ErrorCode.OTP_DELIVERY_UNAVAILABLE.getMessage()))
                    .andExpect(content().string(not(containsString(OWNER))));
        }
    }

    @Test
    void deliveryFailurePreservesNeutralForgotPasswordAndLoginResendReplies() throws Exception {
        MockMvc mvc = controller(OWNER);
        doThrow(new MailSendException("Provider rejected " + OTHER)).when(service).requestPasswordReset(any());
        doThrow(new MailSendException("Provider rejected " + OTHER)).when(service).resendLoginOtp(any());
        submit(mvc, "/auth/forgot-password", OTHER)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value(ResponseMessage.RESET_OTP_SENT_IF_EXISTS.getMessage()));
        submit(mvc, "/auth/login/resend-otp", OTHER)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value(ResponseMessage.OTP_RESENT_IF_PENDING.getMessage()));
        verify(service).requestPasswordReset(any());
        verify(service).resendLoginOtp(any());
    }
}
