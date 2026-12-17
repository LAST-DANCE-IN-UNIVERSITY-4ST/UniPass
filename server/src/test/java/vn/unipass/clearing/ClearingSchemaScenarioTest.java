package vn.unipass.clearing;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.auth.AuthScenarioSupport;
import vn.unipass.entity.ApprovalPolicy;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.entity.SettlementLine;
import vn.unipass.entity.SettlementRun;
import vn.unipass.entity.StatementEvidence;
import vn.unipass.enums.ApprovalAppliesWhen;
import vn.unipass.enums.ApprovalDecision;
import vn.unipass.enums.FundingSource;
import vn.unipass.enums.OperatorStatementStatus;
import vn.unipass.enums.RevenueClass;
import vn.unipass.enums.SettlementDirection;
import vn.unipass.enums.SettlementPeriodType;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.enums.SettlementRunType;
import vn.unipass.repository.ApprovalPolicyRepository;
import vn.unipass.repository.OperatorStatementRepository;
import vn.unipass.repository.SettlementApprovalRepository;
import vn.unipass.repository.SettlementLineRepository;
import vn.unipass.repository.SettlementRunRepository;
import vn.unipass.repository.StatementEvidenceRepository;

/**
 * UNI-64 TEST.md T2–T37: the V20 clearing schema, its seed and its locks on the whole application over a fresh database
 * (Flyway V01–V20, StaffSeeder, ddl-auto=validate). Each SQL case runs in one JDBC transaction that is rolled back, so
 * the locks never get in the way of cleaning up. Trigger refusals are SQLSTATE P0001 with the trigger's message.
 */
class ClearingSchemaScenarioTest extends AuthScenarioSupport {

    private static final String TRANSERCO_ACCOUNTANT = "transerco.operator-accountant";
    private static final String HASH = "a".repeat(64);
    // Fixture amount: the metro share of the locked 300,000 VND example (00-danh-gia-va-pham-vi.md §5).
    private static final long AMOUNT = 216_585;
    // Fixed decision and upload time, so no test reads the real clock (unit-test.md §4).
    private static final OffsetDateTime FIXED_TIME = OffsetDateTime.parse("2026-10-31T10:00:00+07:00");

    @Autowired
    SettlementRunRepository settlementRunRepository;

    @Autowired
    OperatorStatementRepository operatorStatementRepository;

    @Autowired
    SettlementLineRepository settlementLineRepository;

    @Autowired
    SettlementApprovalRepository settlementApprovalRepository;

    @Autowired
    ApprovalPolicyRepository approvalPolicyRepository;

    @Autowired
    StatementEvidenceRepository statementEvidenceRepository;

    @Autowired
    EntityManager entityManager;

    UUID maker;
    UUID accountant;
    UUID approver;
    int transerco;
    int metro;
    short level1Policy;

    @BeforeEach
    void loadSeedIds() {
        JdbcTemplate db = admin();
        maker = accountId(seedEmail(FMC_003));
        accountant = accountId(seedEmail(TRANSERCO_ACCOUNTANT));
        approver = accountId(seedEmail(FMC_004));
        transerco = db.queryForObject("select OrganizationId from tblOrganization where OrganizationCode = 'TRANSERCO'", Integer.class);
        metro = db.queryForObject("select OrganizationId from tblOrganization where OrganizationCode = 'METRO'", Integer.class);
        level1Policy = db.queryForObject(
                "select ApprovalPolicyId from tblApprovalPolicy where RequiredRoleCode = 'CLEARING_APPROVER'", Short.class);
    }

    // ----- seed and mapping -----

    @Test
    @DisplayName("T2 the application starts with ddl-auto=validate and every clearing entity reads its table (B18)")
    void t2_entitiesMatchTheSchema() {
        List<Long> emptyTables = List.of(settlementRunRepository.count(), operatorStatementRepository.count(),
                settlementLineRepository.count(), settlementApprovalRepository.count(), statementEvidenceRepository.count());

        assertThat(emptyTables).containsOnly(0L);
        assertThat(approvalPolicyRepository.count()).isEqualTo(3L); // 08 §4.11 seed
    }

    @Test
    @DisplayName("T3 three approval policy rows of 08 §4.11, created by SYSTEM (UP-CLR-28, Q93e, Q100d)")
    void t3_approvalPolicySeed() {
        List<String> rows = admin().queryForList("select PolicyCode || '|' || StepNo || '|' || RequiredRoleCode || '|' "
                + "|| RequiredOrganizationType || '|' || IsMandatory || '|' || AppliesWhen || '|' || CreatedBy || '|' || UpdatedBy "
                + "from tblApprovalPolicy order by StepNo, ApprovalPolicyId", String.class);

        assertThat(rows).containsExactly(
                "SETTLEMENT_DUAL_CONTROL|1|CLEARING_APPROVER|CLEARING_CENTER|true|ALWAYS|" + SYSTEM_ID + "|" + SYSTEM_ID,
                "SETTLEMENT_DUAL_CONTROL|2|REGULATOR_APPROVER|REGULATOR|true|ALWAYS|" + SYSTEM_ID + "|" + SYSTEM_ID,
                "SETTLEMENT_DUAL_CONTROL|2|FINANCE_APPROVER|FINANCE_AUTHORITY|true|HAS_SUBSIDY|" + SYSTEM_ID + "|" + SYSTEM_ID);
    }

    @Test
    @DisplayName("T4 twelve roles; FINANCE_APPROVER is GLOBAL/ALL with SETTLEMENT:READ and SETTLEMENT:APPROVE (UP-IAM-15, 01 §7)")
    void t4_financeApproverRole() {
        JdbcTemplate db = admin();

        Integer roles = db.queryForObject("select count(*) from tblRole", Integer.class);
        List<String> scope = db.queryForList(
                "select RoleScopeType || '|' || DataScope from tblRole where RoleCode = 'FINANCE_APPROVER'", String.class);
        List<String> permissions = db.queryForList("select p.PermissionCode from tblRolePermission rp "
                + "join tblRole r on r.RoleId = rp.RoleId join tblPermission p on p.PermissionId = rp.PermissionId "
                + "where r.RoleCode = 'FINANCE_APPROVER'", String.class);

        assertThat(roles).isEqualTo(14); // 01 §7 dòng 404, Q93; 12 + AI_TRAINER, AI_APPROVER (UNI-97 Q33)
        assertThat(scope).containsExactly("GLOBAL|ALL"); // 01 §7 dòng 371
        assertThat(permissions).containsExactlyInAnyOrder("SETTLEMENT:READ", "SETTLEMENT:APPROVE"); // 01 §7 dòng 393
    }

    @Test
    @DisplayName("T5 STC-003 is the finance approver of STC; seventeen staff (srs-01 §3.3, Q93e)")
    void t5_financeApproverStaff() {
        JdbcTemplate db = admin();

        Map<String, Object> stc003 = db.queryForMap("select o.OrganizationCode, s.JobTitle, a.LoginIdentifier, r.RoleCode, "
                + "ur.OrganizationId as GrantOrganizationId from tblStaff s "
                + "join tblUserAccount a on a.UserAccountId = s.StaffId "
                + "join tblOrganization o on o.OrganizationId = s.OrganizationId "
                + "join tblUserRole ur on ur.UserAccountId = s.StaffId join tblRole r on r.RoleId = ur.RoleId "
                + "where s.StaffCode = 'STC-003'");
        Integer staff = db.queryForObject("select count(*) from tblStaff", Integer.class);

        assertThat(stc003).containsEntry("organizationcode", "STC")
                .containsEntry("jobtitle", "Người duyệt trợ giá")
                .containsEntry("rolecode", "FINANCE_APPROVER")
                .containsEntry("grantorganizationid", null); // GLOBAL role: no organization on the grant
        assertThat(String.valueOf(stc003.get("loginidentifier"))).isEqualTo(seedEmail("stc.finance-approver"));
        assertThat(staff).isEqualTo(19);
    }

