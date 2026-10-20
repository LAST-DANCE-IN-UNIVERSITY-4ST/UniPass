package vn.unipass.clearing.adapter.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Cases T11–T14, T18, T97 of .vibe/UNI-13/TEST.md: V14 and V15 on an empty PostgreSQL database, as SchemaMigrationTest does. */
class IamMigrationTest {

    private static final String TEST_DATABASE = "unipass_iam_test";
    private static final String SYSTEM = "00000000-0000-7000-8000-000000000001";

    private static String adminUrl;
    private static String testUrl;
    private static String user;
    private static String password;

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
        try (Connection admin = DriverManager.getConnection(adminUrl, user, password);
                Statement statement = admin.createStatement()) {
            statement.execute("DROP DATABASE IF EXISTS " + TEST_DATABASE + " WITH (FORCE)");
            statement.execute("CREATE DATABASE " + TEST_DATABASE);
        }
        Flyway.configure().dataSource(testUrl, user, password).locations("classpath:db/migration")
                .cleanDisabled(true).load().migrate();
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
    @DisplayName("T11 SYSTEM account: fixed id, SERVICE, login 'system', DISABLED, no password")
    void t11_systemAccountIsSeeded() throws SQLException {
        List<String> row = rows("SELECT UserType, LoginIdentifier, Status, coalesce(PasswordHash, 'NULL') "
                + "FROM tblUserAccount WHERE UserAccountId = '" + SYSTEM + "'").get(0);

        assertThat(row).containsExactly("SERVICE", "system", "DISABLED", "NULL"); // P5
    }

    @Test
    @DisplayName("T12 ten roles, fifteen permissions, three sensitive, 28 role-permission rows, SYS_ADMIN cannot approve")
    void t12_rolesAndPermissionsAreSeeded() throws SQLException {
        assertThat(count("SELECT count(*) FROM tblRole")).isEqualTo(10);
        assertThat(column("SELECT RoleCode FROM tblRole WHERE RoleScopeType = 'ORGANIZATION' ORDER BY RoleCode"))
                .containsExactly("OPERATOR_ACCOUNTANT", "OPERATOR_STAFF");
        assertThat(count("SELECT count(*) FROM tblPermission")).isEqualTo(15);
        assertThat(column("SELECT PermissionCode FROM tblPermission WHERE IsSensitive ORDER BY PermissionCode"))
                .containsExactly("FAREPOLICY:MANAGE", "SETTLEMENT:APPROVE", "USER_ROLE:ASSIGN");
        assertThat(count("SELECT count(*) FROM tblRolePermission")).isEqualTo(28); // PLAN §3
        assertThat(column("SELECT p.PermissionCode FROM tblRolePermission rp JOIN tblRole r ON r.RoleId = rp.RoleId "
                + "JOIN tblPermission p ON p.PermissionId = rp.PermissionId WHERE r.RoleCode = 'SYS_ADMIN'"))
                .containsExactly("USER_ROLE:ASSIGN"); // UP-IAM-15
        assertThat(rows("SELECT r.RoleCode, p.PermissionCode FROM tblRolePermission rp "
                + "JOIN tblRole r ON r.RoleId = rp.RoleId JOIN tblPermission p ON p.PermissionId = rp.PermissionId "
                + "ORDER BY r.RoleCode, p.PermissionCode"))
                .containsExactly(
                        List.of("AUDITOR", "AUDIT:READ"), List.of("AUDITOR", "RIDE:READ"), List.of("AUDITOR", "SETTLEMENT:READ"),
                        List.of("CLEARING_APPROVER", "RIDE:READ"), List.of("CLEARING_APPROVER", "SETTLEMENT:APPROVE"),
                        List.of("CLEARING_APPROVER", "SETTLEMENT:READ"),
                        List.of("CLEARING_OPERATOR", "RIDE:READ"), List.of("CLEARING_OPERATOR", "SETTLEMENT:READ"),
                        List.of("CLEARING_OPERATOR", "SETTLEMENT:RUN"),
                        List.of("FINANCE_VIEWER", "SETTLEMENT:READ"), List.of("FINANCE_VIEWER", "SUBSIDY:READ"),
                        List.of("OPERATOR_ACCOUNTANT", "RIDE:READ"), List.of("OPERATOR_ACCOUNTANT", "SETTLEMENT:READ"),
                        List.of("OPERATOR_ACCOUNTANT", "STATEMENT:CONFIRM"),
                        List.of("OPERATOR_STAFF", "TICKET:PURCHASE"), List.of("OPERATOR_STAFF", "TICKET:SELL_COUNTER"),
                        List.of("OPERATOR_STAFF", "WALLET:TOPUP"),
                        List.of("PASSENGER", "RIDE:READ_OWN"), List.of("PASSENGER", "TICKET:PURCHASE"),
                        List.of("PASSENGER", "WALLET:TOPUP"),
                        List.of("REGULATOR_APPROVER", "FAREPOLICY:MANAGE"), List.of("REGULATOR_APPROVER", "RIDE:READ"),
                        List.of("REGULATOR_APPROVER", "SETTLEMENT:APPROVE"), List.of("REGULATOR_APPROVER", "SETTLEMENT:READ"),
                        List.of("SUPPORT_AGENT", "DISPUTE:RESOLVE"), List.of("SUPPORT_AGENT", "ENTITLEMENT:REVIEW"),
                        List.of("SUPPORT_AGENT", "RIDE:READ"),
                        List.of("SYS_ADMIN", "USER_ROLE:ASSIGN"));
    }

