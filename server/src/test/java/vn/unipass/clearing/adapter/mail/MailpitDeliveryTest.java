package vn.unipass.clearing.adapter.mail;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import vn.unipass.clearing.application.port.OtpSender.OtpMessage;
import vn.unipass.clearing.config.OtpProperties;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.OtpPurpose;

/**
 * Case T51 of .vibe/UNI-13/TEST.md: real SMTP to Mailpit (docker compose up -d mailpit) with the same auth and STARTTLS
 * settings as application.properties, then read back through Mailpit's REST API on port 8025.
 */
class MailpitDeliveryTest {

    private static final String MAILPIT = "http://localhost:8025";
    private static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();
    private RoutingOtpSender sender;

    @BeforeEach
    void connect() throws Exception {
        JavaMailSenderImpl smtp = new JavaMailSenderImpl();
        smtp.setHost("localhost");
        smtp.setPort(1025);
        smtp.setUsername("unipass");
        smtp.setPassword("unipass");
        Properties props = smtp.getJavaMailProperties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        OtpProperties properties = new OtpProperties(KEY, "dev-box@unipass.test", "noreply@unipass.test");
        sender = new RoutingOtpSender(new MailOtpSender(smtp, properties), new MailSmsOtpSender(smtp, properties));
        http.send(HttpRequest.newBuilder(URI.create(MAILPIT + "/api/v1/messages")).DELETE().build(),
                HttpResponse.BodyHandlers.discarding());
    }

    @Test
    @DisplayName("T51 EMAIL_OTP and SMS_OTP both arrive in Mailpit, addressed to the dev mailbox, with the code")
    void t51_codesArriveInMailpit() throws Exception {
        Instant expires = Instant.parse("2026-10-20T01:03:00Z");

        sender.send(new OtpMessage(FactorType.EMAIL_OTP, "clearing.approver.fmc@unipass.test", "000123",
                OtpPurpose.LOGIN, expires));
        sender.send(new OtpMessage(FactorType.SMS_OTP, "+84912345678", "000456", OtpPurpose.REGISTER, expires));

        JsonNode messages = get("/api/v1/messages").path("messages");
        assertThat(messages).hasSize(2);
        JsonNode email = find(messages, "[EMAIL]");
        JsonNode sms = find(messages, "[SMS]");
        assertThat(email.path("To").get(0).path("Address").asText()).isEqualTo("dev-box@unipass.test"); // Q-A28
        assertThat(email.path("Subject").asText()).contains("clearing.approver.fmc@unipass.test");
        assertThat(text(email)).contains("000123");
        assertThat(sms.path("Subject").asText()).isEqualTo("[SMS] +84912345678"); // Q-A33
        assertThat(text(sms)).isEqualTo("UniPass: ma OTP dang ky la 000456, het han luc 08:03");
    }

    private JsonNode find(JsonNode messages, String subjectPrefix) {
        for (JsonNode m : messages) {
            if (m.path("Subject").asText().startsWith(subjectPrefix)) {
                return m;
            }
        }
        throw new AssertionError("no message starting with " + subjectPrefix);
    }

    private String text(JsonNode message) throws IOException, InterruptedException {
        return get("/api/v1/message/" + message.path("ID").asText()).path("Text").asText().strip();
    }

    private JsonNode get(String path) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create(MAILPIT + path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        return json.readTree(response.body());
    }
}
