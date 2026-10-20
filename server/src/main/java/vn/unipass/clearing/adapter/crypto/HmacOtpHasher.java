package vn.unipass.clearing.adapter.crypto;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.OtpHasher;
import vn.unipass.clearing.config.OtpProperties;
import vn.unipass.clearing.domain.model.OtpPurpose;

/**
 * OtpHasher using HMAC-SHA256 keyed from .env over purpose, factor id and code. A six-digit code has only 10^6 values,
 * so an unkeyed hash would be reversed from a leaked database. Source: srs-01 UP-IAM-13, SPECS P9.
 */
@Component
public class HmacOtpHasher implements OtpHasher {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;

    /** Builds the HMAC key from OTP_HASH_SECRET. Source: P9, P14. */
    public HmacOtpHasher(OtpProperties properties) {
        this.key = new SecretKeySpec(properties.hashKeyBytes(), ALGORITHM);
    }

    /** Hashes purpose:factorId:code and returns Base64. Source: P9. */
    @Override
    public String hash(OtpPurpose purpose, UUID factorId, String code) {
        return Base64.getEncoder().encodeToString(mac(purpose, factorId, code));
    }

    /** Compares in constant time; a different purpose or factor never matches. Source: P9. */
    @Override
    public boolean matches(OtpPurpose purpose, UUID factorId, String code, String storedHash) {
        if (code == null || storedHash == null) {
            return false;
        }
        byte[] expected = Base64.getDecoder().decode(storedHash);
        return MessageDigest.isEqual(expected, mac(purpose, factorId, code));
    }

    /** Computes the raw HMAC of the bound input. Source: P9. */
    private byte[] mac(OtpPurpose purpose, UUID factorId, String code) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return mac.doFinal((purpose.name() + ":" + factorId + ":" + code).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
