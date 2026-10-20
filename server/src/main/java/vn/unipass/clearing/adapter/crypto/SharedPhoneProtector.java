package vn.unipass.clearing.adapter.crypto;

import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.PhoneProtector;
import vn.unipass.shared.crypto.PhoneCrypto;

/** PhoneProtector backed by the shared PhoneCrypto. Source: .vibe/UNI-13/SPECS.md Q-A35. */
@Component
public class SharedPhoneProtector implements PhoneProtector {

    private final PhoneCrypto crypto;

    /** Wires the shared crypto. Source: Q-A35. */
    public SharedPhoneProtector(PhoneCrypto crypto) {
        this.crypto = crypto;
    }

    /** AES-GCM encryption of the E.164 number. Source: Q-A35. */
    @Override
    public byte[] encrypt(String phoneE164) {
        return crypto.encrypt(phoneE164);
    }

    /** Decrypts PhoneNumberEnc. Source: Q-A35. */
    @Override
    public String decrypt(byte[] encrypted) {
        return crypto.decrypt(encrypted);
    }

    /** HMAC-SHA256 of the E.164 number. Source: Q-A35. */
    @Override
    public byte[] hash(String phoneE164) {
        return crypto.hash(phoneE164);
    }
}
