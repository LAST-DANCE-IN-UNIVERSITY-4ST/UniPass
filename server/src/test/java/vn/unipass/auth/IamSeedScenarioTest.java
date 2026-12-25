package vn.unipass.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.UniPassApplication;
import vn.unipass.database.StaffSeeder;

/** UNI-13 TEST.md slice 0: seed (T6–T12) and startup failures (T13, T14). */
class IamSeedScenarioTest extends AuthScenarioSupport {

    @Autowired
    StaffSeeder staffSeeder;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    @DisplayName("T6 seeded roles and organization scopes (UP-IAM-15, srs-01 §3.3)")
    void t6_rolesSeeded() {
        JdbcTemplate db = admin();

        List<String> roles = db.queryForList("select RoleCode from tblRole order by RoleCode", String.class);
        List<String> organizationScoped = db.queryForList(
                "select RoleCode from tblRole where RoleScopeType = 'ORGANIZATION' order by RoleCode", String.class);

        assertThat(roles).containsExactlyInAnyOrder("SYS_ADMIN", "ORG_ADMIN", "PASSENGER", "OPERATOR_STAFF", "OPERATOR_MANAGER",
                "OPERATOR_ACCOUNTANT", "CLEARING_OPERATOR", "CLEARING_APPROVER", "REGULATOR_APPROVER", "FINANCE_VIEWER",
                "FINANCE_APPROVER", "SUPPORT_AGENT", "AUDITOR", "AI_TRAINER", "AI_APPROVER"); // FINANCE_APPROVER: UNI-64 Q10, Q93; AI_TRAINER, AI_APPROVER: UNI-97 Q33, Q39
        assertThat(organizationScoped).containsExactlyInAnyOrder("OPERATOR_STAFF", "OPERATOR_MANAGER", "OPERATOR_ACCOUNTANT", "ORG_ADMIN");
        assertThat(db.queryForObject("select DataScope from tblRole where RoleCode = 'OPERATOR_MANAGER'", String.class))
                .isEqualTo("OWN_ORGANIZATION");
    }

    @Test
    @DisplayName("T7 admin permissions, FINANCE_VIEWER read access to settlements and dashboard statistics, sensitive permissions (01 §7)")
    void t7_permissionMatrix() {
        JdbcTemplate db = admin();
        String byRole = "select p.PermissionCode from tblRolePermission rp join tblRole r on r.RoleId = rp.RoleId "
                + "join tblPermission p on p.PermissionId = rp.PermissionId where r.RoleCode = ?";

        List<String> sysAdmin = db.queryForList(byRole, String.class, "SYS_ADMIN");
        List<String> orgAdmin = db.queryForList(byRole, String.class, "ORG_ADMIN");
        List<String> financeViewer = db.queryForList(byRole, String.class, "FINANCE_VIEWER");
        List<String> operatorStaff = db.queryForList(byRole, String.class, "OPERATOR_STAFF");
        List<String> operatorManager = db.queryForList(byRole, String.class, "OPERATOR_MANAGER");
        List<String> aiTrainer = db.queryForList(byRole, String.class, "AI_TRAINER");
        List<String> aiApprover = db.queryForList(byRole, String.class, "AI_APPROVER");
        List<String> sensitive = db.queryForList("select PermissionCode from tblPermission where IsSensitive", String.class);

        // AI:READ and AI:MANAGE: UNI-91 Q41 (V51), the "Mô hình AI" screen. They are not money permissions and are not sensitive.
        assertThat(sysAdmin).containsExactlyInAnyOrder("STAFF:READ", "STAFF:CREATE", "STAFF:UPDATE", "USER_ROLE:ASSIGN",
                "AI:READ", "AI:MANAGE", "RIDE:READ");
        assertThat(orgAdmin).containsExactlyInAnyOrder("STAFF:READ", "STAFF:CREATE", "STAFF:UPDATE", "USER_ROLE:ASSIGN");
        assertThat(financeViewer).containsExactlyInAnyOrder("SETTLEMENT:READ", "RIDE:READ");
        // UNI-97 V52 (Q19, Q33, Q39 a): staff review alerts, the trainer trains, a different approver promotes; SYS_ADMIN has no AI:MODEL_PROMOTE.
        assertThat(operatorStaff).contains("GATE:TAP", "AI:FRAUD_REVIEW").doesNotContain("RIDE:READ");
        assertThat(operatorManager).containsExactlyInAnyOrder("RIDE:READ", "AI:FRAUD_REVIEW");
        assertThat(aiTrainer).containsExactlyInAnyOrder("AI:READ", "AI:MODEL_TRAIN");
        assertThat(aiApprover).containsExactlyInAnyOrder("AI:READ", "AI:MODEL_PROMOTE");
        assertThat(sysAdmin).doesNotContain("AI:MODEL_PROMOTE");
        // FRAUD:VIEW is sensitive since V23 (UNI-100, module Đo); SETTLEMENT:VOID since V42 (UNI-88).
        assertThat(sensitive).containsExactlyInAnyOrder("SETTLEMENT:APPROVE", "FAREPOLICY:MANAGE", "FRAUD:VIEW", "SETTLEMENT:VOID", "AI:FRAUD_REVIEW"); // AI:FRAUD_REVIEW: V52 (UNI-97)
    }

