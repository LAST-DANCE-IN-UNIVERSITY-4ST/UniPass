package vn.unipass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SchemaMigrationTest {

    private static final String TEST_DATABASE = "unipass_schema_test";

    private static String adminUrl;
    private static String testUrl;
    private static String user;
    private static String password;
    private static UUID actorId;

    @BeforeAll
    static void migrateEmptyDatabase() throws SQLException {
        String host = env("POSTGRES_HOST", "localhost");
        String port = env("POSTGRES_PORT", "5432");
        user = env("POSTGRES_USER", "unipass");
        password = System.getenv("POSTGRES_PASSWORD");
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("POSTGRES_PASSWORD is required");
        }
        adminUrl = "jdbc:postgresql://" + host + ":" + port + "/postgres";
        testUrl = "jdbc:postgresql://" + host + ":" + port + "/" + TEST_DATABASE;
        actorId = UUID.randomUUID();

        try (Connection admin = DriverManager.getConnection(adminUrl, user, password);
                Statement statement = admin.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + TEST_DATABASE + " WITH (FORCE)");
            statement.execute("CREATE DATABASE " + TEST_DATABASE);
        }

        Flyway flyway = Flyway.configure()
                .dataSource(testUrl, user, password)
                .locations("classpath:db/migration")
                .cleanDisabled(true)
                .load();
        flyway.migrate();
        // UNI-13 TEST T1: V15–V17 applied.
        assertEquals("17", flyway.info().current().getVersion().getVersion());
        try (Connection connection = DriverManager.getConnection(testUrl, user, password)) {
            insertActor(connection);
        }
    }

    @AfterAll
    static void dropTestDatabase() throws SQLException {
        if (adminUrl == null) {
            return;
        }
        try (Connection admin = DriverManager.getConnection(adminUrl, user, password);
                Statement statement = admin.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + TEST_DATABASE + " WITH (FORCE)");
        }
    }

    @Test
    void raisingAnEarlierStopAboveTheNextStopIsRejected() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password)) {
            connection.setAutoCommit(false);
            long routeId = insertRoute(connection, "DIST_RAISE");
            long variantId = insertVariant(connection, routeId, (short) 1);
            long firstStopId = insertStop(connection, "DIST_RAISE_A");
            long secondStopId = insertStop(connection, "DIST_RAISE_B");
            insertVariantStop(connection, variantId, (short) 1, firstStopId, 0, false);
            insertVariantStop(connection, variantId, (short) 2, secondStopId, 100, true);
            connection.commit();

            SQLException failure = assertThrows(SQLException.class, () -> {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("UPDATE tblRouteVariantStop SET CumulativeDistanceM = 150 WHERE RouteVariantId = "
                            + variantId + " AND SeqNo = 1");
                }
            });
            assertTrue(failure.getMessage().contains("cumulative distance must not decrease"));
            connection.rollback();
        }
    }

    @Test
    void loweringALaterStopBelowThePreviousStopIsRejected() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password)) {
            connection.setAutoCommit(false);
            long routeId = insertRoute(connection, "DIST_LOWER");
            long variantId = insertVariant(connection, routeId, (short) 1);
            long firstStopId = insertStop(connection, "DIST_LOWER_A");
            long secondStopId = insertStop(connection, "DIST_LOWER_B");
            insertVariantStop(connection, variantId, (short) 1, firstStopId, 100, false);
            insertVariantStop(connection, variantId, (short) 2, secondStopId, 200, true);
            connection.commit();

            SQLException failure = assertThrows(SQLException.class, () -> {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("UPDATE tblRouteVariantStop SET CumulativeDistanceM = 50 WHERE RouteVariantId = "
                            + variantId + " AND SeqNo = 2");
                }
            });
            assertTrue(failure.getMessage().contains("cumulative distance must not decrease"));
            connection.rollback();
        }
    }

    @Test
    void applicationRoleCanReadTheLedgerAndCannotChangeIt() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            statement.execute("SET ROLE unipass_app");
            assertFalse(privilege(statement, "TRUNCATE"));
            assertFalse(privilege(statement, "UPDATE"));
            assertFalse(privilege(statement, "DELETE"));
            assertTrue(privilege(statement, "SELECT"));
            assertTrue(privilege(statement, "INSERT"));
            assertFalse(superuser(statement));

            SQLException failure = assertThrows(SQLException.class,
                    () -> statement.execute("TRUNCATE TABLE tblLedgerEntry"));
            assertEquals("42501", failure.getSQLState());
        }
    }

    @Test
    @DisplayName("T1 V15–V17 create tblMfaFactor and the two session tables")
    void t1_loginTablesExist() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            assertTrue(tableExists(statement, "tblmfafactor"));
            assertTrue(tableExists(statement, "tblusersession"));
            assertTrue(tableExists(statement, "tblusersession_attributes"));
        }
    }

    @Test
    @DisplayName("T2 one email, one account across user types, case-insensitive (UP-IAM-26 v0.5, Q80)")
    void t2_emailIsUniqueAcrossTheSystem() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            statement.execute(accountInsert(UUID.randomUUID(), "PASSENGER", "t2-ab@x.com"));

            SQLException samePassenger = assertThrows(SQLException.class,
                    () -> statement.execute(accountInsert(UUID.randomUUID(), "PASSENGER", "T2-Ab@X.com")));
            SQLException sameStaff = assertThrows(SQLException.class,
                    () -> statement.execute(accountInsert(UUID.randomUUID(), "STAFF", "t2-ab@x.com")));

            assertEquals("23505", samePassenger.getSQLState());
            assertEquals("23505", sameStaff.getSQLState());
        }
    }

    @Test
    @DisplayName("T3 tblMfaFactor checks: hash needs purpose and expiry, purpose from the list (01 §4.5)")
    void t3_mfaFactorChecksRejectInconsistentOtp() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            UUID owner = UUID.randomUUID();
            statement.execute(accountInsert(owner, "PASSENGER", "t3-" + owner + "@x.com"));

            SQLException noPurpose = assertThrows(SQLException.class, () -> statement.execute(
                    factorInsert(owner, "'h'", "now() + interval '3 minutes'", "null")));
            SQLException unknownPurpose = assertThrows(SQLException.class, () -> statement.execute(
                    factorInsert(owner, "'h'", "now() + interval '3 minutes'", "'FOO'")));
            SQLException noExpiry = assertThrows(SQLException.class, () -> statement.execute(
                    factorInsert(owner, "'h'", "null", "'LOGIN'")));

            assertEquals("23514", noPurpose.getSQLState());
            assertEquals("23514", unknownPurpose.getSQLState());
            assertEquals("23514", noExpiry.getSQLState());
        }
    }

    @Test
    @DisplayName("T4 one EMAIL_OTP factor per account (01 §4.5)")
    void t4_secondEmailFactorIsRejected() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            UUID owner = UUID.randomUUID();
            statement.execute(accountInsert(owner, "PASSENGER", "t4-" + owner + "@x.com"));
            statement.execute(factorInsert(owner, "null", "null", "null"));

            SQLException second = assertThrows(SQLException.class,
                    () -> statement.execute(factorInsert(owner, "null", "null", "null")));

            assertEquals("23505", second.getSQLState());
        }
    }

    @Test
    @DisplayName("T5 tblPassenger accepts VerificationLevel EMAIL_OTP (03 §4.1, Q41)")
    void t5_passengerAcceptsEmailOtpLevel() throws SQLException {
        try (Connection connection = DriverManager.getConnection(testUrl, user, password);
                Statement statement = connection.createStatement()) {
            int rows = statement.executeUpdate("INSERT INTO tblPassenger (PassengerId, FullName, VerificationLevel, Status, "
                    + "PreferredLanguage, CreatedBy, UpdatedBy) VALUES ('" + UUID.randomUUID() + "', 'T5', 'EMAIL_OTP', "
                    + "'ACTIVE', 'vi', '" + actorId + "', '" + actorId + "')");

            assertEquals(1, rows);
        }
    }

    private static boolean tableExists(Statement statement, String table) throws SQLException {
        try (var results = statement.executeQuery(
                "SELECT count(*) FROM information_schema.tables WHERE table_name = '" + table + "'")) {
            results.next();
            return results.getInt(1) == 1;
        }
    }

    private static String accountInsert(UUID id, String userType, String email) {
        return "INSERT INTO tblUserAccount (UserAccountId, UserType, LoginIdentifier, Status, CreatedBy, UpdatedBy) VALUES ('"
                + id + "', '" + userType + "', '" + email + "', 'ACTIVE', '" + actorId + "', '" + actorId + "')";
    }

    private static String factorInsert(UUID owner, String hash, String expiresAt, String purpose) {
        return "INSERT INTO tblMfaFactor (MfaFactorId, UserAccountId, FactorType, OtpHash, OtpExpiresAt, OtpPurpose, "
                + "CreatedBy, UpdatedBy) VALUES ('" + UUID.randomUUID() + "', '" + owner + "', 'EMAIL_OTP', " + hash + ", "
                + expiresAt + ", " + purpose + ", '" + actorId + "', '" + actorId + "')";
    }

    private static boolean privilege(Statement statement, String privilege) throws SQLException {
        try (var results = statement.executeQuery(
                "SELECT has_table_privilege('unipass_app', 'tblledgerentry', '" + privilege + "')")) {
            results.next();
            return results.getBoolean(1);
        }
    }

    private static boolean superuser(Statement statement) throws SQLException {
        try (var results = statement.executeQuery(
                "SELECT rolsuper FROM pg_roles WHERE rolname = 'unipass_app'")) {
            results.next();
            return results.getBoolean(1);
        }
    }

    private static void insertActor(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("INSERT INTO tblUserAccount (UserAccountId, UserType, LoginIdentifier, Status, CreatedBy, UpdatedBy) "
                    + "VALUES ('" + actorId + "', 'STAFF', 'schema-test-" + actorId + "', 'ACTIVE', '" + actorId + "', '"
                    + actorId + "')");
        }
    }

    private static long insertRoute(Connection connection, String code) throws SQLException {
        try (Statement statement = connection.createStatement();
                var results = statement.executeQuery(
                        "INSERT INTO tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                                + "VALUES ('" + code + "', 'Schema test', 1, 'BUS_CITY', true, DATE '2026-01-01', 'ACTIVE', '"
                                + actorId + "', '" + actorId + "') RETURNING RouteId")) {
            results.next();
            return results.getLong(1);
        }
    }

    private static long insertVariant(Connection connection, long routeId, short Version) throws SQLException {
        try (Statement statement = connection.createStatement();
                var results = statement.executeQuery(
                        "INSERT INTO tblRouteVariant (RouteId, DirectionCode, Version, TotalDistanceM, ValidFrom, CreatedBy, UpdatedBy) "
                                + "VALUES (" + routeId + ", 'OUT', " + Version + ", 100, DATE '2026-01-01', '" + actorId
                                + "', '" + actorId + "') RETURNING RouteVariantId")) {
            results.next();
            return results.getLong(1);
        }
    }

    private static long insertStop(Connection connection, String code) throws SQLException {
        try (Statement statement = connection.createStatement();
                var results = statement.executeQuery(
                        "INSERT INTO tblStop (StopCode, StopName, StopKind, Latitude, Longitude, ZoneCode, Status, CreatedBy, UpdatedBy) "
                                + "VALUES ('" + code + "', 'Schema test', 'BUS_STOP', 0, 0, 'OUTSIDE', 'ACTIVE', '"
                                + actorId + "', '" + actorId + "') RETURNING StopId")) {
            results.next();
            return results.getLong(1);
        }
    }

    private static void insertVariantStop(Connection connection, long variantId, short sequence, long stopId,
            int metres, boolean terminal) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(
                    "INSERT INTO tblRouteVariantStop (RouteVariantId, SeqNo, StopId, CumulativeDistanceM, IsTerminal, CreatedBy, UpdatedBy) "
                            + "VALUES (" + variantId + ", " + sequence + ", " + stopId + ", " + metres + ", " + terminal
                            + ", '" + actorId + "', '" + actorId + "')");
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value;
    }
}
