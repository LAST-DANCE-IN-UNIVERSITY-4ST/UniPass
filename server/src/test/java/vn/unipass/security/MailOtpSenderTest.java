package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;
import vn.unipass.config.AuthProperties;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.util.MailDemoSink;

/** UNI-52 TEST.md U7: the mail adapter sends one HTML + plain-text mail (.vibe/UNI-52/SPECS.md §1.2, §1.7, §1.10). */
class MailOtpSenderTest {

    // Only otpTtl (3 minutes, overview UNI-13 §2.2) and mailFrom matter to the adapter; the other limits are fillers.
    private static AuthProperties properties() {
        return new AuthProperties(
                Duration.ofMinutes(30), Duration.ofHours(8), Duration.ofDays(30), true,
                Duration.ofMinutes(3), 5, Duration.ofSeconds(60), Duration.ofMinutes(15), 5,
                5, Duration.ofMinutes(15), Duration.ofHours(24),
                List.of("http://localhost:3000"), "no-reply@unipass.test");
    }

    @Test
    @DisplayName("U7 one multipart mail with plain text and HTML, to the destination, from MAIL_FROM, approved subject")
    void u7_sendsMultipartMail() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        MailOtpSender sender = new MailOtpSender(mailSender, properties(), new MailDemoSink(""));

        sender.send("staff@unipass.test", "123456", OtpPurpose.RESET_PASSWORD);

        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(1)).send(sent.capture());
        MimeMessage message = sent.getValue();
        assertThat(message.getAllRecipients()).extracting(Object::toString).containsExactly("staff@unipass.test");
        assertThat(message.getFrom()).extracting(Object::toString).containsExactly("no-reply@unipass.test");
        assertThat(message.getSubject()).isEqualTo("[UniPass] Mã đặt lại mật khẩu"); // SPECS §1.10
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        message.writeTo(raw);
        assertThat(raw.toString()).contains("multipart/alternative", "text/plain", "text/html"); // SPECS §1.7
    }

    @Test
    @DisplayName("when MAIL_DEMO_SINK_TO is set the mail goes to the sink and the subject names the intended recipient")
    void demoSinkRedirectsRecipient() throws Exception {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        MailOtpSender sender = new MailOtpSender(mailSender, properties(), new MailDemoSink("sink@resend.dev"));

        sender.send("passenger@example.com", "654321", OtpPurpose.REGISTER);

        ArgumentCaptor<MimeMessage> sent = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(1)).send(sent.capture());
        assertThat(sent.getValue().getAllRecipients()).extracting(Object::toString).containsExactly("sink@resend.dev");
        assertThat(sent.getValue().getSubject()).startsWith("[Demo → passenger@example.com]");
    }
}
