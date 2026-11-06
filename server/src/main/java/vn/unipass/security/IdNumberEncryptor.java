package vn.unipass.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import vn.unipass.config.PassengerPiiProperties;

/**
 * AES-GCM for tblPassengerIdentity.IdNumberEnc. Reuses PASSENGER_PHONE_AES_KEY (passenger PII envelope).
 * Source: docs/database/03 §4.2, §6.4; UNI-103 PLAN §7.
 */
@Component
public class IdNumberEncryptor {

    private static final int IV_LENGTH = 12;
    private static final int TAG_BITS = 128;

    private final byte[] key;
    private final SecureRandom secureRandom = new SecureRandom();

    public IdNumberEncryptor(PassengerPiiProperties properties) {
        if (properties.phoneAesKeyBase64() == null || properties.phoneAesKeyBase64().isBlank()) {
            throw new IllegalStateException("PASSENGER_PHONE_AES_KEY must be set (Base64 of 32 bytes)");
        }
        byte[] decoded = Base64.getDecoder().decode(properties.phoneAesKeyBase64().strip());
        if (decoded.length != 32) {
            throw new IllegalStateException("PASSENGER_PHONE_AES_KEY must decode to exactly 32 bytes");
        }
        this.key = decoded;
    }

    /** Encrypts the ID number text for IdNumberEnc. */
    public byte[] encrypt(String idNumber) {
        try {
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(TAG_BITS, iv));
            byte[] cipherText = cipher.doFinal(idNumber.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.allocate(iv.length + cipherText.length).put(iv).put(cipherText).array();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("AES-GCM encrypt failed", exception);
        }
    }
}
