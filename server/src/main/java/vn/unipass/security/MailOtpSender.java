package vn.unipass.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import vn.unipass.config.AuthProperties;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.domain.auth.OtpSender;
import vn.unipass.mail.OutboundMailClient;
import vn.unipass.mail.OutboundMailMessage;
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

    private final OutboundMailClient outboundMailClient;
    private final AuthProperties authProperties;
    private final MailDemoSink mailDemoSink;
    private final OtpMailTemplate template = OtpMailTemplate.fromClasspath();

    // Mails the code as HTML with a plain-text alternative; the code itself is never logged (UP-IAM-16, UNI-52 §1.5, §1.7).
    @Override
    public void send(String destination, String code, OtpPurpose purpose) {
        OtpMail mail = template.render(code, purpose, authProperties.otpTtl());
        String sinkNote = mailDemoSink.bodySuffix(destination);
        outboundMailClient.send(new OutboundMailMessage(
                authProperties.mailFrom(),
                mailDemoSink.deliverTo(destination),
                mailDemoSink.subjectPrefix(destination) + mail.subject(),
                mail.text() + sinkNote,
                mail.html() + sinkNote));
        log.info("[MailOtpSender.send] {} code mailed", purpose);
    }
}
