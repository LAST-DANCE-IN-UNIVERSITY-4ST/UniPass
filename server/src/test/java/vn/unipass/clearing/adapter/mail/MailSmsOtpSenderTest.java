package vn.unipass.clearing.adapter.mail;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import vn.unipass.clearing.application.port.OtpSender.OtpMessage;
import vn.unipass.clearing.config.OtpProperties;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.OtpPurpose;

/** Case T59 of .vibe/UNI-13/TEST.md: [SMS] and [EMAIL] mails through RoutingOtpSender. No mail server is used. */
class MailSmsOtpSenderTest {

    private static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final Instant EXPIRES = Instant.parse("2026-10-20T01:03:00Z");

    private final RecordingMailSender mailer = new RecordingMailSender();
    private final OtpProperties properties = new OtpProperties(KEY, "dev-box@unipass.test", "noreply@unipass.test");
    private final RoutingOtpSender sender = new RoutingOtpSender(new MailOtpSender(mailer, properties),
            new MailSmsOtpSender(mailer, properties));

    @Test
    @DisplayName("T59a SMS_OTP: one mail to the dev mailbox, subject [SMS] +84…, body is the exact SMS text")
    void t59_smsMail() {
        sender.send(new OtpMessage(FactorType.SMS_OTP, "+84912345678", "000123", OtpPurpose.REGISTER, EXPIRES));

        assertThat(mailer.sent).singleElement().satisfies(m -> {
            assertThat(m.getTo()).containsExactly("dev-box@unipass.test");
            assertThat(m.getSubject()).isEqualTo("[SMS] +84912345678"); // Q-A33
            assertThat(m.getText()).isEqualTo("UniPass: ma OTP dang ky la 000123, het han luc 08:03");
            assertThat(m.getText()).hasSizeLessThanOrEqualTo(160);
        });
    }

    @Test
    @DisplayName("T59b EMAIL_OTP: one mail to the dev mailbox, subject starts with [EMAIL] and names the address")
    void t59_emailMail() {
        sender.send(new OtpMessage(FactorType.EMAIL_OTP, "khach@example.com", "000123", OtpPurpose.REGISTER, EXPIRES));

        assertThat(mailer.sent).singleElement().satisfies(m -> {
            assertThat(m.getTo()).containsExactly("dev-box@unipass.test");
            assertThat(m.getSubject()).startsWith("[EMAIL]").contains("khach@example.com"); // Q-A33
        });
    }

    /** JavaMailSender that keeps messages instead of sending them. */
    private static final class RecordingMailSender extends JavaMailSenderImpl {
        private final List<SimpleMailMessage> sent = new ArrayList<>();

        @Override
        public void send(SimpleMailMessage simpleMessage) {
            sent.add(simpleMessage);
        }

        @Override
        public void send(SimpleMailMessage... simpleMessages) {
            sent.addAll(List.of(simpleMessages));
        }
    }
}
