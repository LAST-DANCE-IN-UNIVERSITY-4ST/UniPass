package vn.unipass.clearing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.auth.AuthScenarioSupport;
import vn.unipass.database.ClearingDemoSeeder;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.OperatorStatementService;
import vn.unipass.service.SystemLogService;

/**
 * Scenario tests for voiding a settlement run (TEST.md UNI-88 T01–T20), on real PostgreSQL with the demo allocations and
 * the seeded staff accounts. Source: .vibe/UNI-88/SPECS.md B1 to B9, Q1, Q4, Q6 to Q12.
 */
@Import(SettlementRunVoidScenarioTest.ClearingTestBeans.class)
class SettlementRunVoidScenarioTest extends AuthScenarioSupport {

    static final String RUNS = "/api/v1/settlement-runs";
    static final String STATEMENTS = "/api/v1/operator-statements";
    static final Instant OCTOBER_31 = OffsetDateTime.parse("2026-10-31T10:00:00+07:00").toInstant();
    private static final String HASH = "0".repeat(64);

    private static final String TRANSERCO_ACCOUNTANT = "transerco.operator-accountant";
    private static final String METRO_ACCOUNTANT = "metro.operator-accountant";
    private static final String SGTVT_APPROVER = "sgtvt.regulator-approver";
    private static final String STC_VIEWER = "stc.finance-viewer";

    @TestConfiguration
    static class ClearingTestBeans {
        @Bean
        @Primary
        FakeRideQuery fakeRideQuery() {
            return new FakeRideQuery();
        }

        @Bean
        @Primary
        EvidenceStorage fakeEvidenceStorage() {
            return new OperatorStatementScenarioTest.InMemoryEvidenceStorage();
        }
    }

    @Autowired
    FakeRideQuery rides;

    @Autowired
    SystemLogService systemLogService;

    @Autowired
    OperatorStatementService operatorStatementService;

    @Autowired
    JdbcTemplate appJdbc;

    private Cookie makerCookie;
    private Cookie fmcApproverCookie;
    private Cookie sgtvtApproverCookie;
    private Cookie stcViewerCookie;
    private Cookie transercoCookie;
    private Cookie metroCookie;

    @BeforeEach
    void setUp() throws Exception {
        cleanClearingData();
        rides.clear();
        clock.set(OCTOBER_31);
        admin().update("update tblUserRole set ValidFrom = timestamptz '2020-01-01' where UserAccountId in "
                + "(select UserAccountId from tblUserAccount where UserType = 'STAFF')");
        makerCookie = staffSession(FMC_003);
        fmcApproverCookie = staffSession(FMC_004);
        sgtvtApproverCookie = staffSession(SGTVT_APPROVER);
        stcViewerCookie = staffSession(STC_VIEWER);
        transercoCookie = staffSession(TRANSERCO_ACCOUNTANT);
        metroCookie = staffSession(METRO_ACCOUNTANT);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        cleanClearingData();
    }

    // ===== VOID FROM EVERY STATUS (T01–T03) =====

    @Test
    @DisplayName("UNI-88 T01 the holder of SETTLEMENT:VOID voids a DRAFT run: 200, status VOID in the response and in the database, voidable false (B1, B2, Q1)")
    void uni88_t01_voidDraftRun() throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");

        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.run.status").value("VOID"))
                .andExpect(jsonPath("$.data.voidable").value(false));

