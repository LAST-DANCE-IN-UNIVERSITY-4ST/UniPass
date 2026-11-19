package vn.unipass.mail;

/**
 * Sends one mail through SMTP or an HTTP provider. Implementations return a provider message id when available.
 */
public interface OutboundMailClient {

    String send(OutboundMailMessage message);
}