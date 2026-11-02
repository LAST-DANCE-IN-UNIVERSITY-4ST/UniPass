package vn.unipass.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import vn.unipass.config.PhysicalCardProperties;

/**
 * HMAC-SHA256 of an applicant's CCCD number, keyed with its own pepper from .env (not the card-token pepper), so
 * tblPhysicalCardRequest never holds the raw number. A missing or short pepper stops the application at startup, same as
 * {@link TokenHasher}. Source: docs/database/06-ticket-sales.md §4.6 (IdNumberHash: "HMAC CCCD"); UNI-32 Q1.
 */
@Component
public class IdNumberHasher {

    static final int MIN_PEPPER_CHARS = 32;

    private final byte[] pepper;

    @Autowired
    public IdNumberHasher(PhysicalCardProperties properties) {
        this(properties.idNumberPepper());
    }

    public IdNumberHasher(String pepper) {
        if (pepper == null || pepper.strip().length() < MIN_PEPPER_CHARS) {
            throw new IllegalStateException("PHYSICAL_CARD_ID_NUMBER_PEPPER must be set and at least " + MIN_PEPPER_CHARS + " characters long");
        }
        this.pepper = pepper.strip().getBytes(StandardCharsets.UTF_8);
    }

    /** Hash of the CCCD number as text. */
    public byte[] hash(String idNumber) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(pepper, "HmacSHA256"));
            return mac.doFinal(idNumber.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is not available", exception);
        }
    }
}
