package vn.unipass.mail;

/**
 * One outbound email. When {@code htmlBody} is null, only plain text is sent.
 */
public record OutboundMailMessage(String from, String to, String subject, String textBody, String htmlBody) {

    public boolean hasHtml() {
        return htmlBody != null && !htmlBody.isBlank();
    }
}