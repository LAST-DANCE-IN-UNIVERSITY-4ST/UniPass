package vn.unipass.clearing.application.port;

/** Hashes and checks passwords. Source: srs-01 UP-IAM-02 (BCrypt). */
public interface PasswordHasher {

    /** Hashes a raw password. Source: UP-IAM-02. */
    String hash(String rawPassword);

    /** Tells whether the raw password matches the stored hash. Source: UP-IAM-02. */
    boolean matches(String rawPassword, String storedHash);
}
