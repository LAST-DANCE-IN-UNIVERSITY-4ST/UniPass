package vn.unipass.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.AuthProperties;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.security.MailOtpSender;
import vn.unipass.service.impl.EmailNotificationSender;

class DemoMailSinkTest {
    private static final String INBOX = "demo@example.test";
    private static final String ACCOUNT = "rider@example.test";
    private static final String FROM = "onboarding@resend.dev";

    @Test
    void primaryBeanRoutesBothTransportsAndDefaultsToNormalDelivery() {
        var context = new ApplicationContextRunner()
                .withUserConfiguration(DemoMailSink.class, SmtpOutboundMailClient.class, ResendOutboundMailClient.class)
                .withBean(JavaMailSender.class, JavaMailSenderImpl::new);
        context.run(c -> assertThat(c.getBean(DemoMailSink.class).active()).isFalse());
        var demo = context.withPropertyValues("unipass.mail.demo-sink-to=" + INBOX);
        demo.run(c -> assertThat(c.getBean(OutboundMailClient.class)).isInstanceOf(DemoMailSink.class));
        demo.withPropertyValues("unipass.mail.transport=resend_api", "RESEND_API_KEY=re_test_only")
                .run(c -> assertThat(((DemoMailSink) c.getBean(OutboundMailClient.class)).active()).isTrue());
    }

    @ParameterizedTest
    @EnumSource(OtpPurpose.class)
    void onlyTheSharedInboxReceivesEachOtp(OtpPurpose purpose) {
        var http = new RestTemplate();
        var server = MockRestServiceServer.bindTo(http).build();
        var route = new DemoMailSink(new ResendOutboundMailClient(http, "re_test_only"), " " + INBOX + " ");
        AuthProperties properties = mock(AuthProperties.class);
        when(properties.mailFrom()).thenReturn(FROM);
        when(properties.otpTtl()).thenReturn(Duration.ofMinutes(3));
        server.expect(requestTo("https://api.resend.com/emails"))
                .andExpect(jsonPath("$.to.length()").value(1))
                .andExpect(jsonPath("$.to[0]").value(INBOX))
                .andExpect(jsonPath("$.cc").doesNotExist())
                .andExpect(jsonPath("$.bcc").doesNotExist())
                .andExpect(jsonPath("$.subject").value(org.hamcrest.Matchers.containsString(ACCOUNT)))
                .andExpect(jsonPath("$.text").value(org.hamcrest.Matchers.containsString("123456")))
                .andExpect(jsonPath("$.html").value(org.hamcrest.Matchers.containsString("123456")))
                .andRespond(withSuccess("{\"id\":\"otp-test\"}", MediaType.APPLICATION_JSON));
        new MailOtpSender(route, properties).send(ACCOUNT, "123456", purpose);
        server.verify();
    }

    @Test
    void notificationIsSentOnceAndKeepsItsProviderReference() {
        var transport = mock(OutboundMailClient.class);
        var route = new DemoMailSink(transport, INBOX);
        AuthProperties properties = mock(AuthProperties.class);
        when(properties.mailFrom()).thenReturn(FROM);
        when(transport.send(eq(FROM), eq(INBOX), any(), any(), any())).thenReturn("receipt-1");
        String reference = new EmailNotificationSender(route, properties)
                .sendHtml(ACCOUNT, "Nạp ví thành công", "<b>10.000</b>", "10.000");
        assertThat(reference).isEqualTo("receipt-1");
        verify(transport).send(FROM, INBOX, "[Demo · " + ACCOUNT + "] Nạp ví thành công", "<b>10.000</b>", "10.000");
        verifyNoMoreInteractions(transport);
    }

    @Test
    void blankConfigPreservesTheRecipientAndSubject() {
        var transport = mock(OutboundMailClient.class);
        new DemoMailSink(transport, " ").send(FROM, ACCOUNT, "subject", "html", "body");
        verify(transport).send(FROM, ACCOUNT, "subject", "html", "body");
        verifyNoMoreInteractions(transport);
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid", "first@example.test,second@example.test", "a@example.test\r\nBcc: b@example.test"})
    void invalidOrMultipleDestinationsCannotSendMail(String target) {
        assertThatThrownBy(() -> new DemoMailSink(mock(OutboundMailClient.class), target))
                .isInstanceOf(IllegalArgumentException.class).hasMessageNotContaining(target);
    }
}
