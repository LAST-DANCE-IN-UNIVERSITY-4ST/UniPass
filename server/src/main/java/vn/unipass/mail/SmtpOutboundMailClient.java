package vn.unipass.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import vn.unipass.security.MailHtml;

@Component
@Qualifier("mailTransport")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "unipass.mail.transport", havingValue = "smtp", matchIfMissing = true)
public class SmtpOutboundMailClient implements OutboundMailClient {

    private final JavaMailSender sender;

    @Override
    public String send(String from, String to, String subject, String html, String text) {
        MimeMessage message = MailHtml.buildMessage(sender, from, to, subject, html, text);
        sender.send(message);
        try {
            return message.getMessageID();
        } catch (MessagingException e) {
            throw new MailPreparationException("Cannot read the mail message id", e);
        }
    }
}
