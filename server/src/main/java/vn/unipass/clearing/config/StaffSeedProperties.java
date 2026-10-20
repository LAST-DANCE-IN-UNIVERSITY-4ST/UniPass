package vn.unipass.clearing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Initial password of the seeded staff accounts, read from .env only. Source: srs-01 UP-IAM-17, Q28, SPECS N7, P4. */
@ConfigurationProperties(prefix = "unipass.seed")
public record StaffSeedProperties(String staffPassword) {

    /** Rejects a missing password. Source: UP-IAM-17, rule unipass-backend (an empty secret fails startup). */
    public StaffSeedProperties {
        if (staffPassword == null || staffPassword.isBlank()) {
            throw new IllegalArgumentException("SEED_STAFF_PASSWORD is required");
        }
    }

    /** Hides the password when the record is printed. Source: rule unipass-spring-boot (Config). */
    @Override
    public String toString() {
        return "StaffSeedProperties[staffPassword=***]";
    }
}
