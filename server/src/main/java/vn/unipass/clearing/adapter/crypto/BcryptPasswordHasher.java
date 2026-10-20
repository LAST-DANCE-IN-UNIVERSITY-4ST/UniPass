package vn.unipass.clearing.adapter.crypto;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.PasswordHasher;

/** PasswordHasher backed by Spring Security's BCryptPasswordEncoder. Source: srs-01 UP-IAM-02, Q32. */
@Component
public class BcryptPasswordHasher implements PasswordHasher {

    private final PasswordEncoder encoder;

    /** Wires the BCrypt encoder bean. Source: Q32. */
    public BcryptPasswordHasher(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    /** Hashes with BCrypt; the raw password is never stored. Source: UP-IAM-02. */
    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    /** Checks a raw password against the stored BCrypt hash. Source: UP-IAM-02. */
    @Override
    public boolean matches(String rawPassword, String storedHash) {
        return rawPassword != null && encoder.matches(rawPassword, storedHash);
    }
}