    @Test
    @DisplayName("T8 SYSTEM account: SERVICE, 'system', DISABLED, no password (UP-IAM-06, Q69)")
    void t8_systemAccount() {
        Map<String, Object> system = admin().queryForMap("select * from tblUserAccount where UserAccountId = ?", SYSTEM_ID);

        assertThat(system.get("usertype")).isEqualTo("SERVICE");
        assertThat(String.valueOf(system.get("loginidentifier"))).isEqualTo("system");
        assertThat(system.get("status")).isEqualTo("DISABLED");
        assertThat(system.get("passwordhash")).isNull();
    }

    @Test
    @DisplayName("T9 five organizations and staff with profile, EMAIL_OTP factor and role (srs-01 §3.3, Q58, Q59b, Q78)")
    void t9_organizationsAndStaff() {
        JdbcTemplate db = admin();

        List<String> organizations = db.queryForList("select OrganizationCode from tblOrganization", String.class);
        List<String> settlementParties = db.queryForList(
                "select OrganizationCode from tblOrganization where IsSettlementParty", String.class);
        List<Map<String, Object>> staff = db.queryForList(
                "select a.LoginIdentifier, a.Status, s.StaffCode, o.OrganizationCode, f.FactorType, f.Destination, "
                        + "r.RoleCode, r.RoleScopeType, ur.OrganizationId, s.OrganizationId as StaffOrganizationId "
                        + "from tblUserAccount a join tblStaff s on s.StaffId = a.UserAccountId "
                        + "join tblOrganization o on o.OrganizationId = s.OrganizationId "
                        + "join tblMfaFactor f on f.UserAccountId = a.UserAccountId "
                        + "join tblUserRole ur on ur.UserAccountId = a.UserAccountId join tblRole r on r.RoleId = ur.RoleId "
                        + "where a.UserType = 'STAFF'");

        assertThat(organizations).containsExactlyInAnyOrder("FMC", "SGTVT", "STC", "TRANSERCO", "METRO");
        assertThat(settlementParties).containsExactlyInAnyOrder("TRANSERCO", "METRO");
        assertThat(staff).hasSize(21);
        assertThat(staff).allSatisfy(row -> {
            assertThat(row.get("status")).isEqualTo("ACTIVE");
            assertThat(row.get("factortype")).isEqualTo("EMAIL_OTP");
            assertThat(row.get("destination")).isEqualTo(String.valueOf(row.get("loginidentifier")));
        });
        // Five organization admins, plus an accountant, a staff member and a manager at each operator.
        assertThat(staff).filteredOn(row -> "ORGANIZATION".equals(row.get("rolescopetype")))
                .hasSize(11)
                .allSatisfy(row -> assertThat(row.get("organizationid")).isEqualTo(row.get("stafforganizationid")));
        assertThat(staff).filteredOn(row -> "OPERATOR_MANAGER".equals(row.get("rolecode")))
                .extracting(row -> row.get("organizationcode")).containsExactlyInAnyOrder("TRANSERCO", "METRO");
        assertThat(staff).filteredOn(row -> "GLOBAL".equals(row.get("rolescopetype")))
                .hasSize(10) // 8 plus fmc.ai-trainer and fmc.ai-approver (UNI-97 Q33)
                .allSatisfy(row -> assertThat(row.get("organizationid")).isNull());
        assertThat(staff).extracting(row -> row.get("staffcode") + " " + row.get("loginidentifier") + " " + row.get("rolecode"))
                .containsExactlyInAnyOrder(
                        "FMC-001 " + seedEmail("fmc.sys-admin") + " SYS_ADMIN",
                        "FMC-002 " + seedEmail("fmc.org-admin") + " ORG_ADMIN",
                        "FMC-003 " + seedEmail("fmc.clearing-operator") + " CLEARING_OPERATOR",
                        "FMC-004 " + seedEmail("fmc.clearing-approver") + " CLEARING_APPROVER",
                        "FMC-005 " + seedEmail("fmc.support-agent") + " SUPPORT_AGENT",
                        "FMC-006 " + seedEmail("fmc.auditor") + " AUDITOR",
                        "FMC-007 " + seedEmail("fmc.ai-trainer") + " AI_TRAINER", // UNI-97 Q33
                        "FMC-008 " + seedEmail("fmc.ai-approver") + " AI_APPROVER",
                        "SGTVT-001 " + seedEmail("sgtvt.org-admin") + " ORG_ADMIN",
                        "SGTVT-002 " + seedEmail("sgtvt.regulator-approver") + " REGULATOR_APPROVER",
                        "STC-001 " + seedEmail("stc.org-admin") + " ORG_ADMIN",
                        "STC-002 " + seedEmail("stc.finance-viewer") + " FINANCE_VIEWER",
                        "STC-003 " + seedEmail("stc.finance-approver") + " FINANCE_APPROVER", // UNI-64 Q10, Q93e
                        "TRANSERCO-001 " + seedEmail("transerco.org-admin") + " ORG_ADMIN",
                        "TRANSERCO-002 " + seedEmail("transerco.operator-accountant") + " OPERATOR_ACCOUNTANT",
                        "TRANSERCO-003 " + seedEmail("transerco.operator-staff") + " OPERATOR_STAFF",
                        "TRANSERCO-004 " + seedEmail("transerco.operator-manager") + " OPERATOR_MANAGER",
                        "METRO-001 " + seedEmail("metro.org-admin") + " ORG_ADMIN",
                        "METRO-002 " + seedEmail("metro.operator-accountant") + " OPERATOR_ACCOUNTANT",
                        "METRO-003 " + seedEmail("metro.operator-staff") + " OPERATOR_STAFF",
                        "METRO-004 " + seedEmail("metro.operator-manager") + " OPERATOR_MANAGER");
    }

