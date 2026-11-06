package vn.unipass.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Keys of the card module, all read from .env without a default (UNI-28 Q6, D1): the Ed25519 key pair that signs and verifies the
 * QR (PKCS#8 and X.509, Base64), the secret that keys the HMAC of card tokens, the label of the signing key, and how many
 * seconds a QR stays valid (`FARE_MEDIUM_QR_TTL_SECONDS`, locked default 30; UNI-28 Q8).
 */
@Validated
@ConfigurationProperties(prefix = "unipass.fare-medium")
public record FareMediumProperties(
        String qrSigningKey,
        String qrPublicKey,
        String tokenPepper,
        String qrKeyRef,
        @NotNull @Positive Integer qrTtlSeconds) {
}
