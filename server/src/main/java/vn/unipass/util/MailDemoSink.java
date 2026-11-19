package vn.unipass.util;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Demo and cloud mail routing: when MAIL_DEMO_SINK_TO is set, every outbound mail goes to that inbox and the body notes
 * the intended recipient (Resend free tier without a custom domain).
 */
@Slf4j
@Component
public class MailDemoSink {

    private final String sinkTo;

    public MailDemoSink(@Value("${unipass.mail.demo-sink-to}") String sinkTo) {
        this.sinkTo = sinkTo == null ? "" : sinkTo.strip();
    }

    @PostConstruct
    void logWhenActive() {
        if (isActive()) {
            log.warn("[MailDemoSink] MAIL_DEMO_SINK_TO is set: all JavaMail mail goes to {}. Demo only; turn off in production.",
                    sinkTo);
        }
    }

    public boolean isActive() {
        return !sinkTo.isEmpty();
    }

    public String deliverTo(String intendedRecipient) {
        if (!isActive()) {
            return intendedRecipient;
        }
        return sinkTo;
    }

    public String subjectPrefix(String intendedRecipient) {
        if (!isActive() || intendedRecipient.equalsIgnoreCase(sinkTo)) {
            return "";
        }
        return "[Demo → " + intendedRecipient + "] ";
    }

    public String bodySuffix(String intendedRecipient) {
        if (!isActive() || intendedRecipient.equalsIgnoreCase(sinkTo)) {
            return "";
        }
        return "\n\n(Demo: mail intended for " + intendedRecipient + ")\n";
    }
}