    @Test
    @DisplayName("T10 seed password hashes are BCrypt of SEED_STAFF_PASSWORD, never the raw value (UP-IAM-02)")
    void t10_seedPasswordsAreBcrypt() {
        List<String> hashes = admin().queryForList(
                "select PasswordHash from tblUserAccount where UserType = 'STAFF'", String.class);

        assertThat(hashes).hasSize(21).allSatisfy(hash -> {
            assertThat(hash).startsWith("$2").isNotEqualTo(seedPassword());
            assertThat(bcrypt.matches(seedPassword(), hash)).isTrue();
        });
    }

    @Test
    @DisplayName("T11 no seed password and no BCrypt hash in migrations or main Java sources (UP-IAM-17)")
    void t11_noPasswordInSources() throws IOException {
        List<Path> roots = List.of(Path.of("src", "main", "resources", "db", "migration"), Path.of("src", "main", "java"));
        List<String> offending;
        try (Stream<Path> files = roots.stream().flatMap(root -> walk(root))) {
            offending = files.filter(Files::isRegularFile)
                    .filter(file -> {
                        String text = read(file);
                        return text.contains(seedPassword()) || text.matches("(?s).*\\$2[aby]\\$\\d\\d\\$.*");
                    })
                    .map(Path::toString)
                    .toList();
        }

        assertThat(offending).isEmpty();
    }

