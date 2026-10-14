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
        assertEquals("13", flyway.info().current().getVersion().getVersion());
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
