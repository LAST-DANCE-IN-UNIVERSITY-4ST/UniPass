package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Keys of the card module, all read from .env without a default (UNI-28 Q6, D1): the Ed25519 key pair that signs and verifies the
 * 30-second QR (PKCS#8 and X.509, Base64), the secret that keys the HMAC of card tokens, and the label of the signing key.
 */
@ConfigurationProperties(prefix = "unipass.fare-medium")
public record FareMediumProperties(String qrSigningKey, String qrPublicKey, String tokenPepper, String qrKeyRef) {
}
