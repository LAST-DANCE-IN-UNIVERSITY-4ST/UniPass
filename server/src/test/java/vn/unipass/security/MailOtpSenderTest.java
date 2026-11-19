package vn.unipass.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.unipass.config.AuthProperties;
import vn.unipass.domain.auth.OtpPurpose;
import vn.unipass.mail.OutboundMailClient;
import vn.unipass.mail.OutboundMailMessage;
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
    void u7_sendsMultipartMail() {
        OutboundMailClient outboundMailClient = mock(OutboundMailClient.class);
        MailOtpSender sender = new MailOtpSender(outboundMailClient, properties(), new MailDemoSink(""));

        sender.send("staff@unipass.test", "123456", OtpPurpose.RESET_PASSWORD);

        ArgumentCaptor<OutboundMailMessage> sent = ArgumentCaptor.forClass(OutboundMailMessage.class);
        verify(outboundMailClient, times(1)).send(sent.capture());
        OutboundMailMessage message = sent.getValue();
        assertThat(message.to()).isEqualTo("staff@unipass.test");
        assertThat(message.from()).isEqualTo("no-reply@unipass.test");
        assertThat(message.subject()).isEqualTo("[UniPass] Mã đặt lại mật khẩu"); // SPECS §1.10
        assertThat(message.textBody()).contains("123456");
        assertThat(message.htmlBody()).contains("123456");
    }

    @Test
    @DisplayName("when MAIL_DEMO_SINK_TO is set the mail goes to the sink and the subject names the intended recipient")
    void demoSinkRedirectsRecipient() {
        OutboundMailClient outboundMailClient = mock(OutboundMailClient.class);
        MailOtpSender sender = new MailOtpSender(outboundMailClient, properties(), new MailDemoSink("sink@resend.dev"));

        sender.send("passenger@example.com", "654321", OtpPurpose.REGISTER);

        ArgumentCaptor<OutboundMailMessage> sent = ArgumentCaptor.forClass(OutboundMailMessage.class);
        verify(outboundMailClient).send(sent.capture());
        assertThat(sent.getValue().to()).isEqualTo("sink@resend.dev");
        assertThat(sent.getValue().subject()).startsWith("[Demo → passenger@example.com]");
    }
}