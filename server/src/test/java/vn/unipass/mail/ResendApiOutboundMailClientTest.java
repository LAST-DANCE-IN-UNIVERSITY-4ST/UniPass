package vn.unipass.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.MailProperties;

class ResendApiOutboundMailClientTest {

    @Test
    @DisplayName("posts JSON to Resend and returns the message id")
    void sendsViaHttpsApi() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        MailProperties properties = new MailProperties("resend_api", "https://api.resend.test/emails", "re_test_key");
        ResendApiOutboundMailClient client = new ResendApiOutboundMailClient(restTemplate, properties);
        client.logAndValidate();

        server.expect(MockRestRequestMatchers.requestTo("https://api.resend.test/emails"))
                .andExpect(MockRestRequestMatchers.method(HttpMethod.POST))
                .andExpect(MockRestRequestMatchers.header("Authorization", "Bearer re_test_key"))
                .andExpect(MockRestRequestMatchers.content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(MockRestRequestMatchers.jsonPath("$.from").value("onboarding@resend.dev"))
                .andExpect(MockRestRequestMatchers.jsonPath("$.to[0]").value("user@example.com"))
                .andExpect(MockRestRequestMatchers.jsonPath("$.subject").value("Hello"))
                .andExpect(MockRestRequestMatchers.jsonPath("$.html").value("<p>Hi</p>"))
                .andExpect(MockRestRequestMatchers.jsonPath("$.text").value("Hi"))
                .andRespond(MockRestResponseCreators.withSuccess("{\"id\":\"msg_abc\"}", MediaType.APPLICATION_JSON));

        String id = client.send(new OutboundMailMessage(
                "onboarding@resend.dev", "user@example.com", "Hello", "Hi", "<p>Hi</p>"));

        assertThat(id).isEqualTo("msg_abc");
        server.verify();
    }

    @Test
    @DisplayName("plain text mail omits html field in the JSON body")
    void plainTextOnly() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        MailProperties properties = new MailProperties("resend_api", "https://api.resend.test/emails", "re_test_key");
        ResendApiOutboundMailClient client = new ResendApiOutboundMailClient(restTemplate, properties);

        server.expect(MockRestRequestMatchers.requestTo("https://api.resend.test/emails"))
                .andExpect(MockRestRequestMatchers.jsonPath("$.text").value("Body"))
                .andExpect(MockRestRequestMatchers.jsonPath("$.html").doesNotExist())
                .andRespond(MockRestResponseCreators.withSuccess("{\"id\":\"msg_plain\"}", MediaType.APPLICATION_JSON));

        client.send(new OutboundMailMessage("from@test", "to@test", "Subj", "Body", null));
        server.verify();
    }

    @Test
    @DisplayName("HTTP errors become MailSendException")
    void mapsHttpErrors() {
        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        MailProperties properties = new MailProperties("resend_api", "https://api.resend.test/emails", "re_test_key");
        ResendApiOutboundMailClient client = new ResendApiOutboundMailClient(restTemplate, properties);

        server.expect(MockRestRequestMatchers.requestTo("https://api.resend.test/emails"))
                .andRespond(MockRestResponseCreators.withBadRequest());

        assertThatThrownBy(() -> client.send(new OutboundMailMessage("from@test", "to@test", "Subj", "Body", null)))
                .isInstanceOf(MailSendException.class);
        server.verify();
    }
}