    // ----- checks and unique keys -----

    @Test
    @DisplayName("T6a a run can be LEVEL_1_APPROVED (Q96)")
    void t6a_level1ApprovedIsAccepted() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "PENDING_APPROVAL", 1);

            execute(c, "update tblSettlementRun set Status = 'LEVEL_1_APPROVED' where SettlementRunId = '" + run + "'");

            assertThat(text(c, "select Status from tblSettlementRun where SettlementRunId = '" + run + "'"))
                    .isEqualTo("LEVEL_1_APPROVED");
        });
    }

    @Test
    @DisplayName("T6b a run cannot be FINALIZED (Q97)")
    void t6b_finalizedIsRejected() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "PENDING_APPROVAL", 1);

            SQLException failure = failure(c,
                    "update tblSettlementRun set Status = 'FINALIZED' where SettlementRunId = '" + run + "'");

            assertThat(failure.getSQLState()).isEqualTo("23514");
        });
    }

    @Test
    @DisplayName("T7 a second REGULAR run for the same month is refused (UP-CLR-17)")
    void t7_secondRegularRunIsRefused() throws Exception {
        inRolledBackTransaction(c -> {
            insertRun(c, "REGULAR", "DRAFT", 1);

            SQLException failure = failure(c, runInsert(UUID.randomUUID(), "REGULAR", "DRAFT", 1));

            assertThat(failure.getSQLState()).isEqualTo("23505");
        });
    }

    @Test
    @DisplayName("T8 once the first run is VOID, a new REGULAR run for the same month is accepted (B2)")
    void t8_regularRunAfterVoidIsAccepted() throws Exception {
        inRolledBackTransaction(c -> {
            insertRun(c, "REGULAR", "VOID", 1);

            insertRun(c, "REGULAR", "DRAFT", 1);

            assertThat(text(c, "select count(*) from tblSettlementRun where PeriodStart = date '2026-10-01'")).isEqualTo("2");
        });
    }

    @Test
    @DisplayName("T9 one statement per organization and run version (UP-CLR-14, B6)")
    void t9_oneStatementPerOrganizationAndVersion() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            insertStatement(c, run, 1, transerco, "DRAFT");
            execute(c, "update tblSettlementRun set RunVersion = 2 where SettlementRunId = '" + run + "'");
            insertStatement(c, run, 2, transerco, "DRAFT");
            String acceptedVersions = text(c, "select count(*) from tblOperatorStatement where SettlementRunId = '" + run + "'");

            SQLException failure = failure(c, statementInsert(UUID.randomUUID(), run, 2, transerco, "DRAFT", null, null));

            assertThat(acceptedVersions).isEqualTo("2");
            assertThat(failure.getSQLState()).isEqualTo("23505");
        });
    }

    @Test
    @DisplayName("T10 a CONFIRMED statement needs who and when (08 §4.10)")
    void t10_confirmedNeedsConfirmer() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            UUID statement = insertStatement(c, run, 1, transerco, "DRAFT");

            SQLException failure = failure(c,
                    "update tblOperatorStatement set Status = 'CONFIRMED' where OperatorStatementId = '" + statement + "'");

            assertThat(failure.getSQLState()).isEqualTo("23514");
        });
    }

    @Test
    @DisplayName("T11 a DISPUTED statement needs a reason (UP-CLR-13, 08 §4.10)")
    void t11_disputedNeedsReason() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            UUID statement = insertStatement(c, run, 1, transerco, "DRAFT");

            SQLException failure = failure(c, "update tblOperatorStatement set Status = 'DISPUTED', ConfirmedBy = '" + accountant
                    + "', ConfirmedAt = now() where OperatorStatementId = '" + statement + "'");

            assertThat(failure.getSQLState()).isEqualTo("23514");
        });
    }

    @Test
    @DisplayName("T12 StatementNo of version 11 (31 characters) is stored (UP-CLR-23, Q4)")
    void t12_longStatementNoIsStored() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 11);
            UUID statement = UUID.randomUUID();
            String sql = statementInsert(statement, run, 11, transerco, "DRAFT", null, null)
                    .replace("'NO-" + statement + "'", "'CLR-20261001-001-TRANSERCO-V11'");

            execute(c, sql);

            assertThat(text(c, "select StatementNo from tblOperatorStatement where OperatorStatementId = '" + statement + "'"))
                    .isEqualTo("CLR-20261001-001-TRANSERCO-V11");
        });
    }

    @Test
    @DisplayName("T13 a REJECTED approval needs a comment (UP-CLR-22, Q84)")
    void t13_rejectionNeedsComment() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "PENDING_APPROVAL", 1);

            SQLException failure = failure(c, approvalInsert(run, level1Policy, 1, 1, "REJECTED", null));

            assertThat(failure.getSQLState()).isEqualTo("23514");
        });
    }

    @Test
    @DisplayName("T14 one APPROVED decision per run, version and policy row (UP-CLR-28, Q100b)")
    void t14_secondApprovalOfSamePolicyRowIsRefused() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "PENDING_APPROVAL", 1);
            execute(c, approvalInsert(run, level1Policy, 1, 1, "APPROVED", null));

            SQLException failure = failure(c, approvalInsert(run, level1Policy, 1, 1, "APPROVED", null));

            assertThat(failure.getSQLState()).isEqualTo("23505");
        });
    }

    @Test
    @DisplayName("T15 the same policy row may be approved again on a new run version (B10)")
    void t15_approvalOnNewVersionIsAccepted() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "PENDING_APPROVAL", 1);
            execute(c, approvalInsert(run, level1Policy, 1, 1, "APPROVED", null));
            // Rejected, then recalculated as version 2 (UP-CLR-22): the version moves only once the run left approval (Q14).
            execute(c, "update tblSettlementRun set Status = 'REJECTED' where SettlementRunId = '" + run + "'");
            execute(c, "update tblSettlementRun set Status = 'DRAFT', RunVersion = 2 where SettlementRunId = '" + run + "'");

            execute(c, approvalInsert(run, level1Policy, 1, 2, "APPROVED", null));

            assertThat(text(c, "select count(*) from tblSettlementApproval where SettlementRunId = '" + run + "'")).isEqualTo("2");
        });
    }

    @Test
    @DisplayName("T16 an approval's StepNo must be its policy row's step (Q8a)")
    void t16_stepMustMatchPolicyRow() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "PENDING_APPROVAL", 1);

            SQLException failure = failure(c, approvalInsert(run, level1Policy, 2, 1, "APPROVED", null));

            assertThat(failure.getSQLState()).isEqualTo("23503");
        });
    }

    @Test
    @DisplayName("T17 evidence of 0 bytes is refused (Q7)")
    void t17_emptyEvidenceIsRefused() throws Exception {
        inRolledBackTransaction(c -> {
            UUID statement = insertStatement(c, insertRun(c, "REGULAR", "CALCULATED", 1), 1, transerco, "DRAFT");

            SQLException failure = failure(c, evidenceInsert(statement, 0, "application/pdf", "evidence/t17.pdf"));

            assertThat(failure.getSQLState()).isEqualTo("23514");
        });
    }

    @Test
    @DisplayName("T18 an old Word evidence file (application/msword) is refused; DOCX, XLSX, CSV are allowed since V26 (UNI-73 Q5)")
    void t18_wordEvidenceIsRefused() throws Exception {
        inRolledBackTransaction(c -> {
            UUID statement = insertStatement(c, insertRun(c, "REGULAR", "CALCULATED", 1), 1, transerco, "DRAFT");

            // V26 widened ContentType to varchar(100) for the DOCX type name; the old binary Word type is still not allowed.
            SQLException failure = failure(c, evidenceInsert(statement, 1024, "application/msword", "evidence/t18.doc"));

            assertThat(failure.getSQLState()).isEqualTo("23514");
        });
    }

    @Test
    @DisplayName("T19 two evidence rows cannot share a storage key (08 §4.14)")
    void t19_storageKeyIsUnique() throws Exception {
        inRolledBackTransaction(c -> {
            UUID statement = insertStatement(c, insertRun(c, "REGULAR", "CALCULATED", 1), 1, transerco, "DRAFT");
            execute(c, evidenceInsert(statement, 1024, "application/pdf", "evidence/t19.pdf"));

            SQLException failure = failure(c, evidenceInsert(statement, 2048, "image/png", "evidence/t19.pdf"));

            assertThat(failure.getSQLState()).isEqualTo("23505");
        });
    }

    // ----- locks after approval (B15, Q2, Q2b, Q2c, Q12) -----

    @Test
    @DisplayName("T20 the totals of an APPROVED run cannot change (UP-CLR-08, Q2)")
    void t20_approvedRunTotalsAreLocked() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c, "update tblSettlementRun set TotalGrossRevenueVnd = TotalGrossRevenueVnd + 1 "
                    + "where SettlementRunId = '" + f.run() + "'");

            assertRefused(failure, "its figures cannot change");
        });
    }

    @Test
    @DisplayName("T21 an APPROVED run takes a note and moves on to PAYOUT_IN_PROGRESS, then CLOSED (Q2)")
    void t21_approvedRunMovesForward() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            execute(c, "update tblSettlementRun set Notes = 'Đã gửi Kho bạc' where SettlementRunId = '" + f.run() + "'");
            execute(c, "update tblSettlementRun set Status = 'PAYOUT_IN_PROGRESS' where SettlementRunId = '" + f.run() + "'");
            execute(c, "update tblSettlementRun set Status = 'CLOSED' where SettlementRunId = '" + f.run() + "'");

            assertThat(text(c, "select Status || '|' || Notes from tblSettlementRun where SettlementRunId = '" + f.run() + "'"))
                    .isEqualTo("CLOSED|Đã gửi Kho bạc");
        });
    }

    @Test
    @DisplayName("T22 an APPROVED run cannot go back to DRAFT (Q2)")
    void t22_approvedRunCannotGoBack() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c,
                    "update tblSettlementRun set Status = 'DRAFT' where SettlementRunId = '" + f.run() + "'");

            assertRefused(failure, "cannot move from APPROVED to DRAFT");
        });
    }

    @Test
    @DisplayName("T23 an APPROVED run cannot be deleted (Q2b)")
    void t23_approvedRunCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c, "delete from tblSettlementRun where SettlementRunId = '" + f.run() + "'");

            assertRefused(failure, "cannot be deleted");
        });
    }

    @Test
    @DisplayName("T24 the amounts of a statement of an APPROVED run cannot change (Q2)")
    void t24_approvedStatementAmountsAreLocked() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c, "update tblOperatorStatement set GrossRevenueVnd = GrossRevenueVnd + 1, "
                    + "NetPayableVnd = NetPayableVnd + 1 where OperatorStatementId = '" + f.statement() + "'");

            assertRefused(failure, "its figures cannot change");
        });
    }

    @Test
    @DisplayName("T25 a statement of an APPROVED run moves CONFIRMED → FINAL → PAYOUT_SCHEDULED → PAID (Q2c)")
    void t25_approvedStatementMovesForward() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            execute(c, "update tblOperatorStatement set Status = 'FINAL' where OperatorStatementId = '" + f.statement() + "'");
            execute(c, "update tblOperatorStatement set Status = 'PAYOUT_SCHEDULED' where OperatorStatementId = '" + f.statement() + "'");
            execute(c, "update tblOperatorStatement set Status = 'PAID' where OperatorStatementId = '" + f.statement() + "'");

            assertThat(text(c, "select Status from tblOperatorStatement where OperatorStatementId = '" + f.statement() + "'"))
                    .isEqualTo("PAID");
        });
    }

    @Test
    @DisplayName("T26 a FINAL statement cannot become DISPUTED (Q2c)")
    void t26_finalStatementCannotBeDisputed() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);
            execute(c, "update tblOperatorStatement set Status = 'FINAL' where OperatorStatementId = '" + f.statement() + "'");

            SQLException failure = failure(c,
                    "update tblOperatorStatement set Status = 'DISPUTED' where OperatorStatementId = '" + f.statement() + "'");

            assertRefused(failure, "cannot move from FINAL to DISPUTED");
        });
    }

    @Test
    @DisplayName("T27 a statement of an APPROVED run cannot be deleted (Q2b)")
    void t27_approvedStatementCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c,
                    "delete from tblOperatorStatement where OperatorStatementId = '" + f.statement() + "'");

            assertRefused(failure, "cannot be deleted");
        });
    }

    @Test
    @DisplayName("T28a a line of an APPROVED run cannot change (Q2)")
    void t28a_approvedLineCannotChange() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c,
                    "update tblSettlementLine set AmountVnd = AmountVnd + 1 where SettlementLineId = " + f.line());

            assertRefused(failure, "belongs to an approved run");
        });
    }

    @Test
    @DisplayName("T28b a line of an APPROVED run cannot be deleted (Q2)")
    void t28b_approvedLineCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c, "delete from tblSettlementLine where SettlementLineId = " + f.line());

            assertRefused(failure, "belongs to an approved run");
        });
    }

    @Test
    @DisplayName("T37a no statement can be added to an APPROVED run (Q12)")
    void t37a_noStatementAddedToApprovedRun() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c, statementInsert(UUID.randomUUID(), f.run(), 1, metro, "DRAFT", null, null));

            assertRefused(failure, "cannot be added to an approved run");
        });
    }

    @Test
    @DisplayName("T37b no line can be added to an APPROVED run (Q12)")
    void t37b_noLineAddedToApprovedRun() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c, lineInsert(f.run(), 1, metro));

            assertRefused(failure, "cannot be added to an approved run");
        });
    }

    // ----- locks on an earlier version (B16, Q3) -----

    @Test
    @DisplayName("T29a a statement of an earlier version becomes SUPERSEDED and keeps its amount and reason (UP-CLR-20)")
    void t29a_earlierStatementBecomesSuperseded() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);

            execute(c, "update tblOperatorStatement set Status = 'SUPERSEDED' where OperatorStatementId = '" + f.statement() + "'");

            assertThat(text(c, "select Status || '|' || GrossRevenueVnd || '|' || ConfirmComment || '|' || ConfirmedBy "
                    + "from tblOperatorStatement where OperatorStatementId = '" + f.statement() + "'"))
                    .isEqualTo("SUPERSEDED|" + AMOUNT + "|Thiếu chuyến ngày 14|" + accountant);
        });
    }

    @Test
    @DisplayName("T29b the amount of a SUPERSEDED statement cannot change (UP-CLR-20, srs-08 §4)")
    void t29b_supersededStatementAmountIsLocked() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);
            execute(c, "update tblOperatorStatement set Status = 'SUPERSEDED' where OperatorStatementId = '" + f.statement() + "'");

            SQLException failure = failure(c, "update tblOperatorStatement set GrossRevenueVnd = GrossRevenueVnd + 1, "
                    + "NetPayableVnd = NetPayableVnd + 1 where OperatorStatementId = '" + f.statement() + "'");

            assertRefused(failure, "it can only become SUPERSEDED");
        });
    }

    @Test
    @DisplayName("T30a a statement of an earlier version cannot become CONFIRMED (Q3a)")
    void t30a_earlierStatementCannotBeConfirmed() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);

            SQLException failure = failure(c,
                    "update tblOperatorStatement set Status = 'CONFIRMED' where OperatorStatementId = '" + f.statement() + "'");

            assertRefused(failure, "it can only become SUPERSEDED");
        });
    }

    @Test
    @DisplayName("T30b a statement of an earlier version cannot be deleted (Q3a)")
    void t30b_earlierStatementCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);

            SQLException failure = failure(c,
                    "delete from tblOperatorStatement where OperatorStatementId = '" + f.statement() + "'");

            assertRefused(failure, "belongs to an earlier run version and cannot be deleted");
        });
    }

    @Test
    @DisplayName("T31a a line of an earlier version cannot change (Q3b)")
    void t31a_earlierLineCannotChange() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);

            SQLException failure = failure(c,
                    "update tblSettlementLine set AmountVnd = AmountVnd + 1 where SettlementLineId = " + f.line());

            assertRefused(failure, "belongs to an earlier run version");
        });
    }

    @Test
    @DisplayName("T31b a line of an earlier version cannot be deleted (Q3b)")
    void t31b_earlierLineCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);

            SQLException failure = failure(c, "delete from tblSettlementLine where SettlementLineId = " + f.line());

            assertRefused(failure, "belongs to an earlier run version");
        });
    }

    @Test
    @DisplayName("T32a no statement can be added for an earlier version (Q3c)")
    void t32a_noStatementForEarlierVersion() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);

            SQLException failure = failure(c, statementInsert(UUID.randomUUID(), f.run(), 1, metro, "DRAFT", null, null));

            assertRefused(failure, "is for version 1 but the settlement run is at version 2");
        });
    }

    @Test
    @DisplayName("T32b no line can be added for an earlier version (Q3c)")
    void t32b_noLineForEarlierVersion() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);

            SQLException failure = failure(c, lineInsert(f.run(), 1, metro));

            assertRefused(failure, "is for version 1 but the settlement run is at version 2");
        });
    }

    @Test
    @DisplayName("T33 a line of the current version of an open run takes its statement (08 §4.9)")
    void t33_currentLineTakesItsStatement() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            UUID statement = insertStatement(c, run, 1, transerco, "DRAFT");
            long line = insertLine(c, run, 1, transerco);

            execute(c, "update tblSettlementLine set OperatorStatementId = '" + statement + "' where SettlementLineId = " + line);

            assertThat(text(c, "select OperatorStatementId from tblSettlementLine where SettlementLineId = " + line))
                    .isEqualTo(statement.toString());
        });
    }

    // ----- entities and indexes -----

    @Test
    @Transactional
    @DisplayName("T34 each clearing entity is saved and read back with its enums and integer amounts (B18–B21)")
    void t34_entitiesRoundTrip() {
        UUID runId = UUID.randomUUID();
        UUID statementId = UUID.randomUUID();
        settlementRunRepository.saveAndFlush(SettlementRun.builder().settlementRunId(runId).runNo("CLR-20261001-001")
                .runType(SettlementRunType.REGULAR).periodType(SettlementPeriodType.MONTHLY)
                .periodStart(LocalDate.of(2026, 10, 1)).periodEnd(LocalDate.of(2026, 10, 31)).runVersion((short) 1)
                .status(SettlementRunStatus.CALCULATED).inputDataHash(HASH).formulaVersion("DTI_QD3316_2025_v1")
                .totalGrossRevenueVnd(AMOUNT).totalCashCollectedVnd(0L).totalDeductionVnd(0L).totalNetPayableVnd(AMOUNT)
                .totalSubsidyVnd(0L).calculatedBy(maker).createdBy(maker).updatedBy(maker).build());
        operatorStatementRepository.saveAndFlush(OperatorStatement.builder().operatorStatementId(statementId)
                .settlementRunId(runId).runVersion((short) 1).organizationId(transerco)
                .statementNo("CLR-20261001-001-TRANSERCO-V1").grossRevenueVnd(AMOUNT).subsidyRevenueVnd(0L)
                .cashCollectedVnd(0L).deductionVnd(0L).netPayableVnd(AMOUNT).status(OperatorStatementStatus.DRAFT)
                .createdBy(maker).updatedBy(maker).build());
        Long lineId = settlementLineRepository.saveAndFlush(SettlementLine.builder().settlementRunId(runId)
                .runVersion((short) 1).organizationId(transerco).revenueClass(RevenueClass.PASS_PRORATA)
                .fundingSource(FundingSource.PASSENGER_FARE).direction(SettlementDirection.CR).amountVnd(AMOUNT).build())
                .getSettlementLineId();
        Long approvalId = settlementApprovalRepository.saveAndFlush(SettlementApproval.builder().settlementRunId(runId)
                .approvalPolicyId(level1Policy).stepNo((short) 1).runVersion((short) 1).decision(ApprovalDecision.APPROVED)
                .decidedBy(approver).decidedAt(FIXED_TIME).build()).getSettlementApprovalId();
        Long evidenceId = statementEvidenceRepository.saveAndFlush(StatementEvidence.builder()
                .operatorStatementId(statementId).runVersion((short) 1).fileName("doi-soat.pdf")
                .contentType("application/pdf").sizeBytes(1024L).storageKey("evidence/t34.pdf").sha256(HASH)
                .uploadedBy(accountant).uploadedAt(FIXED_TIME).build()).getStatementEvidenceId();
        entityManager.clear();

        SettlementRun run = settlementRunRepository.findById(runId).orElseThrow();
        OperatorStatement statement = operatorStatementRepository.findById(statementId).orElseThrow();
        SettlementLine line = settlementLineRepository.findById(lineId).orElseThrow();
        SettlementApproval approval = settlementApprovalRepository.findById(approvalId).orElseThrow();
        StatementEvidence evidence = statementEvidenceRepository.findById(evidenceId).orElseThrow();
        List<ApprovalPolicy> policies =
                approvalPolicyRepository.findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc("SETTLEMENT_DUAL_CONTROL");

        assertThat(run.getStatus()).isEqualTo(SettlementRunStatus.CALCULATED);
        assertThat(run.getTotalGrossRevenueVnd()).isEqualTo(AMOUNT);
        assertThat(statement.getStatus()).isEqualTo(OperatorStatementStatus.DRAFT);
        assertThat(statement.getNetPayableVnd()).isEqualTo(AMOUNT);
        assertThat(line.getRevenueClass()).isEqualTo(RevenueClass.PASS_PRORATA);
        assertThat(line.getFundingSource()).isEqualTo(FundingSource.PASSENGER_FARE);
        assertThat(line.getDirection()).isEqualTo(SettlementDirection.CR);
        assertThat(line.getAmountVnd()).isEqualTo(AMOUNT);
        assertThat(approval.getDecision()).isEqualTo(ApprovalDecision.APPROVED);
        assertThat(evidence.getSha256()).isEqualTo(HASH);
        assertThat(policies).extracting(ApprovalPolicy::getAppliesWhen)
                .containsExactly(ApprovalAppliesWhen.ALWAYS, ApprovalAppliesWhen.ALWAYS, ApprovalAppliesWhen.HAS_SUBSIDY);
    }

    @Test
    @DisplayName("T36 the new foreign keys have indexes and the V11 line index is replaced (B26, B32, unipass-backend)")
    void t36_foreignKeysHaveIndexes() {
        List<String> indexes = admin().queryForList("select indexname from pg_indexes where indexname in ("
                + "'ix_tbloperatorstatement_confirmedby', 'ix_tblsettlementapproval_policystep', "
                + "'ix_tblstatementevidence_statement', 'ix_tblstatementevidence_uploadedby', "
                + "'ix_tblapprovalpolicy_createdby', 'ix_tblapprovalpolicy_updatedby', "
                + "'ix_tblsettlementline_runversion', 'ix_tblsettlementline_run')", String.class);

        assertThat(indexes).containsExactlyInAnyOrder("ix_tbloperatorstatement_confirmedby",
                "ix_tblsettlementapproval_policystep", "ix_tblstatementevidence_statement",
                "ix_tblstatementevidence_uploadedby", "ix_tblapprovalpolicy_createdby", "ix_tblapprovalpolicy_updatedby",
                "ix_tblsettlementline_runversion");
    }

    // ----- no move to another run or version (B29, Q13) -----

    @Test
    @DisplayName("T38 a line cannot move from an open run into an APPROVED run (Q13)")
    void t38_lineCannotMoveIntoApprovedRun() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture approved = approvedRun(c);
            UUID open = insertRun(c, "ADJUSTMENT", "CALCULATED", 1);
            long line = insertLine(c, open, 1, transerco);

            SQLException failure = failure(c, "update tblSettlementLine set SettlementRunId = '" + approved.run()
                    + "' where SettlementLineId = " + line);

            assertRefused(failure, "cannot move to another run or version");
        });
    }

    @Test
    @DisplayName("T39 a statement cannot move to another run (Q13)")
    void t39_statementCannotMoveToAnotherRun() throws Exception {
        inRolledBackTransaction(c -> {
            UUID first = insertRun(c, "REGULAR", "CALCULATED", 1);
            UUID second = insertRun(c, "ADJUSTMENT", "CALCULATED", 1);
            UUID statement = insertStatement(c, first, 1, transerco, "DRAFT");

            SQLException failure = failure(c, "update tblOperatorStatement set SettlementRunId = '" + second
                    + "' where OperatorStatementId = '" + statement + "'");

            assertRefused(failure, "cannot move to another run or version");
        });
    }

    @Test
    @DisplayName("T40 a current line cannot be moved down to an earlier version (Q13)")
    void t40_lineCannotMoveToEarlierVersion() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);
            long current = insertLine(c, f.run(), 2, transerco);

            SQLException failure = failure(c, "update tblSettlementLine set RunVersion = 1 where SettlementLineId = " + current);

            assertRefused(failure, "cannot move to another run or version");
        });
    }

    @Test
    @DisplayName("T41 a run cannot lower its version, so an earlier version never becomes current again (Q13, UP-CLR-20)")
    void t41_runCannotLowerItsVersion() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);

            SQLException failure = failure(c,
                    "update tblSettlementRun set RunVersion = 1 where SettlementRunId = '" + f.run() + "'");

            assertRefused(failure, "cannot lower its version from 2 to 1");
        });
    }

    // ----- figures fixed from the moment they are written (B30, Q14) -----

    @Test
    @DisplayName("T42 the amount of a CONFIRMED statement of an open run cannot change (Q14)")
    void t42_confirmedStatementAmountIsFixed() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            UUID statement = insertStatement(c, run, 1, transerco, "CONFIRMED");

            SQLException failure = failure(c, "update tblOperatorStatement set GrossRevenueVnd = GrossRevenueVnd + 1, "
                    + "NetPayableVnd = NetPayableVnd + 1 where OperatorStatementId = '" + statement + "'");

            assertRefused(failure, "keeps its figures");
        });
    }

    @Test
    @DisplayName("T43 the operator's accountant confirms a DRAFT statement: status, confirmer and time change (Q14)")
    void t43_statementCanBeConfirmed() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            UUID statement = insertStatement(c, run, 1, transerco, "DRAFT");

            execute(c, "update tblOperatorStatement set Status = 'CONFIRMED', ConfirmedBy = '" + accountant
                    + "', ConfirmedAt = now() where OperatorStatementId = '" + statement + "'");

            assertThat(text(c, "select Status || '|' || ConfirmedBy from tblOperatorStatement where OperatorStatementId = '"
                    + statement + "'")).isEqualTo("CONFIRMED|" + accountant);
        });
    }

    @Test
    @DisplayName("T44 the amount of a line of an open run cannot change (Q14, 08 §4.9)")
    void t44_openLineAmountIsFixed() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            long line = insertLine(c, run, 1, transerco);

            SQLException failure = failure(c,
                    "update tblSettlementLine set AmountVnd = AmountVnd + 1 where SettlementLineId = " + line);

            assertRefused(failure, "keeps its figures");
        });
    }

    @Test
    @DisplayName("T45 a line's statement is set only once (Q14)")
    void t45_lineStatementIsSetOnce() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            UUID first = insertStatement(c, run, 1, transerco, "DRAFT");
            UUID second = insertStatement(c, run, 1, metro, "DRAFT");
            long line = insertLine(c, run, 1, transerco);
            execute(c, "update tblSettlementLine set OperatorStatementId = '" + first + "' where SettlementLineId = " + line);

            SQLException failure = failure(c,
                    "update tblSettlementLine set OperatorStatementId = '" + second + "' where SettlementLineId = " + line);

            assertRefused(failure, "only its statement can be set, once");
        });
    }

    @Test
    @DisplayName("T46 the totals of a run awaiting level-2 approval cannot change (Q14)")
    void t46_runAwaitingApprovalTotalsAreFixed() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "LEVEL_1_APPROVED", 1);

            SQLException failure = failure(c, "update tblSettlementRun set TotalGrossRevenueVnd = TotalGrossRevenueVnd + 1 "
                    + "where SettlementRunId = '" + run + "'");

            assertRefused(failure, "is awaiting approval; its figures cannot change");
        });
    }

    @Test
    @DisplayName("T47 a run awaiting approval moves on to APPROVED with a note (Q14 keeps status and notes open)")
    void t47_runAwaitingApprovalMovesOn() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "LEVEL_1_APPROVED", 1);

            execute(c, "update tblSettlementRun set Status = 'APPROVED', Notes = 'Đủ cấp 2' where SettlementRunId = '" + run + "'");

            assertThat(text(c, "select Status from tblSettlementRun where SettlementRunId = '" + run + "'")).isEqualTo("APPROVED");
        });
    }

    // ----- append-only approval log (B31, Q16) -----

    @Test
    @DisplayName("T48a an approval decision cannot be changed (Q16)")
    void t48a_approvalCannotChange() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "PENDING_APPROVAL", 1);
            long approval = Long.parseLong(text(c, approvalInsert(run, level1Policy, 1, 1, "APPROVED", null)
                    + " returning SettlementApprovalId"));

            SQLException failure = failure(c, "update tblSettlementApproval set Decision = 'REJECTED', Comment = 'Sửa lại' "
                    + "where SettlementApprovalId = " + approval);

            assertRefused(failure, "is append-only and cannot be changed");
        });
    }

    @Test
    @DisplayName("T48b an approval decision cannot be deleted (Q16)")
    void t48b_approvalCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "PENDING_APPROVAL", 1);
            long approval = Long.parseLong(text(c, approvalInsert(run, level1Policy, 1, 1, "APPROVED", null)
                    + " returning SettlementApprovalId"));

            SQLException failure = failure(c, "delete from tblSettlementApproval where SettlementApprovalId = " + approval);

            assertRefused(failure, "is append-only and cannot be deleted");
        });
    }

    // ----- the later locked states and moves (B15, Q2, Q2b, Q2c; REVIEW F5) -----

    @Test
    @DisplayName("T49 the totals of a PAYOUT_IN_PROGRESS run cannot change (Q2)")
    void t49_payoutRunTotalsAreLocked() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);
            execute(c, "update tblSettlementRun set Status = 'PAYOUT_IN_PROGRESS' where SettlementRunId = '" + f.run() + "'");

            SQLException failure = failure(c, "update tblSettlementRun set TotalNetPayableVnd = TotalNetPayableVnd - 1 "
                    + "where SettlementRunId = '" + f.run() + "'");

            assertRefused(failure, "its figures cannot change");
        });
    }

    @Test
    @DisplayName("T50 a CLOSED run cannot be deleted (Q2b)")
    void t50_closedRunCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);
            execute(c, "update tblSettlementRun set Status = 'PAYOUT_IN_PROGRESS' where SettlementRunId = '" + f.run() + "'");
            execute(c, "update tblSettlementRun set Status = 'CLOSED' where SettlementRunId = '" + f.run() + "'");

            SQLException failure = failure(c, "delete from tblSettlementRun where SettlementRunId = '" + f.run() + "'");

            assertRefused(failure, "cannot be deleted");
        });
    }

    @Test
    @DisplayName("T51 an APPROVED run cannot skip to CLOSED (Q2)")
    void t51_approvedRunCannotSkipToClosed() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c,
                    "update tblSettlementRun set Status = 'CLOSED' where SettlementRunId = '" + f.run() + "'");

            assertRefused(failure, "cannot move from APPROVED to CLOSED");
        });
    }

    @Test
    @DisplayName("T52 an APPROVED run can become VOID: UNI-88 Q1 and Q10 replace the refusal of UNI-64 Q2")
    void t52_approvedRunCanBeVoided() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            execute(c, "update tblSettlementRun set Status = 'VOID' where SettlementRunId = '" + f.run() + "'");

            assertThat(text(c, "select Status from tblSettlementRun where SettlementRunId = '" + f.run() + "'")).isEqualTo("VOID");
        });
    }

    @Test
    @DisplayName("T53 a statement of an APPROVED run moves PAYOUT_SCHEDULED → PARTIALLY_PAID (Q2c)")
    void t53_scheduledStatementBecomesPartiallyPaid() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);
            execute(c, "update tblOperatorStatement set Status = 'FINAL' where OperatorStatementId = '" + f.statement() + "'");
            execute(c, "update tblOperatorStatement set Status = 'PAYOUT_SCHEDULED' where OperatorStatementId = '" + f.statement() + "'");

            execute(c, "update tblOperatorStatement set Status = 'PARTIALLY_PAID' where OperatorStatementId = '" + f.statement() + "'");

            assertThat(text(c, "select Status from tblOperatorStatement where OperatorStatementId = '" + f.statement() + "'"))
                    .isEqualTo("PARTIALLY_PAID");
        });
    }

    @Test
    @DisplayName("T54 the confirmation of a statement of an APPROVED run cannot change (Q2: only status and audit)")
    void t54_approvedStatementConfirmationIsLocked() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = approvedRun(c);

            SQLException failure = failure(c, "update tblOperatorStatement set ConfirmComment = 'Ghi thêm' "
                    + "where OperatorStatementId = '" + f.statement() + "'");

            assertRefused(failure, "its figures cannot change");
        });
    }

    @Test
    @Transactional
    @DisplayName("T55 an APPROVED run saved through JPA moves to PAYOUT_IN_PROGRESS; only status and audit columns change (Q2)")
    void t55_approvedRunSavedThroughJpa() {
        UUID runId = UUID.randomUUID();
        SettlementRun run = settlementRunRepository.saveAndFlush(SettlementRun.builder().settlementRunId(runId)
                .runNo("CLR-20261001-001").runType(SettlementRunType.REGULAR).periodType(SettlementPeriodType.MONTHLY)
                .periodStart(LocalDate.of(2026, 10, 1)).periodEnd(LocalDate.of(2026, 10, 31)).runVersion((short) 1)
                .status(SettlementRunStatus.CALCULATED).inputDataHash(HASH).formulaVersion("DTI_QD3316_2025_v1")
                .totalGrossRevenueVnd(AMOUNT).totalCashCollectedVnd(0L).totalDeductionVnd(0L).totalNetPayableVnd(AMOUNT)
                .totalSubsidyVnd(0L).calculatedBy(maker).createdBy(maker).updatedBy(maker).build());
        run.setStatus(SettlementRunStatus.APPROVED);
        run = settlementRunRepository.saveAndFlush(run);
        run.setStatus(SettlementRunStatus.PAYOUT_IN_PROGRESS);
        run.setUpdatedBy(approver);

        settlementRunRepository.saveAndFlush(run);
        entityManager.clear();

        SettlementRun saved = settlementRunRepository.findById(runId).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(SettlementRunStatus.PAYOUT_IN_PROGRESS);
        assertThat(saved.getUpdatedBy()).isEqualTo(approver);
        assertThat(saved.getTotalGrossRevenueVnd()).isEqualTo(AMOUNT);
    }

    @Test
    @DisplayName("T56 a line for a run that does not exist is refused by the foreign key (Q17, F3)")
    void t56_unknownRunIsAForeignKeyError() throws Exception {
        inRolledBackTransaction(c -> {
            SQLException failure = failure(c, lineInsert(UUID.randomUUID(), 1, transerco));

            assertThat(failure.getSQLState()).isEqualTo("23503");
        });
    }

    // ----- a run awaiting approval keeps its set of rows; lines are never deleted (B33, Q18) -----

    @Test
    @DisplayName("T57 no statement can be added to a run awaiting approval (Q18)")
    void t57_noStatementAddedWhileAwaitingApproval() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "PENDING_APPROVAL", 1);

            SQLException failure = failure(c, statementInsert(UUID.randomUUID(), run, 1, metro, "DRAFT", null, null));

            assertRefused(failure, "cannot be added to a run awaiting approval");
        });
    }

    @Test
    @DisplayName("T58 no line can be added to a run that passed level 1 (Q18)")
    void t58_noLineAddedAfterLevel1() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "LEVEL_1_APPROVED", 1);

            SQLException failure = failure(c, lineInsert(run, 1, transerco));

            assertRefused(failure, "cannot be added to a run awaiting approval");
        });
    }

    @Test
    @DisplayName("T59 a statement of a run awaiting approval cannot be deleted (Q18)")
    void t59_statementOfRunAwaitingApprovalCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            UUID statement = insertStatement(c, run, 1, transerco, "CONFIRMED");
            execute(c, "update tblSettlementRun set Status = 'PENDING_APPROVAL' where SettlementRunId = '" + run + "'");

            SQLException failure = failure(c,
                    "delete from tblOperatorStatement where OperatorStatementId = '" + statement + "'");

            assertRefused(failure, "belongs to a run awaiting approval and cannot be deleted");
        });
    }

    @Test
    @DisplayName("T60 a line of the current version of an open run cannot be deleted (Q18, 08 §4.9)")
    void t60_openLineCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            long line = insertLine(c, run, 1, transerco);

            SQLException failure = failure(c, "delete from tblSettlementLine where SettlementLineId = " + line);

            assertRefused(failure, "is append-only and cannot be deleted");
        });
    }

    @Test
    @DisplayName("T61 an earlier-version statement of an APPROVED run still becomes SUPERSEDED (Q15: Q3a wins)")
    void t61_earlierStatementOfApprovedRunBecomesSuperseded() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);
            insertStatement(c, f.run(), 2, transerco, "CONFIRMED");
            execute(c, "update tblSettlementRun set Status = 'APPROVED' where SettlementRunId = '" + f.run() + "'");

            execute(c, "update tblOperatorStatement set Status = 'SUPERSEDED' where OperatorStatementId = '" + f.statement() + "'");

            assertThat(text(c, "select Status || '|' || GrossRevenueVnd from tblOperatorStatement where OperatorStatementId = '"
                    + f.statement() + "'")).isEqualTo("SUPERSEDED|" + AMOUNT);
        });
    }

    // ----- a line joins only its own statement (B34, Q19) -----

    @Test
    @DisplayName("T62 a line of an open run cannot join the approved statement of another run (Q19)")
    void t62_lineCannotJoinStatementOfAnotherRun() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture approved = approvedRun(c);
            UUID open = insertRun(c, "ADJUSTMENT", "CALCULATED", 1);
            long line = insertLine(c, open, 1, transerco);

            SQLException failure = failure(c, "update tblSettlementLine set OperatorStatementId = '" + approved.statement()
                    + "' where SettlementLineId = " + line);

            assertRefused(failure, "cannot join statement");
        });
    }

    @Test
    @DisplayName("T63 a version 2 line cannot join the SUPERSEDED version 1 statement (Q19, UP-CLR-20)")
    void t63_lineCannotJoinEarlierVersionStatement() throws Exception {
        inRolledBackTransaction(c -> {
            Fixture f = supersededVersion(c);
            execute(c, "update tblOperatorStatement set Status = 'SUPERSEDED' where OperatorStatementId = '" + f.statement() + "'");
            long current = insertLine(c, f.run(), 2, transerco);

            SQLException failure = failure(c, "update tblSettlementLine set OperatorStatementId = '" + f.statement()
                    + "' where SettlementLineId = " + current);

            assertRefused(failure, "cannot join statement");
        });
    }

    @Test
    @DisplayName("T64 a Transerco line cannot join the Metro statement of the same run (Q19)")
    void t64_lineCannotJoinAnotherOrganizationsStatement() throws Exception {
        inRolledBackTransaction(c -> {
            UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
            UUID metroStatement = insertStatement(c, run, 1, metro, "DRAFT");
            long line = insertLine(c, run, 1, transerco);

            SQLException failure = failure(c, "update tblSettlementLine set OperatorStatementId = '" + metroStatement
                    + "' where SettlementLineId = " + line);

            assertRefused(failure, "cannot join statement");
        });
    }

    @Test
    @DisplayName("T65 writing a line waits while another transaction approves its run (Q17 F2, for share)")
    void t65_lineWriteWaitsForApproval() throws Exception {
        withCommittedRun((run, approving, writing) -> {
            execute(approving, "update tblSettlementRun set Status = 'APPROVED' where SettlementRunId = '" + run + "'");
            execute(writing, "set lock_timeout = '500ms'");

            SQLException failure = failure(writing, lineInsert(run, 1, transerco));

            assertThat(failure.getSQLState()).isEqualTo("55P03"); // lock_not_available: the write waited for the approval
        });
    }

    // ----- constraints of the new tables (B11, B13; REVIEW-2 N4) -----

    @Test
    @DisplayName("T66 a second policy row with the same code, step and role is refused (B11, Q100a)")
    void t66_duplicatePolicyRowIsRefused() throws Exception {
        inRolledBackTransaction(c -> {
            SQLException failure = failure(c, policyInsert("CLEARING_APPROVER", "ALWAYS"));

            assertThat(failure.getSQLState()).isEqualTo("23505");
        });
    }

    @Test
    @DisplayName("T67 a policy row that applies NEVER is refused: only ALWAYS or HAS_SUBSIDY (B11, Q100a)")
    void t67_unknownAppliesWhenIsRefused() throws Exception {
        inRolledBackTransaction(c -> {
            SQLException failure = failure(c, policyInsert("AUDITOR", "NEVER"));

            assertThat(failure.getSQLState()).isEqualTo("23514");
        });
    }

    @Test
    @DisplayName("T68 a statement that has evidence cannot be deleted (B13, 08 §5 RESTRICT)")
    void t68_statementWithEvidenceCannotBeDeleted() throws Exception {
        inRolledBackTransaction(c -> {
            UUID statement = insertStatement(c, insertRun(c, "REGULAR", "CALCULATED", 1), 1, transerco, "DRAFT");
            execute(c, evidenceInsert(statement, 1024, "application/pdf", "evidence/t68.pdf"));

            SQLException failure = failure(c,
                    "delete from tblOperatorStatement where OperatorStatementId = '" + statement + "'");

            assertThat(failure.getSQLState()).isEqualTo("23503");
        });
    }

    // ----- fixtures -----

    /** Work on two open transactions over one committed run. */
    private interface RunWork {
        void run(UUID run, Connection approving, Connection writing) throws Exception;
    }

    // Commits a CALCULATED ADJUSTMENT run (outside the REGULAR unique key) so a second connection sees it, runs the work on
    // two transactions, rolls both back and deletes the run, which is open again after the rollback.
    private void withCommittedRun(RunWork work) throws Exception {
        UUID run = UUID.randomUUID();
        admin().execute(runInsert(run, "ADJUSTMENT", "CALCULATED", 1));
        try (Connection approving = DriverManager.getConnection(databaseUrl(), env("POSTGRES_USER"), env("POSTGRES_PASSWORD"));
                Connection writing = DriverManager.getConnection(databaseUrl(), env("POSTGRES_USER"), env("POSTGRES_PASSWORD"))) {
            approving.setAutoCommit(false);
            writing.setAutoCommit(false);
            try {
                work.run(run, approving, writing);
            } finally {
                writing.rollback();
                approving.rollback();
            }
        } finally {
            admin().update("delete from tblSettlementRun where SettlementRunId = ?", run);
        }
    }

    // A policy row of SETTLEMENT_DUAL_CONTROL step 1, created by SYSTEM.
    private static String policyInsert(String roleCode, String appliesWhen) {
        return "insert into tblApprovalPolicy (PolicyCode, StepNo, RequiredRoleCode, RequiredOrganizationType, IsMandatory, "
                + "AppliesWhen, CreatedBy, UpdatedBy) values ('SETTLEMENT_DUAL_CONTROL', 1, '" + roleCode
                + "', 'CLEARING_CENTER', true, '" + appliesWhen + "', '" + SYSTEM_ID + "', '" + SYSTEM_ID + "')";
    }

    /** The run, one Transerco statement and one line of the fixture. */
    private record Fixture(UUID run, UUID statement, long line) {}

    /** A step of a test that runs on one JDBC connection. */
    private interface Work {
        void run(Connection connection) throws Exception;
    }

    // Runs the work in one owner transaction and always rolls it back, so locked rows never stay behind.
    private static void inRolledBackTransaction(Work work) throws Exception {
        try (Connection connection = DriverManager.getConnection(databaseUrl(), env("POSTGRES_USER"), env("POSTGRES_PASSWORD"))) {
            connection.setAutoCommit(false);
            try {
                work.run(connection);
            } finally {
                connection.rollback();
            }
        }
    }

    // An APPROVED run: statement CONFIRMED and line written while CALCULATED, then the run is approved (Q12 forbids adding later).
    private Fixture approvedRun(Connection c) throws SQLException {
        UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
        UUID statement = insertStatement(c, run, 1, transerco, "CONFIRMED");
        long line = insertLine(c, run, 1, transerco);
        execute(c, "update tblSettlementRun set Status = 'APPROVED' where SettlementRunId = '" + run + "'");
        return new Fixture(run, statement, line);
    }

    // A run recalculated to version 2: its version 1 statement was DISPUTED with a reason (UP-CLR-14, UP-CLR-20).
    private Fixture supersededVersion(Connection c) throws SQLException {
        UUID run = insertRun(c, "REGULAR", "CALCULATED", 1);
        UUID statement = UUID.randomUUID();
        execute(c, statementInsert(statement, run, 1, transerco, "DISPUTED", accountant, "Thiếu chuyến ngày 14"));
        long line = insertLine(c, run, 1, transerco);
        execute(c, "update tblSettlementRun set RunVersion = 2 where SettlementRunId = '" + run + "'");
        return new Fixture(run, statement, line);
    }

    private UUID insertRun(Connection c, String runType, String status, int version) throws SQLException {
        UUID id = UUID.randomUUID();
        execute(c, runInsert(id, runType, status, version));
        return id;
    }

    // A run of October 2026 made by FMC-003; RunNo only needs to be unique here.
    private String runInsert(UUID id, String runType, String status, int version) {
        return "insert into tblSettlementRun (SettlementRunId, RunNo, RunType, PeriodType, PeriodStart, PeriodEnd, RunVersion, "
                + "Status, InputDataHash, FormulaVersion, TotalGrossRevenueVnd, TotalCashCollectedVnd, TotalDeductionVnd, "
                + "TotalNetPayableVnd, TotalSubsidyVnd, CalculatedBy, CreatedBy, UpdatedBy) values ('" + id + "', 'T-"
                + id.toString().substring(0, 8) + "', '" + runType + "', 'MONTHLY', date '2026-10-01', date '2026-10-31', "
                + version + ", '" + status + "', '" + HASH + "', 'DTI_QD3316_2025_v1', " + AMOUNT + ", 0, 0, " + AMOUNT
                + ", 0, '" + maker + "', '" + maker + "', '" + maker + "')";
    }

    // A statement; CONFIRMED is decided by the Transerco accountant.
    private UUID insertStatement(Connection c, UUID run, int version, int organizationId, String status) throws SQLException {
        UUID id = UUID.randomUUID();
        UUID decidedBy = "CONFIRMED".equals(status) ? accountant : null;
        execute(c, statementInsert(id, run, version, organizationId, status, decidedBy, null));
        return id;
    }

    private String statementInsert(UUID id, UUID run, int version, int organizationId, String status, UUID confirmedBy,
            String comment) {
        String confirmer = confirmedBy == null ? "null, null" : "'" + confirmedBy + "', now()";
        String reason = comment == null ? "null" : "'" + comment + "'";
        return "insert into tblOperatorStatement (OperatorStatementId, SettlementRunId, RunVersion, OrganizationId, StatementNo, "
                + "GrossRevenueVnd, SubsidyRevenueVnd, CashCollectedVnd, DeductionVnd, NetPayableVnd, Status, ConfirmedBy, "
                + "ConfirmedAt, ConfirmComment, CreatedBy, UpdatedBy) values ('" + id + "', '" + run + "', " + version + ", "
                + organizationId + ", 'NO-" + id + "', " + AMOUNT + ", 0, 0, 0, " + AMOUNT + ", '" + status + "', " + confirmer
                + ", " + reason + ", '" + maker + "', '" + maker + "')";
    }

    private long insertLine(Connection c, UUID run, int version, int organizationId) throws SQLException {
        return Long.parseLong(text(c, lineInsert(run, version, organizationId) + " returning SettlementLineId"));
    }

    private String lineInsert(UUID run, int version, int organizationId) {
        return "insert into tblSettlementLine (SettlementRunId, RunVersion, OrganizationId, RevenueClass, FundingSource, "
                + "Direction, AmountVnd) values ('" + run + "', " + version + ", " + organizationId
                + ", 'PASS_PRORATA', 'PASSENGER_FARE', 'CR', " + AMOUNT + ")";
    }

    // A decision by FMC-004, who is not the maker FMC-003.
    private String approvalInsert(UUID run, short policyId, int stepNo, int version, String decision, String comment) {
        String reason = comment == null ? "null" : "'" + comment + "'";
        return "insert into tblSettlementApproval (SettlementRunId, ApprovalPolicyId, StepNo, RunVersion, Decision, DecidedBy, "
                + "DecidedAt, Comment) values ('" + run + "', " + policyId + ", " + stepNo + ", " + version + ", '" + decision
                + "', '" + approver + "', now(), " + reason + ")";
    }

    private String evidenceInsert(UUID statement, long sizeBytes, String contentType, String storageKey) {
        return "insert into tblStatementEvidence (OperatorStatementId, RunVersion, FileName, ContentType, SizeBytes, StorageKey, "
                + "Sha256, UploadedBy, UploadedAt) values ('" + statement + "', 1, 'evidence', '" + contentType + "', "
                + sizeBytes + ", '" + storageKey + "', '" + HASH + "', '" + accountant + "', now())";
    }

    private static void execute(Connection c, String sql) throws SQLException {
        try (Statement statement = c.createStatement()) {
            statement.execute(sql);
        }
    }

    private static String text(Connection c, String sql) throws SQLException {
        try (Statement statement = c.createStatement(); var results = statement.executeQuery(sql)) {
            results.next();
            return results.getString(1);
        }
    }

    // The error the database raised for the statement; fails the test when the database accepted it.
    private static SQLException failure(Connection c, String sql) {
        try (Statement statement = c.createStatement()) {
            statement.execute(sql);
        } catch (SQLException refused) {
            return refused;
        }
        throw new AssertionError("The database accepted a statement it must refuse: " + sql);
    }

    private static void assertRefused(SQLException failure, String rule) {
        assertThat(failure.getSQLState()).isEqualTo("P0001");
        assertThat(failure.getMessage()).contains(rule);
    }
}
