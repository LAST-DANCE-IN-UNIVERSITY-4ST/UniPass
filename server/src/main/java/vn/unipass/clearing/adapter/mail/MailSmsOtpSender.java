package vn.unipass.clearing.adapter.mail;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.OtpSender;
import vn.unipass.clearing.config.OtpProperties;
import vn.unipass.clearing.domain.model.OtpPurpose;

/**
 * Dev SMS channel: the text an SMS would carry is mailed to OTP_DEV_MAILBOX (Mailpit) with subject [SMS] and the phone.
 * The body is plain ASCII and at most 160 characters, like one SMS. A real SMS gateway replaces only this adapter.
 * Source: SPECS Q-A32 (cách 1), Q-A33, srs-01 UP-IAM-16.
 */
@Component
public class MailSmsOtpSender implements OtpSender {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(VIETNAM);

    private final JavaMailSender mailSender;
    private final OtpProperties properties;

    /** Wires JavaMailSender and the dev mailbox settings. Source: Q-A33. */
    public MailSmsOtpSender(JavaMailSender mailSender, OtpProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    /** Mails «UniPass: ma OTP <purpose> la <code>, het han luc HH:mm» under [SMS] <phone>. Source: Q-A33. */
    @Override
    public void send(OtpMessage message) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(properties.from());
        mail.setTo(properties.devMailbox());
        mail.setSubject("[SMS] " + message.destination());
        mail.setText(smsText(message));
        mailSender.send(mail);
    }

    /** The SMS body: no diacritics, at most 160 characters. Source: Q-A33. */
    static String smsText(OtpMessage message) {
        return "UniPass: ma OTP " + purposeLabel(message.purpose()) + " la " + message.code()
                + ", het han luc " + TIME.format(message.expiresAt());
    }

    /** ASCII label of the purpose. Source: Q-A33, Q-A47. */
    private static String purposeLabel(OtpPurpose purpose) {
        return switch (purpose) {
            case LOGIN -> "dang nhap";
            case PASSWORD_RESET -> "dat lai mat khau";
            case REGISTER -> "dang ky";
            case LINK_CONTACT -> "lien ket";
        };
    }
}
