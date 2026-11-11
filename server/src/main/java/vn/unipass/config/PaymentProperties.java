package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Switches of the wallet payment flow. {@code directTopUpEnabled} keeps the old top-up that credits the wallet without a
 * payment gateway; it stays off outside dev and automated runs (UNI-79 Q22 = B).
 */
@ConfigurationProperties(prefix = "unipass.payment")
public record PaymentProperties(boolean directTopUpEnabled) {
}
