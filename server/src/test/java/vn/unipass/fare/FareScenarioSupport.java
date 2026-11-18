package vn.unipass.fare;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Base of the UNI-24 scenario tests: the whole application on a fresh PostgreSQL database {@value #DATABASE}.
 * Flyway V01 to V18 runs once, so the four fare rules of V18 are the starting data; every test starts from them again.
 * The clock is a test double that respects the zone, so the "today in Vietnam" rule can be checked at 00:30 on 28/10.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FareScenarioSupport.TestBeans.class)
// Every CommandLineRunner seed flag pinned false: a developer's own .env may default them to true for `unipass
// start` (UNI-75), and @TestPropertySource always wins over an inherited OS environment variable (UNI-75 regression).
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.seed.wallet-demo.enabled=false",
        "unipass.seed.ticket-demo.enabled=false",
        "unipass.seed.clearing-demo.enabled=false",
        "unipass.seed.entitlement-catalog.enabled=false"
})
abstract class FareScenarioSupport {

    protected static final String DATABASE = "unipass_fare_test";
    protected static final String QUOTE_PATH = "/api/v1/fares/quote";
    protected static final UUID SYSTEM_ID = UUID.fromString("00000000-0000-7000-8000-000000000001");
    // The day the seed rules already apply to (they are open-ended from 2025-06-27).
    protected static final LocalDate D0 = LocalDate.of(2026, 10, 27);

    private static boolean databaseCreated;

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected SettableClock clock;

    /** A clock whose instant a test can move; withZone keeps the same instant in the other zone. */
    static final class SettableClock extends Clock {

        private final ZoneId zone;
        private final SettableClock source;
        private volatile Instant now;

        SettableClock(Instant start) {
            this.zone = ZoneOffset.UTC;
            this.source = this;
            this.now = start;
        }

        private SettableClock(SettableClock source, ZoneId zone) {
            this.zone = zone;
            this.source = source;
        }

        void set(Instant instant) {
            source.now = instant;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId newZone) {
            return new SettableClock(source, newZone);
        }

        @Override
        public Instant instant() {
            return source.now;
        }
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        @Primary
        SettableClock testClock() {
            return new SettableClock(defaultInstant());
        }
    }

    // 12:00 on 27/10/2026 in Vietnam: the Vietnam date and the UTC date are the same day.
    private static Instant defaultInstant() {
        return Instant.parse("2026-10-27T05:00:00Z");
    }

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) throws SQLException {
        createDatabaseOnce();
        registry.add("spring.datasource.url", () -> databaseUrl() + "?stringtype=unspecified");
        registry.add("spring.flyway.url", FareScenarioSupport::databaseUrl);
    }

    // Puts the four seeded fare rules back and removes every rule a test added, so tests do not depend on each other.
    @BeforeEach
    void resetToSeededRules() {
        JdbcTemplate db = admin();
        db.update("delete from tblFareRule where FareRuleCode like 'FIX\\_%'");
        db.update("update tblFareRule set BaseFareVnd = 3000, PerKmVnd = 450, Status = 'ACTIVE', "
                + "ValidDuring = daterange(date '2025-06-27', null) where FareRuleCode like 'BUS\\_%'");
        db.update("update tblFareRule set BaseFareVnd = 8000, PerKmVnd = 850, Status = 'ACTIVE', "
                + "ValidDuring = daterange(date '2025-06-27', null) where FareRuleCode like 'METRO\\_%'");
        clock.set(defaultInstant());
    }

    // Closes a seeded rule on the day (the end day is not included), as a price change does (srs-04 UP-FARE-06).
    protected void closeRule(String fareRuleCode, LocalDate closedOn) {
        admin().update("update tblFareRule set ValidDuring = daterange(date '2025-06-27', ?::date) where FareRuleCode = ?",
                closedOn.toString(), fareRuleCode);
    }

    // Adds a rule that a test owns; the code starts with FIX_ so the reset removes it. Legal basis: QĐ 3316 of V18.
    protected void addRule(String fareRuleCode, String modeCode, String paymentClass, int baseFareVnd, int perKmVnd,
            String distanceBasis, String roundingMode, int roundingUnitVnd, String status, LocalDate from, LocalDate to) {
        admin().update("insert into tblFareRule (FareRuleCode, ModeId, PaymentClass, BaseFareVnd, PerKmVnd, DistanceBasis, "
                + "RoundingMode, RoundingUnitVnd, ValidDuring, LegalDocumentId, Status, CreatedBy, UpdatedBy) "
                + "select ?, m.ModeId, ?, ?, ?, ?, ?, ?, daterange(?::date, ?::date), d.LegalDocumentId, ?, ?::uuid, ?::uuid "
                + "from tblTransportMode m cross join tblLegalDocument d "
                + "where m.ModeCode = ? and d.DocumentCode = 'QD_VE_LIEN_THONG_2025'",
                fareRuleCode, paymentClass, baseFareVnd, perKmVnd, distanceBasis, roundingMode, roundingUnitVnd,
                from.toString(), to == null ? null : to.toString(), status, SYSTEM_ID.toString(), SYSTEM_ID.toString(), modeCode);
    }

    protected int fareRuleId(String fareRuleCode) {
        return admin().queryForObject("select FareRuleId from tblFareRule where FareRuleCode = ?", Integer.class, fareRuleCode);
    }

    // The POST of a JSON body with a valid double-submit CSRF pair, the same as the auth scenario tests.
    protected MockHttpServletRequestBuilder postQuote(String json) {
        String token = UUID.randomUUID().toString();
        return MockMvcRequestBuilders.post(QUOTE_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token);
    }

    protected MockHttpServletRequestBuilder postQuote(Map<String, Object> body) throws Exception {
        return postQuote(objectMapper.writeValueAsString(body));
    }

    // ----- environment -----

    protected static String env(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required; load .env before running the tests");
        }
        return value;
    }

    private static String envOr(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    protected static String databaseUrl() {
        return "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":" + envOr("POSTGRES_PORT", "5432") + "/" + DATABASE;
    }

    private static synchronized void createDatabaseOnce() throws SQLException {
        if (databaseCreated) {
            return;
        }
        String adminUrl = "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":" + envOr("POSTGRES_PORT", "5432") + "/postgres";
        try (Connection connection = DriverManager.getConnection(adminUrl, env("POSTGRES_USER"), env("POSTGRES_PASSWORD"));
                Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + DATABASE + " WITH (FORCE)");
            statement.execute("CREATE DATABASE " + DATABASE);
        }
        databaseCreated = true;
    }

    // Owner connection for fixtures and checks; the application itself runs as unipass_app.
    protected static JdbcTemplate admin() {
        return new JdbcTemplate(new DriverManagerDataSource(databaseUrl(), env("POSTGRES_USER"), env("POSTGRES_PASSWORD")));
    }
}
