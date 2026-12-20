package vn.unipass.mail;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

/** Resend over HTTPS. The key and OTP may only be sent to the Resend API. */
@Component
@Qualifier("mailTransport")
@ConditionalOnProperty(name = "unipass.mail.transport", havingValue = "resend_api")
public class ResendOutboundMailClient implements OutboundMailClient {

    private static final String ENDPOINT = "https://api.resend.com/emails";
    private final RestTemplate client;
    private final String key;

    @Autowired
    public ResendOutboundMailClient(@Value("${RESEND_API_KEY:}") String apiKey, @Value("${MAIL_PASSWORD:}") String legacyKey) {
        this(createClient(), apiKey.isBlank() ? legacyKey : apiKey);
    }

    ResendOutboundMailClient(RestTemplate client, String apiKey) {
        this.client = client;
        this.key = apiKey.strip();
        if (key.isEmpty()) {
            throw new IllegalStateException("MAIL_TRANSPORT=resend_api requires RESEND_API_KEY or MAIL_PASSWORD");
        }
    }

    private static RestTemplate createClient() {
        var settings = ClientHttpRequestFactorySettings.defaults()
                .withConnectTimeout(Duration.ofSeconds(5))
                .withReadTimeout(Duration.ofSeconds(10))
                .withRedirects(ClientHttpRequestFactorySettings.Redirects.DONT_FOLLOW);
        return new RestTemplate(ClientHttpRequestFactoryBuilder.jdk().build(settings));
    }

    @Override
    public String send(String from, String to, String subject, String html, String text) {
        var headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(key);
        var request = new HttpEntity<>(new Email(from, List.of(to), subject, html, text), headers);
        try {
            ResponseEntity<Receipt> result = client.postForEntity(ENDPOINT, request, Receipt.class);
            Receipt receipt = result.getBody();
            if (!result.getStatusCode().is2xxSuccessful() || receipt == null || receipt.id() == null || receipt.id().isBlank()) {
                throw new MailSendException("Resend did not acknowledge the email");
            }
            return receipt.id();
        } catch (RestClientResponseException e) {
            // Notification retries persist exception messages. Never retain the provider response or a recipient.
            throw new MailSendException("Resend rejected the email (HTTP " + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            throw new MailSendException("Could not send the email via Resend");
        }
    }

    private record Email(String from, List<String> to, String subject, String html, String text) {
        @Override
        public String toString() {
            return "Email[redacted]";
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Receipt(String id) {}
}
