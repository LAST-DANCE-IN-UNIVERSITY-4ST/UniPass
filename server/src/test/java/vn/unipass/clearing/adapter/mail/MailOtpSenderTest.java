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

/** Case T42 of .vibe/UNI-13/TEST.md: every OTP mail goes to the dev mailbox. No mail server is used. */
class MailOtpSenderTest {

    private static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Test
    @DisplayName("T42 EMAIL_OTP and SMS_OTP codes both go to OTP_DEV_MAILBOX, not to the user's address")
    void t42_codesGoToDevMailbox() {
        RecordingMailSender mailer = new RecordingMailSender();
        MailOtpSender sender = new MailOtpSender(mailer,
                new OtpProperties(KEY, "dev-box@unipass.test", "noreply@unipass.test"));
        Instant expiresAt = Instant.parse("2026-10-20T01:03:00Z");

        sender.send(new OtpMessage(FactorType.EMAIL_OTP, "khach@example.com", "000123", OtpPurpose.REGISTER, expiresAt));
        sender.send(new OtpMessage(FactorType.SMS_OTP, "+84912345678", "000123", OtpPurpose.PASSWORD_RESET, expiresAt));

        assertThat(mailer.sent).hasSize(2);
        assertThat(mailer.sent).allSatisfy(m -> {
            assertThat(m.getTo()).containsExactly("dev-box@unipass.test"); // UP-IAM-16
            assertThat(m.getText()).contains("000123");
        });
        assertThat(mailer.sent.get(0).getSubject()).contains("khach@example.com");
        assertThat(mailer.sent.get(1).getSubject()).contains("+84912345678");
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
