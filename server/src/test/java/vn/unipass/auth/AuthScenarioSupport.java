package vn.unipass.auth;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HashMap;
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
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/**
 * Base of the UNI-13 scenario tests (PLAN §6.1): the whole application on a fresh PostgreSQL database
 * {@value #DATABASE}, Flyway and StaffSeeder run once, then every test starts from the seeded state.
 * Test doubles: {@link MutableClock} for time, {@link RecordingOtpSender} for the OtpSender port.
 * Seed email domain and password come from .env (SEED_STAFF_EMAIL_DOMAIN, SEED_STAFF_PASSWORD); no password is written here.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthScenarioSupport.TestBeans.class)
// Every CommandLineRunner seed flag pinned false by default: a developer's own .env may default them to true for
// `unipass start` (UNI-75), and @TestPropertySource always wins over an inherited OS environment variable, so this
// is what keeps every subclass's result independent of whatever is sitting in the developer's .env. A subclass that
// actually wants one on repeats it in its own @TestPropertySource, which then wins for that key (UNI-75 regression).
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.auth.staff-login-otp-enabled=true",
        "unipass.seed.wallet-demo.enabled=false",
        "unipass.seed.ticket-demo.enabled=false",
        "unipass.seed.clearing-demo.enabled=false",
        "unipass.seed.entitlement-catalog.enabled=false",
        "unipass.clearing.void-enabled=true"
})
public abstract class AuthScenarioSupport {

    protected static final String DATABASE = "unipass_auth_test";
    protected static final String API = "/api/v1/auth";
    protected static final UUID SYSTEM_ID = UUID.fromString("00000000-0000-7000-8000-000000000001");

    // Seed staff of PLAN §4.1 (local part of the email).
    protected static final String FMC_001 = "fmc.sys-admin";
    protected static final String FMC_003 = "fmc.clearing-operator";
    protected static final String FMC_004 = "fmc.clearing-approver";
    protected static final String FMC_005 = "fmc.support-agent";
    protected static final String FMC_006 = "fmc.auditor";

    // Example password of srs-01 §4 UP-IAM-28.
    protected static final String PAX_PASSWORD = "Abcdef1!";

    private static boolean databaseCreated;
    private static final Map<UUID, String> SEEDED_HASHES = new HashMap<>();

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected RecordingOtpSender otp;

    @Autowired
    protected ObjectMapper objectMapper;

    protected final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    @TestConfiguration
    static class TestBeans {

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(now());
        }

        @Bean
        @Primary
        RecordingOtpSender recordingOtpSender() {
            return new RecordingOtpSender();
        }
    }

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) throws SQLException {
        createDatabaseOnce();
        registry.add("spring.datasource.url", () -> databaseUrl() + "?stringtype=unspecified");
        registry.add("spring.flyway.url", AuthScenarioSupport::databaseUrl);
    }

    // Puts the database back to the seeded state, so tests do not depend on each other.
    @BeforeEach
    void resetToSeededState() {
        JdbcTemplate db = admin();
        if (SEEDED_HASHES.isEmpty()) {
            db.query("select UserAccountId, PasswordHash from tblUserAccount where UserType = 'STAFF'",
                    rs -> { SEEDED_HASHES.put(UUID.fromString(rs.getString(1)), rs.getString(2)); });
        }
        db.update("delete from tblUserSession");
        db.update("delete from tblSystemLog");
        db.execute("truncate tblPassenger, tblTransitAccount cascade");
        db.update("delete from tblUserRole where UserAccountId in (select UserAccountId from tblUserAccount where UserType = 'PASSENGER')");
        db.update("delete from tblMfaFactor where UserAccountId in (select UserAccountId from tblUserAccount where UserType = 'PASSENGER')");
        db.update("delete from tblUserAccount where UserType = 'PASSENGER'");
        db.update("update tblUserAccount set FailedLoginCount = 0, LockedUntil = null, Status = 'ACTIVE', "
                + "MustChangePassword = false, LastLoginAt = null, PasswordChangedAt = null where UserType = 'STAFF'");
        db.update("update tblMfaFactor set OtpPurpose = null, OtpHash = null, OtpExpiresAt = null, OtpFailedCount = 0, "
                + "OtpSentAt = null, OtpSendCount = 0, OtpSendWindowStartAt = null, IsVerified = false");
        db.update("update tblUserRole set ValidTo = null");
        SEEDED_HASHES.forEach((id, hash) ->
                db.update("update tblUserAccount set PasswordHash = ? where UserAccountId = ?", hash, id));
        clock.set(now());
        otp.clear();
    }

    // Microsecond precision, the precision of PostgreSQL timestamptz, so stored times equal the clock exactly.
    protected static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    // ----- environment -----

    protected static String env(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required; load .env before running the tests");
        }
        return value;
    }

    protected static String databaseUrl() {
        return "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":" + envOr("POSTGRES_PORT", "5432") + "/" + DATABASE;
    }

    private static String envOr(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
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

    protected String seedEmail(String localPart) {
        return localPart + "@" + env("SEED_STAFF_EMAIL_DOMAIN");
    }

    protected String seedPassword() {
        return env("SEED_STAFF_PASSWORD");
    }

    // ----- requests -----

    // State-changing request with a valid double-submit CSRF pair: cookie XSRF-TOKEN and header X-XSRF-TOKEN (Q73).
    protected MockHttpServletRequestBuilder post(String path, Object body, Cookie... cookies) throws Exception {
        String token = UUID.randomUUID().toString();
        MockHttpServletRequestBuilder builder = MockMvcRequestBuilders.post(path.startsWith("/api") ? path : API + path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body == null ? Map.of() : body))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token);
        if (cookies.length > 0) {
            builder.cookie(cookies);
        }
        return builder;
    }

    protected MockHttpServletRequestBuilder get(String path, Cookie... cookies) {
        MockHttpServletRequestBuilder builder = MockMvcRequestBuilders.get(path.startsWith("/api") ? path : API + path);
        if (cookies.length > 0) {
            builder.cookie(cookies);
        }
        return builder;
    }

    protected ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/login", Map.of("email", email, "password", password)));
    }

    protected ResultActions verifyLoginOtp(String email, String code) throws Exception {
        return mvc.perform(post("/login/verify-otp", Map.of("email", email, "code", code)));
    }

    // Staff login with both steps; moves the clock past the resend interval first so repeated logins are allowed.
    protected Cookie staffSession(String localPart) throws Exception {
        clock.advance(Duration.ofSeconds(61));
        String email = seedEmail(localPart);
        login(email, seedPassword()).andExpect(status().isOk());
        MvcResult result = verifyLoginOtp(email, otp.lastTo(email).code()).andExpect(status().isOk()).andReturn();
        return sessionCookie(result);
    }

    protected ResultActions register(String email, String password, String fullName) throws Exception {
        return mvc.perform(post("/register", Map.of("fullName", fullName, "email", email, "password", password)));
    }

    protected ResultActions verifyRegistration(String email, String code, String fullName) throws Exception {
        return mvc.perform(post("/register/verify-otp", Map.of("email", email, "code", code, "fullName", fullName)));
    }

    protected Cookie passengerLogin(String email, String password) throws Exception {
        return sessionCookie(login(email, password).andExpect(status().isOk()).andReturn());
    }

    protected static Cookie sessionCookie(MvcResult result) {
        Cookie cookie = result.getResponse().getCookie("SESSION");
        if (cookie == null) {
            throw new AssertionError("No SESSION cookie in the response");
        }
        return new Cookie("SESSION", cookie.getValue());
    }

    protected static String sessionId(Cookie cookie) {
        return new String(Base64.getDecoder().decode(cookie.getValue()), StandardCharsets.UTF_8);
    }

    /** A request step that may throw, for {@link #times}. */
    protected interface Step {
        void run() throws Exception;
    }

    // Repeats the same request, e.g. five wrong passwords, so test bodies stay free of loops (unit-test.md §4).
    protected static void times(int count, Step step) throws Exception {
        for (int i = 0; i < count; i++) {
            step.run();
        }
    }

    protected static String wrongCode(String code) {
        return code.equals("111111") ? "222222" : "111111";
    }

    // ----- fixtures and checks -----

    // A passenger account written directly, for states the API cannot reach in one step (TEST fixtures "chèn bằng SQL").
    protected UUID insertPassenger(String email, String status, Instant createdAt, String password) {
        UUID id = UUID.randomUUID();
        JdbcTemplate db = admin();
        db.update("insert into tblUserAccount (UserAccountId, UserType, LoginIdentifier, PasswordHash, Status, CreatedAt, CreatedBy, UpdatedBy) "
                + "values (?, 'PASSENGER', ?, ?, ?, ?, ?, ?)", id, email, bcrypt.encode(password), status,
                Timestamp.from(createdAt), id, id);
        db.update("insert into tblMfaFactor (MfaFactorId, UserAccountId, FactorType, Destination, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'EMAIL_OTP', ?, ?, ?)", UUID.randomUUID(), id, email, id, id);
        return id;
    }

    protected Map<String, Object> account(String email) {
        return admin().queryForMap("select * from tblUserAccount where LoginIdentifier = ?::citext", email);
    }

    // smallint columns come back as Integer from the JDBC driver.
    protected int failedLoginCount(String email) {
        return ((Number) account(email).get("failedlogincount")).intValue();
    }

    protected Map<String, Object> factor(String email) {
        return admin().queryForMap("select f.* from tblMfaFactor f join tblUserAccount a on a.UserAccountId = f.UserAccountId "
                + "where a.LoginIdentifier = ?::citext", email);
    }

    protected UUID accountId(String email) {
        return (UUID) account(email).get("useraccountid");
    }

    protected int systemLogCount(String messagePart) {
        Integer count = admin().queryForObject("select count(*) from tblSystemLog where Message like ?", Integer.class,
                "%" + messagePart + "%");
        return count == null ? 0 : count;
    }
}