    @Test
    @DisplayName("T12 running the seeder again keeps staff and does not overwrite a changed password (Q77 (2))")
    void t12_seederIsIdempotent() {
        JdbcTemplate db = admin();
        UUID fmc001 = accountId(seedEmail(FMC_001));
        db.update("update tblUserAccount set PasswordHash = 'changed-by-t12' where UserAccountId = ?", fmc001);

        staffSeeder.run();

        assertThat(db.queryForObject("select count(*) from tblUserAccount where UserType = 'STAFF'", Integer.class))
                .isEqualTo(21);
        assertThat(db.queryForObject("select PasswordHash from tblUserAccount where UserAccountId = ?", String.class, fmc001))
                .isEqualTo("changed-by-t12");
    }

    @Test
    @Transactional
    void existingManagerLoginGetsOneGrantWithoutChangingCredentialsOrStaffCode() {
        String email = seedEmail("transerco.operator-manager");
        UUID manager = accountId(email);
        jdbc.update("update tblStaff set StaffCode = 'TRANSERCO-099' where StaffId = ?", manager);
        jdbc.update("update tblUserAccount set PasswordHash = 'existing-hash' where UserAccountId = ?", manager);
        jdbc.update("delete from tblUserRole where UserAccountId = ?", manager);

        staffSeeder.run();
        staffSeeder.run();

        assertThat(jdbc.queryForObject("select PasswordHash from tblUserAccount where LoginIdentifier = ?::citext", String.class, email))
                .isEqualTo("existing-hash");
        assertThat(jdbc.queryForObject("select StaffCode from tblStaff where StaffId = ?", String.class, manager))
                .isEqualTo("TRANSERCO-099");
        assertThat(jdbc.queryForList("select r.RoleCode from tblUserRole ur join tblRole r on r.RoleId = ur.RoleId "
                + "join tblStaff s on s.StaffId = ur.UserAccountId and s.OrganizationId = ur.OrganizationId "
                + "where ur.UserAccountId = ?", String.class, manager)).containsExactly("OPERATOR_MANAGER");
    }

    @Test
    @Transactional
    void managerLoginOutsideItsOperatorIsNotPromoted() {
        UUID manager = accountId(seedEmail("transerco.operator-manager"));
        jdbc.update("update tblStaff set OrganizationId = (select OrganizationId from tblOrganization where OrganizationCode = 'METRO') "
                + "where StaffId = ?", manager);
        jdbc.update("delete from tblUserRole where UserAccountId = ?", manager);

        staffSeeder.run();

        assertThat(jdbc.queryForObject("select count(*) from tblUserRole where UserAccountId = ?", Integer.class, manager)).isZero();
    }

    @Test
    @DisplayName("T13 a missing session duration stops the application (UP-IAM-14)")
    void t13_missingDurationStopsStartup() {
        assertThatThrownBy(() -> startup("--unipass.auth.staff-session-idle-timeout="))
                .hasStackTraceContaining("staffSessionIdleTimeout");
    }

    @Test
    @DisplayName("T85 a missing AUTH_STAFF_LOGIN_OTP_ENABLED stops the application (UNI-76 Q2a)")
    void t85_missingStaffOtpFlagStopsStartup() {
        assertThatThrownBy(() -> startup("--unipass.auth.staff-login-otp-enabled="))
                .hasStackTraceContaining("staffLoginOtpEnabled");
    }

    @Test
    @DisplayName("T14 a missing or weak SEED_STAFF_PASSWORD stops the application (Q77 (3))")
    void t14_badSeedPasswordStopsStartup() {
        assertThatThrownBy(() -> startup("--unipass.seed.staff-password="))
                .hasStackTraceContaining("SEED_STAFF_PASSWORD");
        assertThatThrownBy(() -> startup("--unipass.seed.staff-password=Abcde1!"))
                .hasStackTraceContaining("SEED_STAFF_PASSWORD");
    }

    // Starts a second application on the already migrated test database, on a random port, so only the property
    // under test differs. Command-line arguments outrank application.properties; Flyway is off because the main
    // test context has migrated this database.
    private static void startup(String propertyUnderTest) {
        new SpringApplicationBuilder(UniPassApplication.class)
                .web(WebApplicationType.SERVLET)
                .run("--server.port=0", "--spring.datasource.url=" + databaseUrl() + "?stringtype=unspecified",
                        "--spring.flyway.enabled=false", propertyUnderTest)
                .close();
    }

    private static Stream<Path> walk(Path root) {
        try {
            return Files.walk(root);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
