package vn.unipass.service.impl;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import vn.unipass.config.AuthProperties;
import vn.unipass.util.MailDemoSink;

/**
 * Sends one notification as a plain-text email through JavaMailSender; in dev the SMTP host is Mailpit.
 * Source: .vibe/UNI-81/SPECS.md B9, Q8 A; docs/agent/orchestrator.md (spring-boot-starter-mail approved).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EmailNotificationSender {

    JavaMailSender mailSender;
    AuthProperties authProperties;
    MailDemoSink mailDemoSink;

    // Mails an HTML body with a plain-text alternative; returns the mail's message id. Source: UNI-90 SPECS 4b R8.
    public String sendHtml(String destination, String subject, String html, String text) {
        String sinkNote = mailDemoSink.bodySuffix(destination);
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(authProperties.mailFrom());
            helper.setTo(mailDemoSink.deliverTo(destination));
            helper.setSubject(mailDemoSink.subjectPrefix(destination) + subject);
            helper.setText(text + sinkNote, html + sinkNote);
            mailSender.send(message);
            log.info("[EmailNotificationSender.sendHtml] html notification mailed");
            return message.getMessageID();
        } catch (MessagingException e) {
            throw new MailPreparationException("Cannot build the html notification mail", e);
        }
    }

    // Mails the title as subject and the body as text; returns the mail's message id for ProviderMsgId. Source: UNI-81 B9.
    public String send(String destination, String title, String body) {
        String sinkNote = mailDemoSink.bodySuffix(destination);
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(authProperties.mailFrom());
            helper.setTo(mailDemoSink.deliverTo(destination));
            helper.setSubject(mailDemoSink.subjectPrefix(destination) + title);
            helper.setText(body + sinkNote, false);
            mailSender.send(message);
            log.info("[EmailNotificationSender.send] notification mailed");
            return message.getMessageID();
        } catch (MessagingException e) {
            throw new MailPreparationException("Cannot build the notification mail", e);
        }
    }
}
