package vn.unipass.security;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import vn.unipass.config.AuthProperties;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.domain.auth.OtpSender;
import vn.unipass.security.OtpMailTemplate.OtpMail;
import vn.unipass.util.MailDemoSink;

/**
 * Mail adapter of the OtpSender port. In dev, spring.mail.* points to Mailpit, which keeps every mail.
 * Source: srs-01 UP-IAM-16, UNI-11 Q26, UNI-52 SPECS §1.7.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MailOtpSender implements OtpSender {

    private final JavaMailSender mailSender;
    private final AuthProperties authProperties;
    private final MailDemoSink mailDemoSink;
    private final OtpMailTemplate template = OtpMailTemplate.fromClasspath();

    // Mails the code as HTML with a plain-text alternative; the code itself is never logged (UP-IAM-16, UNI-52 §1.5, §1.7).
    @Override
    public void send(String destination, String code, OtpPurpose purpose) {
        OtpMail mail = template.render(code, purpose, authProperties.otpTtl());
        String sinkNote = mailDemoSink.bodySuffix(destination);
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(authProperties.mailFrom());
            helper.setTo(mailDemoSink.deliverTo(destination));
            helper.setSubject(mailDemoSink.subjectPrefix(destination) + mail.subject());
            helper.setText(mail.text() + sinkNote, mail.html() + sinkNote);
        } catch (MessagingException e) {
            throw new MailPreparationException("Cannot build the " + purpose + " OTP mail", e);
        }
        mailSender.send(message);
        log.info("[MailOtpSender.send] {} code mailed", purpose);
    }
}
