package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Peppers for passenger phone hash and AES key (Base64, 32 bytes). Source: docs/database/03 §6.4; UNI-102 Q5 a.
 */
@ConfigurationProperties(prefix = "unipass.passenger-pii")
public record PassengerPiiProperties(String phonePepper, String phoneAesKeyBase64) {}