        assertThat(runStatus(runId)).isEqualTo("VOID");
    }

    @Test
    @DisplayName("UNI-88 T02 voiding a CALCULATED run gives its allocations back: CALCULATED and no run (B4, Q8)")
    void uni88_t02_allocationsAreReleased() throws Exception {
        UUID runId = createAndCalculateRun();
        int taken = allocationsOf(runId);
        assertThat(taken).isPositive();

        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        assertThat(allocationsOf(runId)).isZero();
        assertThat(freeCalculatedAllocations()).isEqualTo(taken);
    }

    @ParameterizedTest(name = "UNI-88 T03 a run in {0} can be voided")
    @ValueSource(strings = {"DRAFT", "CALCULATED", "PENDING_APPROVAL", "LEVEL_1_APPROVED", "APPROVED", "REJECTED",
            "PAYOUT_IN_PROGRESS", "CLOSED"})
    @DisplayName("UNI-88 T03 every status can be voided: 200 and VOID in the database (B2, Q1)")
    void uni88_t03_everyStatusCanBeVoided(String fromStatus) throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");
        admin().update("update tblSettlementRun set Status = ? where SettlementRunId = ?", fromStatus, runId);

        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        assertThat(runStatus(runId)).isEqualTo("VOID");
    }

    // ===== RECREATE AND CALCULATE AGAIN (T04, T05) =====

    @Test
    @DisplayName("UNI-88 T04 after voiding, the same month opens a new REGULAR run with another run number; one row VOID and one DRAFT (B5)")
    void uni88_t04_monthCanBeOpenedAgain() throws Exception {
        UUID first = openRun(makerCookie, "2026-10");
        String firstNo = runNo(first);
        mvc.perform(post(RUNS + "/" + first + "/void", null, makerCookie)).andExpect(status().isOk());

        UUID second = openRun(makerCookie, "2026-10");

        assertThat(runNo(second)).isNotEqualTo(firstNo);
        assertThat(runStatus(second)).isEqualTo("DRAFT");
        assertThat(admin().queryForList("select Status from tblSettlementRun where PeriodStart = date '2026-10-01' order by Status",
                String.class)).containsExactly("DRAFT", "VOID");
    }

    @Test
    @DisplayName("UNI-88 T05 the new run takes the released allocations again and the voided run has none (B5, Q8)")
    void uni88_t05_newRunTakesReleasedAllocations() throws Exception {
        UUID first = createAndCalculateRun();
        int taken = allocationsOf(first);
        mvc.perform(post(RUNS + "/" + first + "/void", null, makerCookie)).andExpect(status().isOk());

        UUID second = openRun(makerCookie, "2026-10");
        calculate(makerCookie, second).andExpect(status().isOk());

        assertThat(allocationsOf(second)).isEqualTo(taken);
        assertThat(allocationsOf(first)).isZero();
    }

    // ===== REFUSALS (T06–T11) =====

    @Test
    @DisplayName("UNI-88 T06 a run that is already VOID cannot be voided again: 422 SETTLEMENT_RUN_VOIDED (B2, Q10)")
    void uni88_t06_voidTwice() throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");
        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_VOIDED.getMessage()));

        assertThat(runStatus(runId)).isEqualTo("VOID");
    }

    @Test
    @DisplayName("UNI-88 T07 an adjustment run that is not VOID and points at the run blocks voiding it: 422 SETTLEMENT_RUN_HAS_ADJUSTMENT (Q12)")
    void uni88_t07_adjustmentBlocksVoid() throws Exception {
        UUID runId = createAndCalculateRun();
        insertAdjustment(runId, "CALCULATED");

        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_HAS_ADJUSTMENT.getMessage()));

        assertThat(runStatus(runId)).isEqualTo("CALCULATED");
        assertThat(allocationsOf(runId)).isPositive();
    }

    @Test
    @DisplayName("UNI-88 T08 when the adjustment run is VOID itself, the original run can be voided (Q12)")
    void uni88_t08_voidAdjustmentDoesNotBlock() throws Exception {
        UUID runId = createAndCalculateRun();
        insertAdjustment(runId, "VOID");

        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        assertThat(runStatus(runId)).isEqualTo("VOID");
    }

    @ParameterizedTest(name = "UNI-88 T10 {0} does not hold SETTLEMENT:VOID")
    @ValueSource(strings = {"clearing-approver", "regulator-approver", "operator-accountant", "finance-viewer"})
    @DisplayName("UNI-88 T10 a user without SETTLEMENT:VOID cannot void: 403 and the run is unchanged (B8, Q7)")
    void uni88_t10_withoutPermissionForbidden(String who) throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");

        mvc.perform(post(RUNS + "/" + runId + "/void", null, cookieOf(who))).andExpect(status().isForbidden());

        assertThat(runStatus(runId)).isEqualTo("DRAFT");
    }

    @Test
    @DisplayName("UNI-88 T11 another holder of SETTLEMENT:VOID, not the maker of the run, can void it: 200 (B8, Q7)")
    void uni88_t11_anyHolderCanVoid() throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");
        admin().update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, Reason, CreatedBy, UpdatedBy) "
                + "select ?, RoleId, timestamptz '2020-01-01', ?, 'UNI88 T11', ?, ? from tblRole where RoleCode = 'CLEARING_OPERATOR'",
                accountId(seedEmail(FMC_004)), SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);

        mvc.perform(post(RUNS + "/" + runId + "/void", null, fmcApproverCookie)).andExpect(status().isOk());

        assertThat(runStatus(runId)).isEqualTo("VOID");
    }

    // ===== A VOID RUN IS READ-ONLY (T12–T15, T20) =====

    @ParameterizedTest(name = "UNI-88 T12 {0} on a VOID run")
    @ValueSource(strings = {"allocation-job", "calculate", "recalculate", "submit", "approve", "reject", "decision-upload",
            "decision-delete", "statement-confirm", "statement-dispute", "statement-evidence-upload", "statement-evidence-delete"})
    @DisplayName("UNI-88 T12 every write on a VOID run or on its statements is refused: 422 SETTLEMENT_RUN_VOIDED (B9, Q11)")
    void uni88_t12_writesAreRefused(String operation) throws Exception {
        UUID runId = createAndCalculateRun();
        UUID statementId = statementId(runId, "TRANSERCO", 1);
        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());
        int statements = count("tblOperatorStatement", runId);
        int lines = count("tblSettlementLine", runId);
        int files = count("tblStatementEvidence", runId);

        attempt(operation, runId, statementId)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_VOIDED.getMessage()));

        assertThat(runStatus(runId)).isEqualTo("VOID");
        assertThat(count("tblOperatorStatement", runId)).isEqualTo(statements);
        assertThat(count("tblSettlementLine", runId)).isEqualTo(lines);
        assertThat(count("tblStatementEvidence", runId)).isEqualTo(files);
    }

    @Test
    @DisplayName("UNI-88 T13 voiding keeps the statements, lines, approvals and files, and the run is still readable as VOID (B4, Q2)")
    void uni88_t13_dataIsKept() throws Exception {
        UUID runId = submittedRun();
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Cấp 1"), fmcApproverCookie)).andExpect(status().isOk());
        int statements = count("tblOperatorStatement", runId);
        int lines = count("tblSettlementLine", runId);
        int approvals = count("tblSettlementApproval", runId);
        assertThat(statements).isPositive();
        assertThat(lines).isPositive();
        assertThat(approvals).isEqualTo(1);

        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        assertThat(count("tblOperatorStatement", runId)).isEqualTo(statements);
        assertThat(count("tblSettlementLine", runId)).isEqualTo(lines);
        assertThat(count("tblSettlementApproval", runId)).isEqualTo(approvals);
        mvc.perform(get(RUNS + "/" + runId, makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.status").value("VOID"))
                .andExpect(jsonPath("$.data.lines.length()").value(lines));
    }

    @Test
    @DisplayName("UNI-88 T14 voidable is true for the holder while the run is not VOID, false for a user without the permission and false once VOID (Q9)")
    void uni88_t14_voidableFlag() throws Exception {
        UUID runId = createAndCalculateRun();

        mvc.perform(get(RUNS + "/" + runId, makerCookie)).andExpect(jsonPath("$.data.voidable").value(true));
        mvc.perform(get(RUNS + "/" + runId, transercoCookie)).andExpect(jsonPath("$.data.voidable").value(false));
        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());
        mvc.perform(get(RUNS + "/" + runId, makerCookie)).andExpect(jsonPath("$.data.voidable").value(false));
    }

    @Test
    @DisplayName("UNI-88 T15 the list of runs still shows a VOID run with status VOID (Q11)")
    void uni88_t15_listShowsVoidRun() throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");
        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(get(RUNS + "?page=0&size=20", makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[?(@.status == 'VOID')]").value(hasSize(1)));
    }

    @Test
    @DisplayName("UNI-88 U4 with the switch on, every run of the list carries voidEnabled true (follow-up, Q6)")
    void uni88_u4_listCarriesSwitchOn() throws Exception {
        openRun(makerCookie, "2026-10");

        mvc.perform(get(RUNS + "?page=0&size=20", makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].voidEnabled").value(true));
    }

    @Test
    @DisplayName("UNI-88 T20 the auto-confirm job leaves the DRAFT statements of a VOID run alone (B9)")
    void uni88_t20_autoConfirmSkipsVoidRun() throws Exception {
        UUID runId = createAndCalculateRun();
        UUID statementId = statementId(runId, "TRANSERCO", 1);
        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        clock.set(OCTOBER_31.plus(Duration.ofDays(6)));
        int confirmed;
        try {
            confirmed = operatorStatementService.autoConfirmOverdueStatements();
        } finally {
            clock.set(OCTOBER_31);
        }

        assertThat(confirmed).isZero();
        assertThat(admin().queryForObject("select Status from tblOperatorStatement where OperatorStatementId = ?", String.class,
                statementId)).isEqualTo("DRAFT");
    }

    // ===== AUDIT AND DATABASE RULES (T16–T19) =====

    @Test
    @DisplayName("UNI-88 T16 voiding adds a tblSystemLog line with the run number and the earlier lines stay (B6, Q4)")
    void uni88_t16_systemLog() throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");
        int opened = systemLogCount("Settlement run opened: ");

        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        assertThat(systemLogCount("Settlement run voided: " + runNo(runId) + " (was DRAFT)")).isEqualTo(1);
        assertThat(systemLogCount("Settlement run opened: ")).isEqualTo(opened);
    }

    @Test
    @DisplayName("UNI-88 T17a an approved run still refuses a change of its figures from the application role (Q10)")
    void uni88_t17a_approvedFiguresStayLocked() throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");
        admin().update("update tblSettlementRun set Status = 'APPROVED' where SettlementRunId = ?", runId);

        assertThatThrownBy(() -> appJdbc.update("update tblSettlementRun set TotalGrossRevenueVnd = 1 where SettlementRunId = ?", runId))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("is approved; its figures cannot change");
    }

    @Test
    @DisplayName("UNI-88 T17b an approved run still cannot be deleted (Q10)")
    void uni88_t17b_approvedRunCannotBeDeleted() throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");
        admin().update("update tblSettlementRun set Status = 'APPROVED' where SettlementRunId = ?", runId);

        assertThatThrownBy(() -> admin().update("delete from tblSettlementRun where SettlementRunId = ?", runId))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("is approved and cannot be deleted");
    }

    @Test
    @DisplayName("UNI-88 T17c a VOID run is final: its status cannot change to anything else (B2, Q10)")
    void uni88_t17c_voidIsFinal() throws Exception {
        UUID runId = openRun(makerCookie, "2026-10");
        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        assertThatThrownBy(() -> admin().update("update tblSettlementRun set Status = 'DRAFT' where SettlementRunId = ?", runId))
                .isInstanceOf(DataAccessException.class)
                .hasMessageContaining("is void and cannot change");
    }

    @Test
    @DisplayName("UNI-88 T18 the lines of a VOID run still cannot be deleted: the other triggers are unchanged (B4, Q10)")
    void uni88_t18_linesOfVoidRunStayLocked() throws Exception {
        UUID runId = createAndCalculateRun();
        mvc.perform(post(RUNS + "/" + runId + "/void", null, makerCookie)).andExpect(status().isOk());

        assertThatThrownBy(() -> admin().update("delete from tblSettlementLine where SettlementRunId = ?", runId))
                .isInstanceOf(DataAccessException.class);
        assertThat(count("tblSettlementLine", runId)).isPositive();
    }

    @Test
    @DisplayName("UNI-88 T19 the permission SETTLEMENT:VOID exists, is sensitive, and only CLEARING_OPERATOR holds it (Q7)")
    void uni88_t19_permissionSeed() {
        assertThat(admin().queryForObject("select IsSensitive from tblPermission where PermissionCode = 'SETTLEMENT:VOID'",
                Boolean.class)).isTrue();
        List<String> holders = admin().queryForList("select r.RoleCode from tblRolePermission rp "
                + "join tblRole r on r.RoleId = rp.RoleId join tblPermission p on p.PermissionId = rp.PermissionId "
                + "where p.PermissionCode = 'SETTLEMENT:VOID'", String.class);
        assertThat(holders).containsExactly("CLEARING_OPERATOR");
    }

    // ===== HELPERS =====

    // One write on the run or on its statement, as the user who normally does it (T12).
    private ResultActions attempt(String operation, UUID runId, UUID statementId) throws Exception {
        String run = RUNS + "/" + runId;
        String statement = STATEMENTS + "/" + statementId;
        return switch (operation) {
            case "allocation-job" -> mvc.perform(post(run + "/allocation-jobs", null, makerCookie));
            case "calculate" -> mvc.perform(post(run + "/calculations", null, makerCookie));
            case "recalculate" -> mvc.perform(post(run + "/recalculations", null, makerCookie));
            case "submit" -> mvc.perform(post(run + "/submit", null, makerCookie));
            case "approve" -> mvc.perform(post(run + "/approve", Map.of("comment", "duyệt"), fmcApproverCookie));
            case "reject" -> mvc.perform(post(run + "/reject", Map.of("comment", "từ chối"), fmcApproverCookie));
            case "decision-upload" -> mvc.perform(multipartTo(run + "/decision-evidence", fmcApproverCookie));
            case "decision-delete" -> mvc.perform(deleteTo(run + "/decision-evidence/1", fmcApproverCookie));
            case "statement-confirm" -> mvc.perform(post(statement + "/confirm", null, transercoCookie));
            case "statement-dispute" -> mvc.perform(post(statement + "/dispute", Map.of("comment", "sai số"), transercoCookie));
            case "statement-evidence-upload" -> mvc.perform(multipartTo(statement + "/evidence", transercoCookie));
            case "statement-evidence-delete" -> mvc.perform(deleteTo(statement + "/evidence/1", transercoCookie));
            default -> throw new IllegalArgumentException(operation);
        };
    }

    private Cookie cookieOf(String who) {
        return switch (who) {
            case "clearing-approver" -> fmcApproverCookie;
            case "regulator-approver" -> sgtvtApproverCookie;
            case "operator-accountant" -> metroCookie;
            case "finance-viewer" -> stcViewerCookie;
            default -> throw new IllegalArgumentException(who);
        };
    }

    // A run submitted for approval: calculated, both statements confirmed, submitted by the maker.
    private UUID submittedRun() throws Exception {
        UUID runId = createAndCalculateRun();
        mvc.perform(post(STATEMENTS + "/" + statementId(runId, "TRANSERCO", 1) + "/confirm", null, transercoCookie))
                .andExpect(status().isOk());
        mvc.perform(post(STATEMENTS + "/" + statementId(runId, "METRO", 1) + "/confirm", null, metroCookie))
                .andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());
        return runId;
    }

    // An adjustment run that points at the run, with the given status (Q12).
    private void insertAdjustment(UUID baseRunId, String status) {
        UUID id = UUID.randomUUID();
        UUID maker = accountId(seedEmail(FMC_003));
        admin().update("insert into tblSettlementRun (SettlementRunId, RunNo, RunType, PeriodType, PeriodStart, PeriodEnd, RunVersion, "
                + "AdjustsRunId, Status, InputDataHash, FormulaVersion, TotalGrossRevenueVnd, TotalCashCollectedVnd, TotalDeductionVnd, "
                + "TotalNetPayableVnd, TotalSubsidyVnd, CalculatedBy, CreatedBy, UpdatedBy) values (?, ?, 'ADJUSTMENT', 'MONTHLY', "
                + "date '2026-10-01', date '2026-10-31', 1, ?, ?, ?, 'DTI_QD3316_2025_v1', 0, 0, 0, 0, 0, ?, ?, ?)",
                id, "T-" + id.toString().substring(0, 8), baseRunId, status, HASH, maker, maker, maker);
    }

    private String runStatus(UUID runId) {
        return admin().queryForObject("select Status from tblSettlementRun where SettlementRunId = ?", String.class, runId);
    }

    private String runNo(UUID runId) {
        return admin().queryForObject("select RunNo from tblSettlementRun where SettlementRunId = ?", String.class, runId);
    }

    private int allocationsOf(UUID runId) {
        return admin().queryForObject("select count(*) from tblPassAllocation where SettlementRunId = ?", Integer.class, runId);
    }

    private int freeCalculatedAllocations() {
        return admin().queryForObject("select count(*) from tblPassAllocation where Status = 'CALCULATED' and SettlementRunId is null",
                Integer.class);
    }

    private int count(String table, UUID runId) {
        return admin().queryForObject("select count(*) from " + table + " where SettlementRunId = ?", Integer.class, runId);
    }

    private MockMultipartHttpServletRequestBuilder multipartTo(String path, Cookie session) {
        String token = UUID.randomUUID().toString();
        MockMultipartHttpServletRequestBuilder builder = MockMvcRequestBuilders.multipart(path);
        builder.file(new MockMultipartFile("file", "proof.pdf", "application/pdf", "proof".getBytes(StandardCharsets.UTF_8)))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .cookie(session);
        return builder;
    }

    private MockHttpServletRequestBuilder deleteTo(String path, Cookie session) {
        String token = UUID.randomUUID().toString();
        return MockMvcRequestBuilders.delete(path)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .cookie(session);
    }

    private void seed() {
        new ClearingDemoSeeder(appJdbc, systemLogService, clock).run();
    }

    private ResultActions calculate(Cookie session, UUID runId) throws Exception {
        return mvc.perform(post(RUNS + "/" + runId + "/calculations", null, session));
    }

    private UUID openRun(Cookie session, String periodMonth) throws Exception {
        String body = mvc.perform(post(RUNS, Map.of("periodMonth", periodMonth), session)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        return UUID.fromString(json.at("/data/run/settlementRunId").asText());
    }

    private UUID createAndCalculateRun() throws Exception {
        seed();
        UUID runId = openRun(makerCookie, "2026-10");
        calculate(makerCookie, runId).andExpect(status().isOk());
        return runId;
    }

    private UUID statementId(UUID runId, String orgCode, int runVersion) {
        return admin().queryForObject(
                "select OperatorStatementId from tblOperatorStatement where SettlementRunId = ? and RunVersion = ? "
                        + "and OrganizationId = (select OrganizationId from tblOrganization where OrganizationCode = ?)",
                UUID.class, runId, runVersion, orgCode);
    }

    private static void cleanClearingData() {
        JdbcTemplate db = admin();
        db.execute("drop trigger if exists uni66_t33 on tblPassAllocation");
        db.execute("drop function if exists uni66_t33_skip()");
        db.update("truncate tblSettlementRun, tblPassAllocation cascade");
        db.update("delete from tblUserRole where Reason like 'T%' or Reason like 'UNI%'");
        db.update("delete from tblPassengerTicket where TicketNo like 'DEMO-CLR-%'");
        db.update("delete from tblTransitAccount where TransitAccountId = ?", ClearingDemoSeeder.transitAccountId());
        db.update("delete from tblPassenger where PassengerId = ?", ClearingDemoSeeder.passengerId());
        db.update("delete from tblRoute where RouteCode like 'DEMO-%'");
    }
}
