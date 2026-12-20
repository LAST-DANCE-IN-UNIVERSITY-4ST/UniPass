package vn.unipass.mail;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Change only the delivery envelope in demo mode. The login identifier, MFA factor,
 * notification owner and receipt stay associated with the original account.
 */
@Component
@Primary
public final class DemoMailSink implements OutboundMailClient {
    private final OutboundMailClient transport;
    private final String inbox;

    public DemoMailSink(@Qualifier("mailTransport") OutboundMailClient transport,
            @Value("${unipass.mail.demo-sink-to:}") String configuredInbox) {
        this.transport = transport;
        this.inbox = configuredInbox.strip();
        if (active()) {
            validateSingleMailbox(inbox);
        }
    }

    public boolean active() {
        return !inbox.isEmpty();
    }

    @Override
    public String send(String from, String to, String subject, String html, String text) {
        if (!active()) {
            return transport.send(from, to, subject, html, text);
        }
        // Keep messages for different demo accounts distinguishable in a shared inbox.
        String label = to.replaceAll("[\\p{Cc}\\p{Cf}\\p{Zl}\\p{Zp}\\[\\]]", "").strip();
        return transport.send(from, inbox, "[Demo \u00b7 " + label + "] " + subject, html, text);
    }

    private static void validateSingleMailbox(String value) {
        try {
            InternetAddress address = new InternetAddress(value, true);
            address.validate();
            if (!address.isGroup() && value.equals(address.getAddress()) && !value.matches("(?s).*\\p{Cc}.*")) {
                return;
            }
        } catch (AddressException ignored) {
            // Avoid logging the configured inbox or falling back to real addresses.
        }
        throw new IllegalArgumentException("MAIL_DEMO_SINK_TO must be a single email address");
    }
}
