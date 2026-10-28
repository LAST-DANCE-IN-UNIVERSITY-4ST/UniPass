package vn.unipass.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import vn.unipass.config.FareMediumProperties;

/**
 * HMAC-SHA256 of a card UID or token, keyed with the pepper from .env, so tblFareMedium never holds the raw value.
 * A missing or short pepper stops the application at startup. Source: docs/database/05-account-wallet.md §4.3 (TokenHash); UNI-28 Q6.
 */
@Component
public class TokenHasher {

    static final int MIN_PEPPER_CHARS = 32;

    private final byte[] pepper;

    @Autowired
    public TokenHasher(FareMediumProperties properties) {
        this(properties.tokenPepper());
    }

    public TokenHasher(String pepper) {
        if (pepper == null || pepper.strip().length() < MIN_PEPPER_CHARS) {
            throw new IllegalStateException("FARE_MEDIUM_TOKEN_PEPPER must be set and at least " + MIN_PEPPER_CHARS + " characters long");
        }
        this.pepper = pepper.strip().getBytes(StandardCharsets.UTF_8);
    }

    /** Hash of raw bytes (the id of a virtual card). */
    public byte[] hash(byte[] input) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(pepper, "HmacSHA256"));
            return mac.doFinal(input);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is not available", exception);
        }
    }

    /** Hash of a card UID as text. */
    public byte[] hash(String uid) {
        return hash(uid.getBytes(StandardCharsets.UTF_8));
    }
}
