package vn.unipass.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/** SMTP transport (Mailpit locally, or any host that allows outbound SMTP). */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "unipass.mail.transport", havingValue = "smtp", matchIfMissing = true)
public class JavaMailOutboundMailClient implements OutboundMailClient {

    private final JavaMailSender mailSender;

    @Override
    public String send(OutboundMailMessage message) {
        MimeMessage mime = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(mime, message.hasHtml(), StandardCharsets.UTF_8.name());
            helper.setFrom(message.from());
            helper.setTo(message.to());
            helper.setSubject(message.subject());
            if (message.hasHtml()) {
                helper.setText(message.textBody(), message.htmlBody());
            } else {
                helper.setText(message.textBody(), false);
            }
            mailSender.send(mime);
            return mime.getMessageID();
        } catch (MessagingException e) {
            throw new MailPreparationException("Cannot build the mail to " + message.to(), e);
        } catch (MailSendException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new MailSendException("SMTP send failed for " + message.to(), e);
        }
    }
}