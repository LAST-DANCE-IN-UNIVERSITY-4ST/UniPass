package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import vn.unipass.database.TicketDemoSeeder;
import vn.unipass.database.WalletDemoSeeder;

/**
 * UNI-72 TEST.md T4, T7, T8, T9: the demo ticket seeder for pax02, on top of the wallet demo seed.
 *
 * <p>Runs on its <b>own</b> database ({@value #DATABASE}), a standalone {@code @SpringBootTest} that does not
 * extend {@link WalletScenarioSupport} — the same pattern {@code NetworkScenarioSupport} already uses for the same
 * reason (its own javadoc: "Dedicated database so wallet tests keep FakeNetworkQuery as @Primary"). This is the
 * only test that seeds real money onto the fixed demo account pax02 (not a random-id wallet); the other UNI-26
 * tests in this package assert pax02's balance is exactly 100,000 (UNI-26 alone). An earlier attempt added a
 * {@code @DynamicPropertySource} in a subclass of {@code WalletScenarioSupport} hoping it would override the
 * parent's — running the suite showed it does not (the parent's registration still won), so pax02's balance in the
 * shared database changed to 600,000 under the other tests. This class exists instead of that attempt.
 */
@SpringBootTest
@AutoConfigureMockMvc
// network-demo/clearing-demo/entitlement-catalog pinned false too: a developer's own .env may default every seed
// flag to true for `unipass start` (UNI-75), and @TestPropertySource always wins over an inherited OS environment
// variable — the same ambient-env regression the class javadoc above already warns about, from a new direction.
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.seed.wallet-demo.enabled=true",
        "unipass.seed.ticket-demo.enabled=true",
        "unipass.payment.direct-top-up-enabled=true",
        "unipass.seed.clearing-demo.enabled=false",
        "unipass.seed.entitlement-catalog.enabled=false"
})
class TicketDemoSeedScenarioTest {

    private static final String DATABASE = "unipass_ticket_demo_test";
    private static boolean databaseCreated;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TicketDemoSeeder seeder;

    @DynamicPropertySource
    static void testDatabase(DynamicPropertyRegistry registry) throws SQLException {
        createDatabaseOnce();
        registry.add("spring.datasource.url", () -> databaseUrl() + "?stringtype=unspecified");
        registry.add("spring.flyway.url", TicketDemoSeedScenarioTest::databaseUrl);
        registry.add("unipass.fare-medium.qr-signing-key", () -> TestQrKeys.SIGNING_KEY);
        registry.add("unipass.fare-medium.qr-public-key", () -> TestQrKeys.PUBLIC_KEY);
        registry.add("unipass.fare-medium.token-pepper", () -> TestQrKeys.PEPPER);
        registry.add("unipass.fare-medium.qr-key-ref", () -> TestQrKeys.KEY_REF);
        registry.add("unipass.fare-medium.qr-ttl-seconds", () -> "30");
    }

    private static String env(String name) {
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

    private static String databaseUrl() {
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

    private static JdbcTemplate admin() {
        return new JdbcTemplate(new DriverManagerDataSource(databaseUrl() + "?stringtype=unspecified", env("POSTGRES_USER"), env("POSTGRES_PASSWORD")));
    }

    private Long pax02Balance() {
        List<Long> rows = admin().queryForList(
                "select BalanceVnd from tblAccountBalance where TransitAccountId = ?", Long.class, WalletDemoSeeder.transitAccountId(2));
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Cookie loginAsPax02() throws Exception {
        String domain = env("SEED_STAFF_EMAIL_DOMAIN");
        String password = env("SEED_STAFF_PASSWORD");
        String token = UUID.randomUUID().toString();
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", "pax02@" + domain, "password", password)))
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

    @Test
    @DisplayName("UNI-72 T4 after the seeder runs, pax02's own ticket list has 20 tickets: 14 MULTI_DAY, 4 MULTI_WEEK, 2 MULTI_MONTH")
    void t4_pax02HasTwentyTickets() throws Exception {
        Cookie pax02 = loginAsPax02();

        MvcResult result = mvc.perform(get("/api/v1/passenger-tickets/mine?page=0&size=20").cookie(pax02))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(20))
                .andReturn();

        List<String> productCodes = new ArrayList<>();
        JsonNode items = objectMapper.readTree(result.getResponse().getContentAsString()).at("/data/items");
        items.forEach(item -> productCodes.add(item.get("productCode").asText()));
        assertThat(productCodes).filteredOn("MULTI_DAY"::equals).hasSize(14);
        assertThat(productCodes).filteredOn("MULTI_WEEK"::equals).hasSize(4);
        assertThat(productCodes).filteredOn("MULTI_MONTH"::equals).hasSize(2);
    }

    @Test
    @DisplayName("UNI-72 T8 pax02's balance after seeding is 100,000 (UNI-26) + 3,000,000 (top-up) − 2,500,000 (20 tickets) = 600,000")
    void t8_pax02BalanceAfterSeeding() {
        assertThat(pax02Balance()).isEqualTo(600_000L);
    }

    @Test
    @DisplayName("UNI-72 T9 rerunning the seeder adds no row to a table outside Thu's own (route, stop, entitlement, settlement)")
    void t9_rerunTouchesOnlyThuTables() {
        int routesBefore = countRows("tblRoute");
        int stopsBefore = countRows("tblStop");
        int entitlementsBefore = countRows("tblPassengerEntitlement");
        int settlementsBefore = countRows("tblSettlementRun");

        seeder.run();

        assertThat(countRows("tblRoute")).isEqualTo(routesBefore);
        assertThat(countRows("tblStop")).isEqualTo(stopsBefore);
        assertThat(countRows("tblPassengerEntitlement")).isEqualTo(entitlementsBefore);
        assertThat(countRows("tblSettlementRun")).isEqualTo(settlementsBefore);
    }

    @Test
    @DisplayName("UNI-72 T7 running the seeder a second time adds nothing: still 20 tickets, still 600,000 VND")
    void t7_secondRunIsIdempotent() {
        seeder.run();

        Map<String, Object> count = admin().queryForMap(
                "select count(*) as n from tblPassengerTicket where TransitAccountId = ?", WalletDemoSeeder.transitAccountId(2));
        assertThat(((Number) count.get("n")).intValue()).isEqualTo(20);
        assertThat(pax02Balance()).isEqualTo(600_000L);
    }

    private int countRows(String table) {
        Integer count = admin().queryForObject("select count(*) from " + table, Integer.class);
        return count == null ? 0 : count;
    }
}
