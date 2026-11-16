package vn.unipass.wallet;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.auth.MutableClock;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.service.LedgerService;

/**
 * Base of the UNI-26 scenario tests: the whole application on a fresh PostgreSQL database {@value #DATABASE}, Flyway V01 to V18,
 * the demo seeder switched on. The ledger is append-only, so tests never clean up: each test builds its own passenger and wallet
 * with random ids and looks only at its own rows. The application runs as unipass_app; fixtures and checks use the owner connection.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(WalletScenarioSupport.TestBeans.class)
// Every other seed flag pinned false: a developer's own .env may default them to true for `unipass start`
// (UNI-75), and @TestPropertySource always wins over an inherited OS environment variable, so this is the one place
// that keeps this test class's result independent of whatever is sitting in the developer's .env.
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.seed.wallet-demo.enabled=true",
        "unipass.seed.ticket-demo.enabled=false",
        "unipass.seed.clearing-demo.enabled=false",
        "unipass.seed.entitlement-catalog.enabled=false",
        // UNI-79: these tests use the direct top-up as a fixture, so it is on here; the gateway keys are inert placeholders
        // (gateway off) that keep the context independent of the developer's .env. ZaloPayTopUpScenarioTest overrides them.
        "unipass.payment.direct-top-up-enabled=true",
        "unipass.zalopay.enabled=false",
        "unipass.zalopay.app-id=553",
        "unipass.zalopay.key1=unused",
        "unipass.zalopay.key2=unused",
        "unipass.zalopay.create-url=https://sb-openapi.zalopay.vn/v2/create",
        "unipass.zalopay.query-url=http://localhost:9/unused",
        "unipass.zalopay.redirect-url=http://localhost:3000/wallet/topup-result",
        "unipass.zalopay.callback-url=",
        "unipass.zalopay.expire-minutes=15"
})
public abstract class WalletScenarioSupport {

    protected static final String DATABASE = "unipass_wallet_test";
    protected static final String API = "/api/v1/wallets";
    protected static final UUID SYSTEM_ID = UUID.fromString("00000000-0000-7000-8000-000000000001");
    // Example password of srs-01 §4 UP-IAM-28, hashed once because BCrypt is slow.
    protected static final String PASSWORD = "Abcdef1!";
    private static final String PASSWORD_HASH = new BCryptPasswordEncoder().encode(PASSWORD);
    // Every test wallet's PIN (UNI-75 Q8), set automatically by newWallet() so topUp() needs no extra setup call.
    protected static final String PIN = "123456";
    private static final String PIN_HASH = new BCryptPasswordEncoder().encode(PIN);

    private static boolean databaseCreated;

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected LedgerService ledger;

    /** A passenger, the profile and one transit account, as the fixtures build them. */
    protected record Wallet(UUID userId, String email, UUID passengerId, UUID transitAccountId) {}

    @TestConfiguration
    static class TestBeans {

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(now());
        }

        // The NetworkQuery of module Đo does not exist yet; the fake answers with the distances of UNI-27 TEST.md.
        @Bean
        @Primary
        FakeNetworkQuery fakeNetworkQuery() {
            return new FakeNetworkQuery();
        }
    }

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) throws SQLException {
        createDatabaseOnce();
        registry.add("spring.datasource.url", () -> databaseUrl() + "?stringtype=unspecified");
        registry.add("spring.flyway.url", WalletScenarioSupport::databaseUrl);
        // Card keys of UNI-28: made by the JDK for the test, so the tests know the public key and can forge a QR with another one.
        registry.add("unipass.fare-medium.qr-signing-key", () -> TestQrKeys.SIGNING_KEY);
        registry.add("unipass.fare-medium.qr-public-key", () -> TestQrKeys.PUBLIC_KEY);
        registry.add("unipass.fare-medium.token-pepper", () -> TestQrKeys.PEPPER);
        registry.add("unipass.fare-medium.qr-key-ref", () -> TestQrKeys.KEY_REF);
        registry.add("unipass.fare-medium.qr-ttl-seconds", () -> "30");
    }

    @BeforeEach
    void resetClock() {
        clock.set(now());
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

    // Owner connection for fixtures and checks.
    protected static JdbcTemplate admin() {
        return new JdbcTemplate(new DriverManagerDataSource(databaseUrl(), env("POSTGRES_USER"), env("POSTGRES_PASSWORD")));
    }

    // Connection of the role the application itself uses (V13): it may only INSERT and SELECT on the ledger.
    protected static JdbcTemplate appRole() {
        return new JdbcTemplate(new DriverManagerDataSource(databaseUrl(), "unipass_app", env("POSTGRES_APP_PASSWORD")));
    }

    // ----- fixtures -----

    // A passenger who can log in, with a profile and one STORED_VALUE transit account in the given status. No balance row yet.
    protected Wallet newWallet(String accountStatus) {
        return newWallet(accountStatus, true);
    }

    // withPassengerRole = false builds a passenger whose PASSENGER grant is missing, so WALLET:TOPUP is not in the session.
    protected Wallet newWallet(String accountStatus, boolean withPassengerRole) {
        JdbcTemplate db = admin();
        UUID userId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        UUID transitAccountId = UUID.randomUUID();
        String email = "w" + userId + "@wallet.test";
        db.update("insert into tblUserAccount (UserAccountId, UserType, LoginIdentifier, PasswordHash, Status, CreatedBy, UpdatedBy) "
                + "values (?, 'PASSENGER', ?, ?, 'ACTIVE', ?, ?)", userId, email, PASSWORD_HASH, userId, userId);
        db.update("insert into tblMfaFactor (MfaFactorId, UserAccountId, FactorType, Destination, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'EMAIL_OTP', ?, ?, ?)", UUID.randomUUID(), userId, email, userId, userId);
        if (withPassengerRole) {
            // ValidFrom far in the past, so the test clock can be moved back without losing the grant.
            db.update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, CreatedBy, UpdatedBy) "
                    + "select ?, RoleId, timestamptz '2020-01-01', ?, ?, ? from tblRole where RoleCode = 'PASSENGER'",
                    userId, SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);
        }
        db.update("insert into tblPassenger (PassengerId, UserAccountId, FullName, Email, VerificationLevel, Status, PreferredLanguage, "
                + "CreatedBy, UpdatedBy) values (?, ?, 'Test passenger', ?, 'EMAIL_OTP', 'ACTIVE', 'vi', ?, ?)",
                passengerId, userId, email, userId, userId);
        db.update("insert into tblTransitAccount (TransitAccountId, PassengerId, AccountType, Status, OpenedAt, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'STORED_VALUE', ?, now(), ?, ?)", transitAccountId, passengerId, accountStatus, userId, userId);
        setWalletPin(transitAccountId);
        verifyIdentity(passengerId, userId);
        return new Wallet(userId, email, passengerId, transitAccountId);
    }

    // The virtual card (QR) is activated only for a rider whose citizen ID is verified (UNI-90, answer of 16/11/2026), so the
    // wallets of these scenarios hold an approved identity. A random hash keeps the ID number unique per wallet.
    protected void verifyIdentity(UUID passengerId, UUID userId) {
        byte[] hash = new byte[32];
        new java.security.SecureRandom().nextBytes(hash);
        admin().update("insert into tblPassengerIdentity (PassengerId, IdentityType, IdNumberHash, IdNumberEnc, IdNumberLast4, IsPrimary, "
                + "PhotoStorageKey, PhotoSha256, ReviewStatus, VerifiedAt, VerifiedMethod, CreatedBy, UpdatedBy) "
                + "values (?, 'CCCD', ?, decode('bb','hex'), '0000', true, 'seed.png', repeat('a', 64), 'APPROVED', now(), 'EKYC_OCR', ?, ?)",
                passengerId, hash, userId, userId);
    }

    // The PIN every topUp() call sends (UNI-75 Q8); writes tblWalletPin directly, the same shortcut setBalance() takes.
    protected void setWalletPin(UUID transitAccountId) {
        admin().update("insert into tblWalletPin (TransitAccountId, PinHash, PinSetAt, FailedAttempts) values (?, ?, now(), 0) "
                + "on conflict (TransitAccountId) do update set PinHash = excluded.PinHash, FailedAttempts = 0, LockedUntil = null",
                transitAccountId, PIN_HASH);
    }

    // A passenger with no tblTransitAccount row at all, unlike newWallet() (UNI-38 Q6: no production code ever opened
    // one before PassengerAccountService). transitAccountId() of the returned Wallet is null.
    protected Wallet newPassengerWithoutAccount() {
        JdbcTemplate db = admin();
        UUID userId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        String email = "no-account-" + userId + "@wallet.test";
        db.update("insert into tblUserAccount (UserAccountId, UserType, LoginIdentifier, Status, CreatedBy, UpdatedBy) "
                + "values (?, 'PASSENGER', ?, 'ACTIVE', ?, ?)", userId, email, userId, userId);
        db.update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, CreatedBy, UpdatedBy) "
                        + "select ?, RoleId, timestamptz '2020-01-01', ?, ?, ? from tblRole where RoleCode = 'PASSENGER'",
                userId, SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);
        db.update("insert into tblPassenger (PassengerId, UserAccountId, FullName, Email, VerificationLevel, Status, PreferredLanguage, "
                        + "CreatedBy, UpdatedBy) values (?, ?, 'No account yet', ?, 'EMAIL_OTP', 'ACTIVE', 'vi', ?, ?)",
                passengerId, userId, email, userId, userId);
        return new Wallet(userId, email, passengerId, null);
    }

    // Writes the balance row directly, for states the ledger cannot reach (a balance with no ledger lines).
    protected void setBalance(UUID transitAccountId, long balanceVnd, long overdraftLimitVnd) {
        admin().update("insert into tblAccountBalance (TransitAccountId, BalanceVnd, OverdraftLimitVnd) values (?, ?, ?) "
                + "on conflict (TransitAccountId) do update set BalanceVnd = excluded.BalanceVnd, "
                + "OverdraftLimitVnd = excluded.OverdraftLimitVnd", transitAccountId, balanceVnd, overdraftLimitVnd);
    }

    // A successful top-up payment row, the source a TOPUP ledger line needs (V09 CK_tblLedgerEntry_Source).
    protected UUID insertPayment(UUID transitAccountId, long amountVnd) {
        UUID paymentId = UUID.randomUUID();
        admin().update("insert into tblPayment (PaymentId, TransitAccountId, Purpose, Method, Direction, AmountVnd, Status, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'WALLET_TOPUP', 'PAYMENT_GATEWAY', 'IN', ?, 'SUCCEEDED', ?, ?)",
                paymentId, transitAccountId, amountVnd, SYSTEM_ID, SYSTEM_ID);
        return paymentId;
    }

    // A TOPUP line written through the ledger service, with its payment row.
    protected LedgerEntryRecord topUpThroughLedger(UUID transitAccountId, long amountVnd) {
        UUID paymentId = insertPayment(transitAccountId, amountVnd);
        return ledger.post(transitAccountId, LedgerEntryType.TOPUP, LedgerDirection.CR, amountVnd, LedgerSource.ofPayment(paymentId));
    }

    // A ride-sourced line, as hold and release will write later (Q5 (a)).
    protected LedgerEntryRecord postForRide(UUID transitAccountId, LedgerEntryType type, LedgerDirection direction, long amountVnd, long rideId) {
        return ledger.post(transitAccountId, type, direction, amountVnd, LedgerSource.ofRide(rideId, LocalDate.of(2026, 10, 28)));
    }

    // ----- requests -----

    protected Cookie loginAs(String email, String password) throws Exception {
        String token = UUID.randomUUID().toString();
        MvcResult result = mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password)))
                        .cookie(new Cookie("XSRF-TOKEN", token))
                        .header("X-XSRF-TOKEN", token))
                .andExpect(status().isOk())
                .andReturn();
        Cookie session = result.getResponse().getCookie("SESSION");
        if (session == null) {
            throw new AssertionError("No SESSION cookie in the login response");
        }
        return new Cookie("SESSION", session.getValue());
    }

    protected Cookie loginAs(Wallet wallet) throws Exception {
        return loginAs(wallet.email(), PASSWORD);
    }

    // A fresh key per call: tests that are not about idempotency itself must not accidentally replay one another's
    // top-up (UNI-72 Q8 — the key is now enforced, so a blank or reused key changes the outcome).
    protected ResultActions topUp(Cookie session, UUID transitAccountId, String jsonBody) throws Exception {
        return topUp(session, transitAccountId, jsonBody, UUID.randomUUID().toString());
    }

    protected ResultActions topUp(Cookie session, UUID transitAccountId, String jsonBody, String idempotencyKey) throws Exception {
        String token = UUID.randomUUID().toString();
        var request = MockMvcRequestBuilders.post(API + "/" + transitAccountId + "/top-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token);
        if (idempotencyKey != null) {
            request.header("Idempotency-Key", idempotencyKey);
        }
        return mvc.perform(session == null ? request : request.cookie(session));
    }

    protected ResultActions topUp(Cookie session, UUID transitAccountId, long amountVnd) throws Exception {
        return topUp(session, transitAccountId, topUpBody(amountVnd));
    }

    // Body with the standard test PIN (UNI-75 Q8); a test that needs a different or missing pin builds its own JSON.
    protected static String topUpBody(long amountVnd) {
        return "{\"amountVnd\": " + amountVnd + ", \"pin\": \"" + PIN + "\"}";
    }

    protected ResultActions getBalance(Cookie session, UUID transitAccountId) throws Exception {
        var request = MockMvcRequestBuilders.get(API + "/" + transitAccountId + "/balance");
        return mvc.perform(session == null ? request : request.cookie(session));
    }

    // UNI-72 Q7: query params are appended as given, e.g. "page=0&size=10" or "from=...&to=...".
    protected ResultActions getLedger(Cookie session, UUID transitAccountId, String query) throws Exception {
        String path = API + "/" + transitAccountId + "/ledger" + (query == null || query.isBlank() ? "" : "?" + query);
        var request = MockMvcRequestBuilders.get(path);
        return mvc.perform(session == null ? request : request.cookie(session));
    }

    protected JsonNode body(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    // Runs the same call on several threads at once and returns every outcome.
    protected static <T> List<T> inParallel(int threads, Callable<T> call) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(call));
            }
            List<T> outcomes = new ArrayList<>();
            for (Future<T> future : futures) {
                outcomes.add(future.get());
            }
            return outcomes;
        } finally {
            pool.shutdown();
        }
    }

    // ----- reads of the stored state -----

    protected List<Map<String, Object>> ledgerRows(UUID transitAccountId) {
        return admin().queryForList("select * from tblLedgerEntry where TransitAccountId = ? order by LedgerEntryId", transitAccountId);
    }

    protected List<Map<String, Object>> paymentRows(UUID transitAccountId) {
        return admin().queryForList("select * from tblPayment where TransitAccountId = ? order by CreatedAt, PaymentId", transitAccountId);
    }

    // The stored balance, or null when the account has no balance row.
    protected Long storedBalance(UUID transitAccountId) {
        List<Long> rows = admin().queryForList("select BalanceVnd from tblAccountBalance where TransitAccountId = ?", Long.class, transitAccountId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    protected int systemLogCount(String level, String messagePart) {
        Integer count = admin().queryForObject("select count(*) from tblSystemLog where LogLevel = ? and Message like ?",
                Integer.class, level, "%" + messagePart + "%");
        return count == null ? 0 : count;
    }
}
