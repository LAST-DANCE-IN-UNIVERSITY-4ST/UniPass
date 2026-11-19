package vn.unipass.mail;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.annotation.PostConstruct;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import vn.unipass.config.MailProperties;

/**
 * Resend HTTP API (port 443). Works on Render free tier where outbound SMTP is blocked.
 * API: https://resend.com/docs/api-reference/emails/send-email
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "unipass.mail.transport", havingValue = "resend_api")
public class ResendApiOutboundMailClient implements OutboundMailClient {

    private final RestTemplate resendMailRestTemplate;
    private final MailProperties mailProperties;

    @PostConstruct
    void logAndValidate() {
        String key = mailProperties.resendApiKey();
        if (key == null || key.isBlank()) {
            throw new IllegalStateException(
                    "MAIL_TRANSPORT=resend_api requires MAIL_PASSWORD (Resend API key re_...)");
        }
        log.warn(
                "[ResendApiOutboundMailClient] Outbound mail uses Resend HTTPS API at {} (SMTP ports not used).",
                mailProperties.resendApiUrl());
    }

    @Override
    public String send(OutboundMailMessage message) {
        ResendEmailRequest body = ResendEmailRequest.from(message);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(mailProperties.resendApiKey().strip());
        try {
            ResponseEntity<ResendSendResponse> response = resendMailRestTemplate.postForEntity(
                    mailProperties.resendApiUrl(), new HttpEntity<>(body, headers), ResendSendResponse.class);
            ResendSendResponse sent = response.getBody();
            if (sent == null || sent.id() == null || sent.id().isBlank()) {
                throw new MailSendException("Resend returned an empty message id for " + message.to());
            }
            return sent.id();
        } catch (RestClientResponseException ex) {
            throw new MailSendException(
                    "Resend API rejected mail to " + message.to() + ": HTTP " + ex.getStatusCode().value(), ex);
        } catch (RestClientException ex) {
            throw new MailSendException("Resend API call failed for " + message.to() + ": " + ex.getMessage(), ex);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ResendSendResponse(String id) {}

    record ResendEmailRequest(String from, List<String> to, String subject, String html, String text) {

        static ResendEmailRequest from(OutboundMailMessage message) {
            if (message.hasHtml()) {
                return new ResendEmailRequest(
                        message.from(), List.of(message.to()), message.subject(), message.htmlBody(), message.textBody());
            }
            return new ResendEmailRequest(message.from(), List.of(message.to()), message.subject(), null, message.textBody());
        }
    }
}