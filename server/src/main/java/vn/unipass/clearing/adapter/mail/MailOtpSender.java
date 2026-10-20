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
 * Dev email channel: every code goes by mail to OTP_DEV_MAILBOX (Mailpit in docker compose), never to the user's address.
 * The subject starts with [EMAIL] and names the original destination. A real mail channel is a new adapter.
 * Source: srs-01 UP-IAM-16, SPECS P16, Q-A28, Q-A33.
 */
@Component
public class MailOtpSender implements OtpSender {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy").withZone(VIETNAM);

    private final JavaMailSender mailSender;
    private final OtpProperties properties;

    /** Wires JavaMailSender and the dev mailbox settings. Source: UP-IAM-16, Q26. */
    public MailOtpSender(JavaMailSender mailSender, OtpProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    /** Mails the code to the dev mailbox with its purpose, original destination and expiry. Source: UP-IAM-16, P16, Q-A33. */
    @Override
    public void send(OtpMessage message) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(properties.from());
        mail.setTo(properties.devMailbox());
        mail.setSubject("[EMAIL] OTP " + purposeLabel(message.purpose()) + " cho " + message.destination()
                + " (" + message.factorType() + ")");
        mail.setText("Mã OTP: " + message.code() + "\nHết hạn lúc " + TIME.format(message.expiresAt())
                + "\nMã dùng được một lần.");
        mailSender.send(mail);
    }

    /** Vietnamese label of the purpose for the subject line. Source: P9, Q-A47. */
    private static String purposeLabel(OtpPurpose purpose) {
        return switch (purpose) {
            case LOGIN -> "đăng nhập";
            case PASSWORD_RESET -> "đặt lại mật khẩu";
            case REGISTER -> "đăng ký";
            case LINK_CONTACT -> "liên kết";
        };
    }
}
