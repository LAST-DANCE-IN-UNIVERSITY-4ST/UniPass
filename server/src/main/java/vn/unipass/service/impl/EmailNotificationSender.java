package vn.unipass.service.impl;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import vn.unipass.config.AuthProperties;
import vn.unipass.security.MailHtml;

/**
 * Sends one notification as an HTML mail with a plain-text alternative through JavaMailSender; in dev the SMTP host is Mailpit.
 * Source: .vibe/UNI-81/SPECS.md B9, Q8 A; .vibe/UNI-98/SPECS.md B1, B7, Q1 A (every notification mail uses the shared frame);
 * docs/agent/orchestrator.md (spring-boot-starter-mail approved).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EmailNotificationSender {

    JavaMailSender mailSender;
    AuthProperties authProperties;

    // Mails an HTML body with a plain-text alternative; returns the message id for ProviderMsgId. Source: UNI-90 SPECS 4b R8, UNI-98 B7.
    public String sendHtml(String destination, String subject, String html, String text) {
        MimeMessage message = MailHtml.buildMessage(mailSender, authProperties.mailFrom(), destination, subject, html, text);
        mailSender.send(message);
        log.info("[EmailNotificationSender.sendHtml] html notification mailed");
        try {
            return message.getMessageID();
        } catch (MessagingException e) {
            throw new MailPreparationException("Cannot read the message id of the notification mail", e);
        }
    }
}
