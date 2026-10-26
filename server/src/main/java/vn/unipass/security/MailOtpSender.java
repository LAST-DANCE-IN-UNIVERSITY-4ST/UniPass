package vn.unipass.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import vn.unipass.config.AuthProperties;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.domain.auth.OtpSender;

/**
 * Mail adapter of the OtpSender port. In dev, spring.mail.* points to Mailpit, which keeps every mail.
 * Source: srs-01 UP-IAM-16, UNI-11 Q26.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MailOtpSender implements OtpSender {

    private final JavaMailSender mailSender;
    private final AuthProperties authProperties;

    // Sends the code by email to the factor's destination; the code itself is never logged (UP-IAM-16).
    @Override
    public void send(String destination, String code, OtpPurpose purpose) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(authProperties.mailFrom());
        message.setTo(destination);
        message.setSubject("UniPass - Mã xác thực " + action(purpose));
        message.setText("Mã xác thực UniPass để " + action(purpose) + " của bạn là: " + code + "\n"
                + "Mã có hiệu lực trong " + authProperties.otpTtl().toMinutes() + " phút và chỉ dùng được một lần.\n"
                + "Nếu bạn không yêu cầu mã này, hãy bỏ qua email.");
        mailSender.send(message);
        log.info("[MailOtpSender.send] {} code mailed", purpose);
    }

    private static String action(OtpPurpose purpose) {
        return switch (purpose) {
            case REGISTER -> "xác minh email đăng ký";
            case LOGIN -> "đăng nhập";
            case RESET_PASSWORD -> "đặt lại mật khẩu";
        };
    }
}
