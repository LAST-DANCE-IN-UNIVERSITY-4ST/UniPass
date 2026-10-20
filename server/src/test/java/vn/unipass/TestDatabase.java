package vn.unipass;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import org.springframework.test.context.DynamicPropertyRegistry;

/** Creates an empty PostgreSQL database for a test that boots the whole application, using the POSTGRES_* variables of .env. */
final class TestDatabase {

    static final String KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    private TestDatabase() {
    }

    /** Drops and recreates the database, then points the application, Flyway and every required setting at it. */
    static void register(DynamicPropertyRegistry registry, String database, boolean swaggerEnabled) {
        String host = env("POSTGRES_HOST", "localhost");
        String port = env("POSTGRES_PORT", "5432");
        String owner = env("POSTGRES_USER", "unipass");
        String ownerPassword = required("POSTGRES_PASSWORD");
        required("POSTGRES_APP_PASSWORD");
        recreate("jdbc:postgresql://" + host + ":" + port + "/postgres", owner, ownerPassword, database);

        String url = "jdbc:postgresql://" + host + ":" + port + "/" + database;
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.flyway.url", () -> url);
        registry.add("unipass.auth.jwt-secret", () -> KEY);
        registry.add("unipass.auth.access-token-ttl", () -> "15m");
        registry.add("unipass.auth.password-reset-ttl", () -> "10m");
        registry.add("unipass.otp.hash-secret", () -> KEY);
        registry.add("unipass.otp.dev-mailbox", () -> "dev-box@unipass.test");
        registry.add("unipass.otp.from", () -> "noreply@unipass.test");
        registry.add("unipass.seed.staff-password", () -> "Password@123");
        registry.add("unipass.pii.encryption-key", () -> KEY);
        registry.add("unipass.pii.hash-key", () -> KEY);
        registry.add("spring.mail.host", () -> "localhost");
        registry.add("spring.mail.port", () -> "2525");
        registry.add("spring.mail.username", () -> "test");
        registry.add("spring.mail.password", () -> "test");
        registry.add("springdoc.api-docs.enabled", () -> Boolean.toString(swaggerEnabled));
        registry.add("springdoc.swagger-ui.enabled", () -> Boolean.toString(swaggerEnabled));
    }

    private static void recreate(String adminUrl, String user, String password, String database) {
        try (Connection admin = DriverManager.getConnection(adminUrl, user, password);
                Statement statement = admin.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + database + " WITH (FORCE)");
            statement.execute("CREATE DATABASE " + database);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not create test database " + database, e);
        }
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required");
        }
        return value;
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
