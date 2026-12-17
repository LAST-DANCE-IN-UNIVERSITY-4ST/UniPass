package vn.unipass.passenger;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.auth.MutableClock;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;

/**
 * UNI-102 scenario base: PostgreSQL {@value #DATABASE}, entitlement catalog seed, in-memory evidence storage.
 * Source: .vibe/UNI-102/PLAN.md; docs/database/03 §4.4–4.6.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(EntitlementScenarioSupport.TestBeans.class)
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.seed.entitlement-catalog.enabled=true",
        "unipass.seed.wallet-demo.enabled=false",
        "unipass.seed.demo-passenger.enabled=false",
        "unipass.evidence.max-file-size-bytes=5242880",
        "unipass.evidence.max-files-per-statement=5"
})
public abstract class EntitlementScenarioSupport {

    protected static final String DATABASE = "unipass_entitlement_test";
    protected static final UUID SYSTEM_ID = UUID.fromString("00000000-0000-7000-8000-000000000001");
    protected static final String PASSWORD = "Abcdef1!";
    private static final String PASSWORD_HASH = new BCryptPasswordEncoder().encode(PASSWORD);
    private static final String PHONE_PEPPER = "test-passenger-phone-pepper-32chars!!";
    private static final String PHONE_AES_KEY = Base64.getEncoder().encodeToString(new byte[32]);

    private static boolean databaseCreated;

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected MutableClock clock;

    @Autowired
    protected EvidenceStorage evidenceStorage;

    protected record Pax(UUID userId, String email, UUID passengerId) {}

    @TestConfiguration
    static class TestBeans {

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(now());
        }

        // The card reader is replaced so no scenario calls an outside service (UNI-90 Q27 reads the card at submit).
        @Bean
        @Primary
        vn.unipass.service.CccdOcrService fakeCccdOcrService() {
            return new FakeCccdOcrService();
        }

        @Bean
        @Primary
        vn.unipass.service.EntitlementOcrService fakeEntitlementOcrService() {
            return new FakeEntitlementOcrService();
        }

        @Bean
        @Primary
        EvidenceStorage inMemoryEvidenceStorage() {
            return new InMemoryEvidenceStorage();
        }
    }

    static class InMemoryEvidenceStorage implements EvidenceStorage {
        private final Map<String, byte[]> storage = new ConcurrentHashMap<>();

        @Override
        public String store(String key, InputStream inputStream, long sizeBytes, String contentType) {
            try {
                storage.put(key, inputStream.readAllBytes());
                return key;
            } catch (IOException e) {
                throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
            }
        }

        @Override
        public Resource loadAsResource(String key) {
            byte[] bytes = storage.get(key);
            if (bytes == null) {
                throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
            }
            return new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    int slash = key.lastIndexOf('/');
                    return slash >= 0 ? key.substring(slash + 1) : key;
                }
            };
        }

        @Override
        public EvidenceUrlResponse createSignedUrl(String key) {
            if (!storage.containsKey(key)) {
                throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
            }
            return new EvidenceUrlResponse("https://storage.test/sign/" + key + "?token=t", OffsetDateTime.now().plusSeconds(300));
        }

        @Override
        public void delete(String key) {
            storage.remove(key);
        }

        @Override
        public boolean exists(String key) {
            return storage.containsKey(key);
        }

        void clear() {
            storage.clear();
        }
    }

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) throws SQLException {
        createDatabaseOnce();
        registry.add("spring.datasource.url", () -> databaseUrl() + "?stringtype=unspecified");
        registry.add("spring.flyway.url", EntitlementScenarioSupport::databaseUrl);
        registry.add("unipass.passenger-pii.phone-pepper", () -> PHONE_PEPPER);
        registry.add("unipass.passenger-pii.phone-aes-key-base64", () -> PHONE_AES_KEY);
        // ClearingProperties binds at context start; .env may omit these keys (.env.example defaults).
        registry.add("unipass.clearing.auto-confirm-days", () -> envOr("STATEMENT_AUTO_CONFIRM_DAYS", "5"));
        registry.add("unipass.clearing.auto-confirm-scan-interval",
                () -> envOr("STATEMENT_AUTO_CONFIRM_SCAN_INTERVAL", "PT5M"));
        registry.add("unipass.clearing.void-enabled", () -> envOr("SETTLEMENT_RUN_VOID_ENABLED", "false"));
    }

    @BeforeEach
    void resetClockAndEvidence() {
        clock.set(now());
        if (evidenceStorage instanceof InMemoryEvidenceStorage mem) {
            mem.clear();
        }
        JdbcTemplate db = admin();
        db.update("delete from tblEntitlementEvidence");
        db.update("delete from tblPassengerEntitlement");
        db.update("delete from tblPassengerIdentity");
        // Child rows before passenger (demo seed / prior tests may leave transit accounts).
        db.update("delete from tblLedgerEntry where TransitAccountId in ("
                + "select TransitAccountId from tblTransitAccount where PassengerId in ("
                + "select PassengerId from tblPassenger where UserAccountId in ("
                + "select UserAccountId from tblUserAccount where UserType = 'PASSENGER')))");
        db.update("delete from tblAccountBalance where TransitAccountId in ("
                + "select TransitAccountId from tblTransitAccount where PassengerId in ("
                + "select PassengerId from tblPassenger where UserAccountId in ("
                + "select UserAccountId from tblUserAccount where UserType = 'PASSENGER')))");
        db.update("delete from tblFareMedium where TransitAccountId in ("
                + "select TransitAccountId from tblTransitAccount where PassengerId in ("
                + "select PassengerId from tblPassenger where UserAccountId in ("
                + "select UserAccountId from tblUserAccount where UserType = 'PASSENGER')))");
        db.update("delete from tblTransitAccount where PassengerId in ("
                + "select PassengerId from tblPassenger where UserAccountId in ("
                + "select UserAccountId from tblUserAccount where UserType = 'PASSENGER'))");
        // UNI-81: a passenger's notifications and settings reference the passenger, so they go first (09 §4.5, RESTRICT).
        db.update("delete from tblNotification");
        db.update("delete from tblPassenger where UserAccountId in (select UserAccountId from tblUserAccount where UserType = 'PASSENGER')");
        db.update("delete from tblUserRole where UserAccountId in (select UserAccountId from tblUserAccount where UserType = 'PASSENGER')");
        db.update("delete from tblMfaFactor where UserAccountId in (select UserAccountId from tblUserAccount where UserType = 'PASSENGER')");
        db.update("delete from tblUserAccount where UserType = 'PASSENGER'");
        ensureLegalDocumentAndCatalog();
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

    private static String envOr(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    protected static String databaseUrl() {
        return "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":" + envOr("POSTGRES_PORT", "5432") + "/"
                + DATABASE;
    }

    private static synchronized void createDatabaseOnce() throws SQLException {
        if (databaseCreated) {
            return;
        }
        String adminUrl = "jdbc:postgresql://" + envOr("POSTGRES_HOST", "localhost") + ":" + envOr("POSTGRES_PORT", "5432")
                + "/postgres";
        try (Connection connection = DriverManager.getConnection(adminUrl, env("POSTGRES_USER"), env("POSTGRES_PASSWORD"));
                Statement statement = connection.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + DATABASE + " WITH (FORCE)");
            statement.execute("CREATE DATABASE " + DATABASE);
        }
        databaseCreated = true;
    }

    protected static JdbcTemplate admin() {
        return new JdbcTemplate(new DriverManagerDataSource(databaseUrl(), env("POSTGRES_USER"), env("POSTGRES_PASSWORD")));
    }

    private void ensureLegalDocumentAndCatalog() {
        JdbcTemplate db = admin();
        Integer count = db.queryForObject("select count(*) from tblLegalDocument where DocumentCode = 'QD_VE_LIEN_THONG_2025'",
                Integer.class);
        if (count == null || count == 0) {
            db.update(
                    "insert into tblLegalDocument (DocumentCode, Title, IssuingBody, DocumentStatus, CreatedBy, UpdatedBy) "
                            + "values ('QD_VE_LIEN_THONG_2025', 'QD test', 'UBND', 'OFFICIAL', ?, ?)",
                    SYSTEM_ID, SYSTEM_ID);
        }
        // Seeder runs at startup; ensure evidence types exist for re-runs
        Boolean student = db.queryForObject(
                "select exists(select 1 from tblEntitlementType where EntitlementCode = 'PRIORITY_STUDENT')", Boolean.class);
        if (!Boolean.TRUE.equals(student)) {
            throw new IllegalStateException("PRIORITY_STUDENT missing — entitlement catalog seeder did not run");
        }
        db.update("update tblEntitlementType set DefaultValidityMonths = 12, RequiresEvidence = true where EntitlementCode = 'PRIORITY_STUDENT'");
        for (String code : new String[] {"FREE_POOR", "FREE_DISABLED", "FREE_MERIT", "PRIORITY_IZ_WORKER"}) {
            Boolean exists = db.queryForObject(
                    "select exists(select 1 from tblEntitlementType where EntitlementCode = ?)", Boolean.class, code);
            if (!Boolean.TRUE.equals(exists)) {
                Integer legalId = db.queryForObject(
                        "select LegalDocumentId from tblLegalDocument where DocumentCode = 'QD_VE_LIEN_THONG_2025' limit 1",
                        Integer.class);
                db.update(
                        "insert into tblEntitlementType (EntitlementCode, EntitlementName, EntitlementClass, AutoDerivedFromDob, "
                                + "RequiresEvidence, LegalDocumentId, CreatedBy, UpdatedBy) values (?, ?, ?, false, true, ?, ?, ?)",
                        code, code, code.startsWith("PRIORITY") ? "PRIORITY" : "FREE", legalId, SYSTEM_ID, SYSTEM_ID);
            }
        }
    }

    protected Pax newPassenger(String verificationLevel) {
        JdbcTemplate db = admin();
        UUID userId = UUID.randomUUID();
        UUID passengerId = UUID.randomUUID();
        String email = "e" + userId + "@entitlement.test";
        db.update("insert into tblUserAccount (UserAccountId, UserType, LoginIdentifier, PasswordHash, Status, CreatedBy, UpdatedBy) "
                        + "values (?, 'PASSENGER', ?, ?, 'ACTIVE', ?, ?)",
                userId, email, PASSWORD_HASH, userId, userId);
        db.update("insert into tblMfaFactor (MfaFactorId, UserAccountId, FactorType, Destination, IsVerified, CreatedBy, UpdatedBy) "
                        + "values (?, ?, 'EMAIL_OTP', ?, true, ?, ?)",
                UUID.randomUUID(), userId, email, userId, userId);
        db.update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, CreatedBy, UpdatedBy) "
                        + "select ?, RoleId, timestamptz '2020-01-01', ?, ?, ? from tblRole where RoleCode = 'PASSENGER'",
                userId, SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);
        db.update("insert into tblPassenger (PassengerId, UserAccountId, FullName, Email, VerificationLevel, Status, PreferredLanguage, "
                        + "CreatedBy, UpdatedBy) values (?, ?, 'Pax', ?, ?, 'ACTIVE', 'vi', ?, ?)",
                passengerId, userId, email, verificationLevel, userId, userId);
        return new Pax(userId, email, passengerId);
    }

    protected Cookie loginAs(String email) throws Exception {
        String token = UUID.randomUUID().toString();
        MvcResult result = mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", PASSWORD)))
                        .cookie(new Cookie("XSRF-TOKEN", token))
                        .header("X-XSRF-TOKEN", token))
                .andExpect(status().isOk())
                .andReturn();
        Cookie session = result.getResponse().getCookie("SESSION");
        if (session == null) {
            throw new AssertionError("No SESSION cookie");
        }
        return new Cookie("SESSION", session.getValue());
    }

    protected Cookie staffSession(String loginLocalPart) throws Exception {
        String domain = env("SEED_STAFF_EMAIL_DOMAIN");
        String password = env("SEED_STAFF_PASSWORD");
        String token = UUID.randomUUID().toString();
        MvcResult result = mvc.perform(MockMvcRequestBuilders.post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("email", loginLocalPart + "@" + domain, "password", password)))
                        .cookie(new Cookie("XSRF-TOKEN", token))
                        .header("X-XSRF-TOKEN", token))
                .andExpect(status().isOk())
                .andReturn();
        Cookie session = result.getResponse().getCookie("SESSION");
        if (session == null) {
            throw new AssertionError("No SESSION cookie for staff");
        }
        return new Cookie("SESSION", session.getValue());
    }

    protected MockMultipartFile pngFile() {
        // Minimal 1x1 PNG
        byte[] png = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==");
        return new MockMultipartFile("file", "proof.png", "image/png", png);
    }
}
