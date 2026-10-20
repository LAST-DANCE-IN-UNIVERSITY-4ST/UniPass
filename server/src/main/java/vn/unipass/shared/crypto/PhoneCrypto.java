package vn.unipass.shared.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Column encryption (AES-256-GCM, random 12-byte IV stored before the ciphertext, 128-bit tag) and lookup hash
 * (HMAC-SHA256) for phone numbers; shared so the passenger module can reuse it. JDK only.
 * Source: .vibe/UNI-13/SPECS.md Q-A35, docs/database/03-passenger-identity-entitlement.md §4.1, §6.4.
 */
public final class PhoneCrypto {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int AES_KEY_BYTES = 32;

    private final SecretKeySpec encryptionKey;
    private final SecretKeySpec hashKey;
    private final SecureRandom random = new SecureRandom();

    /** Builds the AES and HMAC keys from the base64 settings. Source: Q-A35. */
    public PhoneCrypto(PiiProperties properties) {
        byte[] aes = Base64.getDecoder().decode(properties.encryptionKey().trim());
        this.encryptionKey = new SecretKeySpec(Arrays.copyOf(aes, AES_KEY_BYTES), "AES");
        this.hashKey = new SecretKeySpec(Base64.getDecoder().decode(properties.hashKey().trim()), "HmacSHA256");
    }

    /** Encrypts with a fresh IV, so two encryptions of one number differ. Source: Q-A35, U23. */
    public byte[] encrypt(String plain) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_BITS, iv));
            byte[] body = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.allocate(IV_BYTES + body.length).put(iv).put(body).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AES-GCM encryption failed", e);
        }
    }

    /** Reverses encrypt; a wrong key or altered bytes fail. Source: Q-A35, U23. */
    public String decrypt(byte[] stored) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_BITS, stored, 0, IV_BYTES));
            byte[] plain = cipher.doFinal(stored, IV_BYTES, stored.length - IV_BYTES);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AES-GCM decryption failed", e);
        }
    }

    /** Keyed hash, equal for equal input, for lookups without decrypting. Source: Q-A35, 03 §4.1, U24. */
    public byte[] hash(String plain) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(hashKey);
            return mac.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
