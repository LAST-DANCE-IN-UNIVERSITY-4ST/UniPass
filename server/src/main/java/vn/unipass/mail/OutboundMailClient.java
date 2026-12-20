package vn.unipass.mail;

/** Sends a single transactional email and returns its provider message id. */
public interface OutboundMailClient {
    String send(String from, String to, String subject, String html, String text);
}