    @Test
    @DisplayName("T13 five organizations; only Transerco and Metro take part in clearing")
    void t13_organizationsAreSeeded() throws SQLException {
        assertThat(rows("SELECT OrganizationCode, OrganizationType FROM tblOrganization ORDER BY OrganizationCode"))
                .containsExactly(List.of("FMC", "CLEARING_CENTER"), List.of("HANOI_METRO", "METRO_OPERATOR"),
                        List.of("STC_HN", "FINANCE_AUTHORITY"), List.of("SXD_HN", "REGULATOR"),
                        List.of("TRANSERCO", "BUS_OPERATOR")); // P2
        assertThat(column("SELECT OrganizationCode FROM tblOrganization WHERE IsSettlementParty ORDER BY OrganizationCode"))
                .containsExactly("HANOI_METRO", "TRANSERCO");
    }

    @Test
    @DisplayName("T14a OtpHash without OtpExpiresAt is refused")
    void t14a_otpHashNeedsExpiry() throws SQLException {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            UUID account = insertAccount(c, "STAFF", "ACTIVE");

            assertThrows(SQLException.class, () -> insertFactor(c, account, "EMAIL_OTP", "'hash'", "null"));
            c.rollback();
        }
    }

    @Test
    @DisplayName("T14b two EMAIL_OTP factors for one account are refused")
    void t14b_oneFactorPerType() throws SQLException {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            UUID account = insertAccount(c, "STAFF", "ACTIVE");
            insertFactor(c, account, "EMAIL_OTP", "null", "null");

            assertThrows(SQLException.class, () -> insertFactor(c, account, "EMAIL_OTP", "null", "null"));
            c.rollback();
        }
    }

    @Test
    @DisplayName("T14c STAFF in PENDING is refused, PASSENGER in PENDING is accepted")
    void t14c_onlyPassengerMayBePending() throws SQLException {
        try (Connection c = connection()) {
            c.setAutoCommit(false);

            UUID passenger = insertAccount(c, "PASSENGER", "PENDING");
            assertThat(passenger).isNotNull();
            assertThrows(SQLException.class, () -> insertAccount(c, "STAFF", "PENDING"));
            c.rollback();
        }
    }

    @Test
    @DisplayName("T14d deleting an account deletes its factor")
    void t14d_factorCascadesWithAccount() throws SQLException {
        try (Connection c = connection(); Statement s = c.createStatement()) {
            c.setAutoCommit(false);
            UUID account = insertAccount(c, "PASSENGER", "PENDING");
            insertFactor(c, account, "EMAIL_OTP", "null", "null");

            s.execute("DELETE FROM tblUserAccount WHERE UserAccountId = '" + account + "'");

            assertThat(count(c, "SELECT count(*) FROM tblMfaFactor WHERE UserAccountId = '" + account + "'")).isZero();
            c.rollback();
        }
    }

    @Test
    @DisplayName("T97a two verified EMAIL_OTP factors with one address on two accounts are refused (23505)")
    void t97a_verifiedAddressIsUnique() throws SQLException {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            insertAddress(c, insertAccount(c, "PASSENGER", "ACTIVE"), "EMAIL_OTP", "trung@unipass.test", true);
            UUID other = insertAccount(c, "PASSENGER", "ACTIVE");

            SQLException failure = assertThrows(SQLException.class,
                    () -> insertAddress(c, other, "EMAIL_OTP", "trung@unipass.test", true));

            assertThat(failure.getSQLState()).isEqualTo("23505"); // B46
            assertThat(failure.getMessage()).contains("ux_tblmfafactor_verifieddestination");
            c.rollback();
        }
    }

    @Test
    @DisplayName("T97b-d verified + unverified, two unverified, and EMAIL_OTP + SMS_OTP with one address are accepted")
    void t97b_onlyVerifiedSameTypeIsUnique() throws SQLException {
        try (Connection c = connection()) {
            c.setAutoCommit(false);
            insertAddress(c, insertAccount(c, "PASSENGER", "ACTIVE"), "EMAIL_OTP", "b@unipass.test", true);
            insertAddress(c, insertAccount(c, "PASSENGER", "PENDING"), "EMAIL_OTP", "b@unipass.test", false);
            insertAddress(c, insertAccount(c, "PASSENGER", "PENDING"), "EMAIL_OTP", "c@unipass.test", false);
            insertAddress(c, insertAccount(c, "PASSENGER", "PENDING"), "EMAIL_OTP", "c@unipass.test", false);
            insertAddress(c, insertAccount(c, "PASSENGER", "ACTIVE"), "EMAIL_OTP", "+84912345678", true);
            insertAddress(c, insertAccount(c, "PASSENGER", "ACTIVE"), "SMS_OTP", "+84912345678", true);

            assertThat(count(c, "SELECT count(*) FROM tblMfaFactor WHERE Destination IN "
                    + "('b@unipass.test', 'c@unipass.test', '+84912345678')")).isEqualTo(6); // B46
            c.rollback();
        }
    }

    @Test
    @DisplayName("T18 unipass_app may read and write tblMfaFactor")
    void t18_appRoleCanWriteFactors() throws SQLException {
        List<String> privileges = column("SELECT p FROM unnest(ARRAY['SELECT','INSERT','UPDATE','DELETE']) p "
                + "WHERE has_table_privilege('unipass_app', 'tblmfafactor', p)");

        assertThat(privileges).containsExactly("SELECT", "INSERT", "UPDATE", "DELETE");
    }

    // ----- helpers -----

    private static Connection connection() throws SQLException {
        return DriverManager.getConnection(testUrl, user, password);
    }

    private static UUID insertAccount(Connection c, String userType, String status) throws SQLException {
        UUID id = UUID.randomUUID();
        try (Statement s = c.createStatement()) {
            s.execute("INSERT INTO tblUserAccount (UserAccountId, UserType, LoginIdentifier, Status, CreatedBy, UpdatedBy) "
                    + "VALUES ('" + id + "', '" + userType + "', 'iam-test-" + id + "', '" + status + "', '" + SYSTEM
                    + "', '" + SYSTEM + "')");
        }
        return id;
    }

    private static void insertFactor(Connection c, UUID account, String type, String otpHash, String otpExpiresAt)
            throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute("INSERT INTO tblMfaFactor (MfaFactorId, UserAccountId, FactorType, OtpHash, OtpExpiresAt, CreatedBy, UpdatedBy) "
                    + "VALUES ('" + UUID.randomUUID() + "', '" + account + "', '" + type + "', " + otpHash + ", "
                    + otpExpiresAt + ", '" + SYSTEM + "', '" + SYSTEM + "')");
        }
    }

    private static void insertAddress(Connection c, UUID account, String type, String destination, boolean verified)
            throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute("INSERT INTO tblMfaFactor (MfaFactorId, UserAccountId, FactorType, Destination, IsVerified, CreatedBy, UpdatedBy) "
                    + "VALUES ('" + UUID.randomUUID() + "', '" + account + "', '" + type + "', '" + destination + "', "
                    + verified + ", '" + SYSTEM + "', '" + SYSTEM + "')");
        }
    }

    private static long count(String sql) throws SQLException {
        try (Connection c = connection()) {
            return count(c, sql);
        }
    }

    private static long count(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            return r.getLong(1);
        }
    }

    private static List<String> column(String sql) throws SQLException {
        return rows(sql).stream().map(row -> row.get(0)).toList();
    }

    private static List<List<String>> rows(String sql) throws SQLException {
        try (Connection c = connection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            int columns = r.getMetaData().getColumnCount();
            List<List<String>> result = new ArrayList<>();
            while (r.next()) {
                List<String> row = new ArrayList<>();
                for (int i = 1; i <= columns; i++) {
                    row.add(r.getString(i));
                }
                result.add(row);
            }
            return result;
        }
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
