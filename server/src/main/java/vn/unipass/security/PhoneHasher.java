package vn.unipass.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import vn.unipass.config.PassengerPiiProperties;

/**
 * HMAC-SHA256 of a normalized phone number for tblPassenger.PhoneHash. Source: docs/database/03 §4.1, §6.4; UNI-102 Q5 a.
 */
@Component
public class PhoneHasher {

    static final int MIN_PEPPER_CHARS = 32;

    private final byte[] pepper;

    public PhoneHasher(PassengerPiiProperties properties) {
        String pepperValue = properties.phonePepper();
        if (pepperValue == null || pepperValue.strip().length() < MIN_PEPPER_CHARS) {
            throw new IllegalStateException(
                    "PASSENGER_PHONE_PEPPER must be set and at least " + MIN_PEPPER_CHARS + " characters long");
        }
        this.pepper = pepperValue.strip().getBytes(StandardCharsets.UTF_8);
    }

    /** Hash of the phone string after strip (caller normalizes digits). */
    public byte[] hash(String phoneNumber) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(pepper, "HmacSHA256"));
            return mac.doFinal(phoneNumber.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is not available", exception);
        }
    }
}
