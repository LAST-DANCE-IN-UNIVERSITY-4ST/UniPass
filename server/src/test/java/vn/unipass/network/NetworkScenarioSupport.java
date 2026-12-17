package vn.unipass.network;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import vn.unipass.auth.MutableClock;
import vn.unipass.wallet.TestQrKeys;

/**
 * Spring Boot + Flyway + network demo seed for UNI-59 scenario tests.
 * Dedicated database so wallet tests keep FakeNetworkQuery as {@code @Primary}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(NetworkScenarioSupport.TestBeans.class)
// The other seed flags pinned false: a developer's own .env may default them to true for `unipass start` (UNI-75),
// and @TestPropertySource always wins over an inherited OS environment variable (UNI-75 regression).
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.seed.wallet-demo.enabled=false",
        "unipass.seed.ticket-demo.enabled=false",
        "unipass.seed.clearing-demo.enabled=false",
        "unipass.seed.entitlement-catalog.enabled=false",
        // The journey ranking is the fixed rule unless a test class asks for the AI model; a developer's .env must not decide (UNI-91 SPECS 1.24).
        "unipass.journey.ranking-mode=RULE"
})
public abstract class NetworkScenarioSupport {

    protected static final String DATABASE = "unipass_network_test";
    protected static final String API = "/api/v1";

    private static boolean databaseCreated;

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected MutableClock clock;

    @TestConfiguration
    static class TestBeans {

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(now());
        }
    }

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) throws SQLException {
        createDatabaseOnce();
        registry.add("spring.datasource.url", () -> databaseUrl() + "?stringtype=unspecified");
        registry.add("spring.flyway.url", NetworkScenarioSupport::databaseUrl);
        registry.add("unipass.fare-medium.qr-signing-key", () -> TestQrKeys.SIGNING_KEY);
        registry.add("unipass.fare-medium.qr-public-key", () -> TestQrKeys.PUBLIC_KEY);
        registry.add("unipass.fare-medium.token-pepper", () -> TestQrKeys.PEPPER);
        registry.add("unipass.fare-medium.qr-key-ref", () -> TestQrKeys.KEY_REF);
        registry.add("unipass.fare-medium.qr-ttl-seconds", () -> "30");
        registry.add("unipass.ai-recommendation.service-url",
                () -> envOr("AI_RECOMMENDATION_SERVICE_URL", "http://127.0.0.1:8000"));
        registry.add("unipass.ai-recommendation.timeout-ms", () -> envOr("AI_RECOMMENDATION_TIMEOUT_MS", "5000"));
        registry.add("unipass.ai-recommendation.train-timeout-ms", () -> envOr("AI_TRAIN_TIMEOUT_MS", "60000"));
    }

    @BeforeEach
    void resetClock() {
        clock.set(now());
    }

    protected static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    protected static String env(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required; load .env before running the tests");
        }
        return value;
    }

    protected static String envOr(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String databaseUrl() {
        return "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":" + envOr("POSTGRES_PORT", "5432") + "/"
                + DATABASE;
    }

    private static synchronized void createDatabaseOnce() throws SQLException {
        if (databaseCreated) {
            return;
        }
        String adminUrl = "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":"
                + envOr("POSTGRES_PORT", "5432") + "/postgres";
        try (Connection connection = DriverManager.getConnection(adminUrl, env("POSTGRES_USER"), env("POSTGRES_PASSWORD"));
                Statement statement = connection.createStatement()) {
            statement.execute("select pg_terminate_backend(pid) from pg_stat_activity where datname = '"
                    + DATABASE + "' and pid <> pg_backend_pid()");
            statement.execute("drop database if exists " + DATABASE);
            statement.execute("create database " + DATABASE);
        }
        databaseCreated = true;
    }
}
