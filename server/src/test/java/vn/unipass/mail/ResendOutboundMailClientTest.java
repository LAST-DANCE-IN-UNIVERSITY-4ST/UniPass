package vn.unipass.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class ResendOutboundMailClientTest {

    private static final String URL = "https://api.resend.com/emails";
    private final RestTemplate http = new RestTemplate();
    private final MockRestServiceServer mock = MockRestServiceServer.bindTo(http).build();
    private final OutboundMailClient client = new ResendOutboundMailClient(http, " re_test_only ");

    @Test
    void sendsBothBodiesToTheIntendedRecipientAndReturnsProviderId() {
        mock.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer re_test_only"))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.from").value("sender@example.test"))
                .andExpect(jsonPath("$.to.length()").value(1))
                .andExpect(jsonPath("$.to[0]").value("passenger@example.test"))
                .andExpect(jsonPath("$.subject").value("Mã xác minh"))
                .andExpect(jsonPath("$.html").value("<strong>123456</strong>"))
                .andExpect(jsonPath("$.text").value("123456"))
                .andRespond(withSuccess("{\"id\":\"receipt-1\"}", MediaType.APPLICATION_JSON));
        assertThat(send()).isEqualTo("receipt-1");
        mock.verify();
    }

    @Test
    void rejectsUnacknowledgedMail() {
        mock.expect(requestTo(URL)).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(this::send).isInstanceOf(MailSendException.class);
        mock.verify();
    }

    @Test
    void sanitizesProviderErrorsBeforeTheyReachLogsOrTheNotificationRetryTable() {
        mock.expect(requestTo(URL)).andRespond(withBadRequest().body("passenger@example.test 123456 re_test_only"));
        assertThatThrownBy(this::send).isInstanceOf(MailSendException.class)
                .hasMessageContaining("HTTP 400")
                .hasMessageNotContainingAny("passenger@example.test", "123456", "re_test_only")
                .hasNoCause();
        mock.verify();
    }

    @Test
    void selectsSmtpByDefaultAndResendWithEitherKeySetting() {
        var context = new ApplicationContextRunner()
                .withUserConfiguration(SmtpOutboundMailClient.class, ResendOutboundMailClient.class)
                .withBean(JavaMailSender.class, JavaMailSenderImpl::new);
        context.run(c -> assertThat(c.getBean(OutboundMailClient.class)).isInstanceOf(SmtpOutboundMailClient.class));
        var cloud = context.withPropertyValues("unipass.mail.transport=resend_api");
        cloud.withPropertyValues("RESEND_API_KEY=re_test_only", "MAIL_PASSWORD=")
                .run(c -> assertThat(c.getBean(OutboundMailClient.class)).isInstanceOf(ResendOutboundMailClient.class));
        cloud.withPropertyValues("RESEND_API_KEY=", "MAIL_PASSWORD=re_legacy_test_only")
                .run(c -> assertThat(c.getBean(OutboundMailClient.class)).isInstanceOf(ResendOutboundMailClient.class));
        assertThatThrownBy(() -> new ResendOutboundMailClient(" ", "")).isInstanceOf(IllegalStateException.class);
    }

    private String send() {
        return client.send("sender@example.test", "passenger@example.test", "Mã xác minh", "<strong>123456</strong>", "123456");
    }
}
