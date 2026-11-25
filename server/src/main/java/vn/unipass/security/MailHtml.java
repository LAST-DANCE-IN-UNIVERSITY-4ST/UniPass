package vn.unipass.security;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

/**
 * Small helpers every UniPass mail shares: HTML escaping and the multipart (plain text + HTML) message.
 * No Spring state, no log. Source: .vibe/UNI-98/SPECS.md B1, B7.
 */
public final class MailHtml {

    private MailHtml() {
    }

    // Escapes the five HTML-special characters before a value enters a mail (SPECS B8, T10).
    public static String escape(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    // Builds the one message shape of every UniPass mail: UTF-8, plain-text alternative and HTML body (SPECS B7).
    public static MimeMessage buildMessage(JavaMailSender mailSender, String from, String to, String subject, String html, String text) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(text, html);
            return message;
        } catch (MessagingException e) {
            throw new MailPreparationException("Cannot build the mail \"" + subject + "\"", e);
        }
    }
}
