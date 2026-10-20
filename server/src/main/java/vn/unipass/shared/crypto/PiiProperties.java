package vn.unipass.shared.crypto;

import java.util.Base64;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Keys for personal data columns, from .env only; a missing or short key stops startup. Source: .vibe/UNI-13/SPECS.md Q-A35. */
@ConfigurationProperties(prefix = "unipass.pii")
public record PiiProperties(String encryptionKey, String hashKey) {

    public static final int KEY_BYTES = 32;

    /** Requires both keys to decode to at least 32 bytes. Source: Q-A35. */
    public PiiProperties {
        if (decodedLength(encryptionKey) < KEY_BYTES) {
            throw new IllegalArgumentException("PII_ENCRYPTION_KEY must decode to at least 32 bytes");
        }
        if (decodedLength(hashKey) < KEY_BYTES) {
            throw new IllegalArgumentException("PII_HASH_KEY must decode to at least 32 bytes");
        }
    }

    /** Length of a base64 key, 0 when missing. Source: Q-A35. */
    private static int decodedLength(String key) {
        return key == null || key.isBlank() ? 0 : Base64.getDecoder().decode(key.trim()).length;
    }

    /** Hides the keys when the record is printed. Source: rule unipass-spring-boot (Config). */
    @Override
    public String toString() {
        return "PiiProperties[***]";
    }
}
