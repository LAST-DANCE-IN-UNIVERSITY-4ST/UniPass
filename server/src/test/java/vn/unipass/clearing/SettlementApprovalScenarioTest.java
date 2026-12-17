package vn.unipass.clearing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.auth.AuthScenarioSupport;
import vn.unipass.database.ClearingDemoSeeder;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.SystemLogService;

/**
 * Scenario tests for settlement run submission, approval, rejection, and approval listing (TEST.md T1–T21).
 * Tests run against real PostgreSQL using demo seeder allocations and seeded staff accounts.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-06, 07, 15, 16, 22, 26, 27, 28; UP-IAM-04, 10;
 * docs/database/08-revenue-clearing.md §4.8, §4.11, §4.12.
 */
@Import(SettlementApprovalScenarioTest.ClearingTestBeans.class)
@TestPropertySource(properties = "unipass.seed.wallet-demo.enabled=false")
class SettlementApprovalScenarioTest extends AuthScenarioSupport {

    private static final String RUNS = "/api/v1/settlement-runs";
    private static final String STATEMENTS = "/api/v1/operator-statements";
    private static final Instant OCTOBER_31 = OffsetDateTime.parse("2026-10-31T10:00:00+07:00").toInstant();

    private static final String TRANSERCO_ACCOUNTANT = "transerco.operator-accountant";
    private static final String METRO_ACCOUNTANT = "metro.operator-accountant";
    private static final String SGTVT_APPROVER = "sgtvt.regulator-approver";
    private static final String STC_APPROVER = "stc.finance-approver";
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
    JdbcTemplate appJdbc;

    private Cookie makerCookie;
    private Cookie fmcApproverCookie;
    private Cookie sgtvtApproverCookie;
    private Cookie stcApproverCookie;
    private Cookie stcViewerCookie;
    private Cookie transercoCookie;
    private Cookie metroCookie;

    @BeforeEach
    void setUp() throws Exception {
        cleanClearingData();
        rides.clear();
        clock.set(OCTOBER_31);

        JdbcTemplate db = admin();
        db.update("update tblUserRole set ValidFrom = timestamptz '2020-01-01' where UserAccountId in "
                + "(select UserAccountId from tblUserAccount where UserType = 'STAFF')");

        makerCookie = staffSession(FMC_003);
        fmcApproverCookie = staffSession(FMC_004);
        sgtvtApproverCookie = staffSession(SGTVT_APPROVER);
        stcApproverCookie = staffSession(STC_APPROVER);
        stcViewerCookie = staffSession(STC_VIEWER);
        transercoCookie = staffSession(TRANSERCO_ACCOUNTANT);
        metroCookie = staffSession(METRO_ACCOUNTANT);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        cleanClearingData();
    }

    // ===== SUBMIT RUN FOR APPROVAL (T1–T6) =====

    @Test
    @DisplayName("T1 submit run when CALCULATED, all statements CONFIRMED, hash matches: 200 OK, PENDING_APPROVAL (B1–B5)")
    void t1_submitCalculatedRun_allConfirmed_success() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);

        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.run.status").value("PENDING_APPROVAL"));

        String statusInDb = admin().queryForObject(
                "select Status from tblSettlementRun where SettlementRunId = ?", String.class, runId);
        assertThat(statusInDb).isEqualTo("PENDING_APPROVAL");
        assertThat(systemLogCount("Settlement run submitted: ")).isGreaterThanOrEqualTo(1);
    }

    @Test
    @DisplayName("T2 submit run when a statement is still DRAFT: 409 Conflict SETTLEMENT_STATEMENTS_NOT_CONFIRMED (B3)")
    void t2_submitRun_statementsDraft_conflict() throws Exception {
        UUID runId = createAndCalculateRun();
        UUID transercoStatementId = statementId(runId, "TRANSERCO", 1);
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/confirm", null, transercoCookie))
                .andExpect(status().isOk());
        // Metro statement remains DRAFT

        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_STATEMENTS_NOT_CONFIRMED.getMessage()));

        String statusInDb = admin().queryForObject(
                "select Status from tblSettlementRun where SettlementRunId = ?", String.class, runId);
        assertThat(statusInDb).isEqualTo("CALCULATED");
    }

    @Test
    @DisplayName("T3 submit run when a statement is DISPUTED: 409 Conflict SETTLEMENT_STATEMENTS_NOT_CONFIRMED (B3)")
    void t3_submitRun_statementDisputed_conflict() throws Exception {
        UUID runId = createAndCalculateRun();
        UUID transercoStatementId = statementId(runId, "TRANSERCO", 1);
        UUID metroStatementId = statementId(runId, "METRO", 1);

        uploadStatementProof(transercoStatementId, transercoCookie);
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/dispute",
                Map.of("comment", "Sai lệch số liệu"), transercoCookie)).andExpect(status().isOk());
        mvc.perform(post(STATEMENTS + "/" + metroStatementId + "/confirm", null, metroCookie))
                .andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_STATEMENTS_NOT_CONFIRMED.getMessage()));
    }

    @Test
    @DisplayName("T4 submit run called by non-maker: 403 Forbidden SETTLEMENT_RUN_NOT_MAKER (B1)")
    void t4_submitRun_nonMaker_forbidden() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);

        admin().update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, Reason, CreatedBy, UpdatedBy) "
                + "select ?, RoleId, timestamptz '2020-01-01', ?, 'T4 test', ?, ? from tblRole where RoleCode = 'CLEARING_OPERATOR'",
                accountId(seedEmail(FMC_004)), SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);

        mvc.perform(post(RUNS + "/" + runId + "/submit", null, fmcApproverCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_MAKER.getMessage()));
    }

    @Test
    @DisplayName("T5 submit run when run is not CALCULATED (e.g. DRAFT): 409 Conflict SETTLEMENT_RUN_NOT_CALCULATED (B2)")
    void t5_submitRun_notCalculated_conflict() throws Exception {
        seed();
        UUID runId = openRun(makerCookie, "2026-10");

        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_CALCULATED.getMessage()));
    }

    @Test
    @DisplayName("T6 submit run when input data hash changed: 409 Conflict SETTLEMENT_INPUT_DATA_CHANGED, stays CALCULATED (B4)")
    void t6_submitRun_tamperedHash_conflict() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);

        // Set an included allocation to VOID so recomputed hash changes
        admin().update("update tblPassAllocation set Status = 'VOID' where PassAllocationId = ?",
                ClearingDemoSeeder.allocationId(1));

        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_INPUT_DATA_CHANGED.getMessage()));

        String statusInDb = admin().queryForObject(
                "select Status from tblSettlementRun where SettlementRunId = ?", String.class, runId);
        assertThat(statusInDb).isEqualTo("CALCULATED");
    }

    // ===== APPROVE RUN & ACCESS CONTROL (T7–T12, T16–T19) =====

    @Test
    @DisplayName("T7 Maker calls approve: 422 Unprocessable Entity MAKER_CANNOT_APPROVE (B11, Task)")
    void t7_makerCallsApprove_unprocessableEntity() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Tự duyệt"), makerCookie))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.MAKER_CANNOT_APPROVE.getMessage()));
    }

    @Test
    @DisplayName("T8 Unauthorized staff calls approve: 403 Forbidden UNAUTHORIZED (B10, Task)")
    void t8_unauthorizedStaffCallsApprove_forbidden() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Duyệt chui"), stcViewerCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
    }

    @Test
    @DisplayName("T9 SGTVT approver calls step 1 when PENDING_APPROVAL: 403 Forbidden APPROVAL_POLICY_NOT_MATCHED (B13)")
    void t9_sgtvtApproverCallsStep1_policyNotMatched() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "SGTVT duyệt bước 1"), sgtvtApproverCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.APPROVAL_POLICY_NOT_MATCHED.getMessage()));
    }

    @Test
    @DisplayName("T10 FMC approver calls step 1 when PENDING_APPROVAL: 200 OK, LEVEL_1_APPROVED (B16, B17)")
    void t10_fmcApproverCallsStep1_success() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "FMC bước 1 đồng ý"), fmcApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.status").value("LEVEL_1_APPROVED"));

        Integer approvalCount = admin().queryForObject(
                "select count(*) from tblSettlementApproval where SettlementRunId = ? and StepNo = 1 and Decision = 'APPROVED'",
                Integer.class, runId);
        assertThat(approvalCount).isEqualTo(1);
    }

    @Test
    @DisplayName("T11 FMC approver calls step 1 again: 409 Conflict APPROVER_ALREADY_DECIDED (B14, B15)")
    void t11_fmcApproverCallsStep1Again_alreadyDecided() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "FMC bước 1 đồng ý"), fmcApproverCookie))
                .andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "FMC duyệt lại"), fmcApproverCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.APPROVER_ALREADY_DECIDED.getMessage()));
    }

    @Test
    @DisplayName("T12 FMC approver calls step 2 when LEVEL_1_APPROVED: 403 Forbidden APPROVAL_POLICY_NOT_MATCHED (B13)")
    void t12_fmcApproverCallsStep2_policyNotMatched() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "FMC bước 1 đồng ý"), fmcApproverCookie))
                .andExpect(status().isOk());

        // Use another FMC staff with CLEARING_APPROVER who has not yet decided
        admin().update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, Reason, CreatedBy, UpdatedBy) "
                + "select ?, RoleId, timestamptz '2020-01-01', ?, 'T12 test', ?, ? from tblRole where RoleCode = 'CLEARING_APPROVER'",
                accountId(seedEmail(FMC_005)), SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);
        Cookie secondFmcApprover = staffSession(FMC_005);

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "FMC đòi duyệt bước 2"), secondFmcApprover))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.APPROVAL_POLICY_NOT_MATCHED.getMessage()));
    }

    // ===== REJECT RUN (T13–T15) =====

    @Test
    @DisplayName("T13 Reject with blank comment: 400 Bad Request APPROVAL_REJECT_REASON_REQUIRED (B20)")
    void t13_rejectWithoutReason_badRequest() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/reject", Map.of("comment", "   "), fmcApproverCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.APPROVAL_REJECT_REASON_REQUIRED.getMessage()));
    }

    @Test
    @DisplayName("T14 FMC rejects step 1 with comment: 200 OK, REJECTED, Notes updated (B20, B21)")
    void t14_fmcRejectsStep1_success() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        uploadDecisionProof(runId, fmcApproverCookie);
        mvc.perform(post(RUNS + "/" + runId + "/reject",
                Map.of("comment", "Cần rà soát lại số liệu Transerco"), fmcApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.status").value("REJECTED"))
                .andExpect(jsonPath("$.data.run.notes").value("Cần rà soát lại số liệu Transerco"));

        Map<String, Object> run = admin().queryForMap(
                "select Status, Notes from tblSettlementRun where SettlementRunId = ?", runId);
        assertThat(run.get("status")).isEqualTo("REJECTED");
        assertThat(run.get("notes")).isEqualTo("Cần rà soát lại số liệu Transerco");

        Integer rejectedCount = admin().queryForObject(
                "select count(*) from tblSettlementApproval where SettlementRunId = ? and Decision = 'REJECTED' "
                        + "and Comment = 'Cần rà soát lại số liệu Transerco'", Integer.class, runId);
        assertThat(rejectedCount).isEqualTo(1);
    }

    @Test
    @DisplayName("T15 Maker recalculates after REJECTED: 200 OK, RunVersion = 2, CALCULATED, statements DRAFT (B21)")
    void t15_makerRecalculatesAfterRejected_success() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());
        uploadDecisionProof(runId, fmcApproverCookie);
        mvc.perform(post(RUNS + "/" + runId + "/reject",
                Map.of("comment", "Lý do từ chối"), fmcApproverCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/recalculations", null, makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.runVersion").value(2))
                .andExpect(jsonPath("$.data.run.status").value("CALCULATED"))
                .andExpect(jsonPath("$.data.statements.length()").value(2))
                .andExpect(jsonPath("$.data.statements[0].runVersion").value(2))
                .andExpect(jsonPath("$.data.statements[0].status").value("DRAFT"))
                .andExpect(jsonPath("$.data.statements[1].runVersion").value(2))
                .andExpect(jsonPath("$.data.statements[1].status").value("DRAFT"));
    }

    // ===== TAMPERED HASH DURING APPROVAL & MULTI-STEP FLOW (T16–T19) =====

    @Test
    @DisplayName("T16 Hash mismatch while PENDING_APPROVAL: 409 Conflict, auto-transitions to REJECTED, notes updated (B22)")
    void t16_hashMismatchWhileAwaitingApproval_autoRejects() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        // Set an included allocation to VOID so recomputed hash changes
        admin().update("update tblPassAllocation set Status = 'VOID' where PassAllocationId = ?",
                ClearingDemoSeeder.allocationId(1));

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Duyệt thử"), fmcApproverCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_INPUT_DATA_CHANGED.getMessage()));

        Map<String, Object> run = admin().queryForMap(
                "select Status, Notes from tblSettlementRun where SettlementRunId = ?", runId);
        assertThat(run.get("status")).isEqualTo("REJECTED");
        assertThat(run.get("notes")).isEqualTo("dữ liệu đầu vào đã đổi");

        Integer approvals = admin().queryForObject(
                "select count(*) from tblSettlementApproval where SettlementRunId = ?", Integer.class, runId);
        assertThat(approvals).isZero();
    }

    @Test
    @DisplayName("T17 Run without subsidy: FMC approves step 1 then SGTVT approves step 2 -> 200 OK, APPROVED, statements FINAL (B18, B19)")
    void t17_runWithoutSubsidy_bothStepsApproved_becomesFinal() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        // Step 1: FMC approves
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "FMC bước 1 duyệt"), fmcApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.status").value("LEVEL_1_APPROVED"));

        // Step 2: SGTVT approves
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "SGTVT bước 2 duyệt"), sgtvtApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.status").value("APPROVED"));

        String runStatus = admin().queryForObject(
                "select Status from tblSettlementRun where SettlementRunId = ?", String.class, runId);
        assertThat(runStatus).isEqualTo("APPROVED");

        // Verify statements transitioned to FINAL
        int nonFinalStatements = admin().queryForObject(
                "select count(*) from tblOperatorStatement where SettlementRunId = ? and RunVersion = 1 and Status <> 'FINAL'",
                Integer.class, runId);
        assertThat(nonFinalStatements).isZero();
    }

    @Test
    @DisplayName("T18 Approved run: calling approve again returns 409 Conflict SETTLEMENT_RUN_NOT_AWAITING_APPROVAL (B12)")
    void t18_approvedRun_callsApproveAgain_conflict() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "FMC duyệt"), fmcApproverCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "SGTVT duyệt"), sgtvtApproverCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Duyệt tiếp"), sgtvtApproverCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL.getMessage()));
    }

    @Test
    @DisplayName("T19 Same user approves step 1 and step 2: 409 Conflict APPROVER_ALREADY_DECIDED (B13, UP-CLR-15)")
    void t19_sameUserApprovesStep1ThenStep2_alreadyDecided() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        // Grant REGULATOR_APPROVER role to FMC_004 as well
        admin().update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, Reason, CreatedBy, UpdatedBy) "
                + "select ?, RoleId, timestamptz '2020-01-01', ?, 'T19 test', ?, ? from tblRole where RoleCode = 'REGULATOR_APPROVER'",
                accountId(seedEmail(FMC_004)), SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);

        // Step 1: FMC_004 approves
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Duyệt bước 1"), fmcApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.status").value("LEVEL_1_APPROVED"));

        // Step 2: FMC_004 tries to approve again
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Tự duyệt bước 2"), fmcApproverCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.APPROVER_ALREADY_DECIDED.getMessage()));
    }

    // ===== LIST APPROVALS (T20–T21) =====

    @Test
    @DisplayName("T20 GET /settlement-runs/{id}/approvals with SETTLEMENT:RUN or SETTLEMENT:APPROVE: 200 OK (B26)")
    void t20_listApprovals_success() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Duyệt cấp 1 FMC"), fmcApproverCookie))
                .andExpect(status().isOk());

        // Read by maker (SETTLEMENT:RUN)
        mvc.perform(get(RUNS + "/" + runId + "/approvals", makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].stepNo").value(1))
                .andExpect(jsonPath("$.data[0].decision").value("APPROVED"))
                .andExpect(jsonPath("$.data[0].comment").value("Duyệt cấp 1 FMC"));

        // Read by approver (SETTLEMENT:APPROVE)
        mvc.perform(get(RUNS + "/" + runId + "/approvals", fmcApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    @DisplayName("T21 Operator accountant calls GET .../approvals: 403 Forbidden UNAUTHORIZED (B26, Task)")
    void t21_operatorAccountantCallsListApprovals_forbidden() throws Exception {
        UUID runId = createAndCalculateRun();

        mvc.perform(get(RUNS + "/" + runId + "/approvals", transercoCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
    }


    // ===== UNI-73: AUTO_CONFIRMED STATEMENTS AND APPROVER FILES =====

    @Test
    @DisplayName("UNI-73 T5 submit with one CONFIRMED and one AUTO_CONFIRMED statement: 200 OK, PENDING_APPROVAL (B6)")
    void uni73_t5_submitAcceptsAutoConfirmed() throws Exception {
        UUID runId = createAndCalculateRun();
        mvc.perform(post(STATEMENTS + "/" + statementId(runId, "TRANSERCO", 1) + "/confirm", null, transercoCookie))
                .andExpect(status().isOk());
        autoConfirm(statementId(runId, "METRO", 1));

        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.status").value("PENDING_APPROVAL"));
    }

    @Test
    @DisplayName("UNI-73 T9 when both levels approve, CONFIRMED and AUTO_CONFIRMED statements both become FINAL (B8)")
    void uni73_t9_autoConfirmedBecomesFinal() throws Exception {
        UUID runId = createAndCalculateRun();
        mvc.perform(post(STATEMENTS + "/" + statementId(runId, "TRANSERCO", 1) + "/confirm", null, transercoCookie))
                .andExpect(status().isOk());
        autoConfirm(statementId(runId, "METRO", 1));
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Cấp 1"), fmcApproverCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Cấp 2"), sgtvtApproverCookie)).andExpect(status().isOk());

        assertThat(admin().queryForObject("select count(*) from tblOperatorStatement where SettlementRunId = ? "
                + "and RunVersion = 1 and Status = 'FINAL'", Integer.class, runId)).isEqualTo(2);
    }

    @Test
    @DisplayName("UNI-73 T16 reject with a reason but no file: 400 APPROVAL_REJECT_EVIDENCE_REQUIRED, run stays PENDING_APPROVAL (B14)")
    void uni73_t16_rejectWithoutEvidenceRefused() throws Exception {
        UUID runId = submittedRun();

        mvc.perform(post(RUNS + "/" + runId + "/reject", Map.of("comment", "Cần rà soát"), fmcApproverCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.APPROVAL_REJECT_EVIDENCE_REQUIRED.getMessage()));

        assertThat(runStatus(runId)).isEqualTo("PENDING_APPROVAL");
    }

    @Test
    @DisplayName("UNI-73 T17 reject with a file: 200 OK, REJECTED, and the approval history lists the file (B14, B16)")
    void uni73_t17_rejectWithEvidence() throws Exception {
        UUID runId = submittedRun();
        uploadDecisionProof(runId, fmcApproverCookie);

        mvc.perform(post(RUNS + "/" + runId + "/reject", Map.of("comment", "Cần rà soát"), fmcApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.status").value("REJECTED"));

        mvc.perform(get(RUNS + "/" + runId + "/approvals", makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].decision").value("REJECTED"))
                .andExpect(jsonPath("$.data[0].evidenceFiles.length()").value(1))
                .andExpect(jsonPath("$.data[0].evidenceFiles[0].fileName").value("proof.pdf"));
    }

    @Test
    @DisplayName("UNI-73 T18 approve with a file keeps the file on the approval; approve without a file still works (B15)")
    void uni73_t18_approveWithOptionalEvidence() throws Exception {
        UUID runId = submittedRun();
        uploadDecisionProof(runId, fmcApproverCookie);

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Cấp 1"), fmcApproverCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Cấp 2"), sgtvtApproverCookie)).andExpect(status().isOk());

        mvc.perform(get(RUNS + "/" + runId + "/approvals", makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.stepNo == 1)].evidenceFiles.length()").value(1))
                .andExpect(jsonPath("$.data[?(@.stepNo == 2)].evidenceFiles.length()").value(0));
    }

    @Test
    @DisplayName("UNI-73 T19 a waiting file can be deleted by its uploader; a file of a decision cannot: 409 EVIDENCE_LOCKED_AFTER_DISPUTE (B16)")
    void uni73_t19_deleteOnlyWhileWaiting() throws Exception {
        UUID runId = submittedRun();
        long waiting = uploadDecisionProof(runId, fmcApproverCookie);
        mvc.perform(deleteDecision(runId, waiting, fmcApproverCookie)).andExpect(status().isOk());

        long linked = uploadDecisionProof(runId, fmcApproverCookie);
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Cấp 1"), fmcApproverCookie)).andExpect(status().isOk());

        mvc.perform(deleteDecision(runId, linked, fmcApproverCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.EVIDENCE_LOCKED_AFTER_DISPUTE.getMessage()));
    }

    @Test
    @DisplayName("UNI-86 T4 the signed URL of a decision file still waiting for its decision: only its uploader gets it, another approver 404 EVIDENCE_NOT_FOUND (Q12, B16)")
    void uni86_t4_waitingFileSignedUrlOnlyForItsUploader() throws Exception {
        UUID runId = submittedRun();
        long waiting = uploadDecisionProof(runId, fmcApproverCookie);
        String path = RUNS + "/" + runId + "/decision-evidence/" + waiting + "/download-url";

        mvc.perform(get(path, sgtvtApproverCookie))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.EVIDENCE_NOT_FOUND.getMessage()));
        mvc.perform(get(path, fmcApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").isNotEmpty());
    }

    @Test
    @DisplayName("UNI-73 T20 the maker cannot upload a decision file: 422 MAKER_CANNOT_APPROVE (B14)")
    void uni73_t20_makerCannotUpload() throws Exception {
        UUID runId = submittedRun();

        mvc.perform(decisionUpload(runId, makerCookie))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.MAKER_CANNOT_APPROVE.getMessage()));
    }

    @Test
    @DisplayName("UNI-73 T21 a decision file cannot be uploaded while the run is CALCULATED: 409 SETTLEMENT_RUN_NOT_AWAITING_APPROVAL (B14)")
    void uni73_t21_uploadNeedsRunAwaitingApproval() throws Exception {
        UUID runId = createAndCalculateRun();

        mvc.perform(decisionUpload(runId, fmcApproverCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL.getMessage()));
    }

    @Test
    @DisplayName("UNI-73 T31 the Sở Giao thông Vận tải approver (sgtvt.*) approves step 2 of a run without subsidy: APPROVED (B1)")
    void uni73_t31_transportDepartmentApproves() throws Exception {
        UUID runId = submittedRun();
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Cấp 1"), fmcApproverCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Sở GTVT duyệt"), sgtvtApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.status").value("APPROVED"));
    }

    @Test
    @DisplayName("UNI-73 T32 the level-2 organization is SGTVT, Sở Giao thông Vận tải thành phố Hà Nội, type REGULATOR; no SXD remains (B1)")
    void uni73_t32_organizationIsTransportDepartment() {
        assertThat(admin().queryForObject("select OrganizationName from tblOrganization where OrganizationCode = 'SGTVT'", String.class))
                .isEqualTo("Sở Giao thông Vận tải thành phố Hà Nội");
        assertThat(admin().queryForObject("select OrganizationType from tblOrganization where OrganizationCode = 'SGTVT'", String.class))
                .isEqualTo("REGULATOR");
        assertThat(admin().queryForObject("select count(*) from tblOrganization where OrganizationCode = 'SXD'", Integer.class)).isZero();
    }

    @Test
    @DisplayName("UNI-73 T29 an approver's task list shows the run at their level and the auto-confirmed statements; the other level sees nothing (B19)")
    void uni73_t29_approverTasks() throws Exception {
        UUID runId = createAndCalculateRun();
        mvc.perform(post(STATEMENTS + "/" + statementId(runId, "TRANSERCO", 1) + "/confirm", null, transercoCookie))
                .andExpect(status().isOk());
        autoConfirm(statementId(runId, "METRO", 1));
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(get("/api/v1/settlement-tasks", fmcApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].taskType").value("APPROVE_RUN"))
                .andExpect(jsonPath("$.data[0].autoConfirmedStatementNos.length()").value(1));
        mvc.perform(get("/api/v1/settlement-tasks", sgtvtApproverCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    // A run submitted for approval: calculated, both statements confirmed, submitted by the maker.
    private UUID submittedRun() throws Exception {
        UUID runId = createAndCalculateRun();
        confirmAllStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());
        return runId;
    }

    // Marks a statement AUTO_CONFIRMED as the system would after the deadline (V26; confirmed by the SYSTEM account).
    private void autoConfirm(UUID statementId) {
        admin().update("update tblOperatorStatement set Status = 'AUTO_CONFIRMED', ConfirmedBy = ?, ConfirmedAt = now() "
                + "where OperatorStatementId = ?", SYSTEM_ID, statementId);
    }

    private String runStatus(UUID runId) {
        return admin().queryForObject("select Status from tblSettlementRun where SettlementRunId = ?", String.class, runId);
    }

    // Uploads one PDF to a statement so a dispute has its evidence (UNI-73 B12).
    private void uploadStatementProof(UUID statementId, Cookie session) throws Exception {
        mvc.perform(multipartTo(STATEMENTS + "/" + statementId + "/evidence", session)).andExpect(status().isCreated());
    }

    // Uploads one PDF for the coming decision of an approver and returns its id (UNI-73 B14).
    private long uploadDecisionProof(UUID runId, Cookie session) throws Exception {
        String body = mvc.perform(decisionUpload(runId, session)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).at("/data/statementEvidenceId").asLong();
    }

    private MockMultipartHttpServletRequestBuilder decisionUpload(UUID runId, Cookie session) {
        return multipartTo(RUNS + "/" + runId + "/decision-evidence", session);
    }

    private MockMultipartHttpServletRequestBuilder multipartTo(String path, Cookie session) {
        String token = UUID.randomUUID().toString();
        MockMultipartHttpServletRequestBuilder builder = MockMvcRequestBuilders.multipart(path.startsWith("/api") ? path : API + path);
        builder.file(new MockMultipartFile("file", "proof.pdf", "application/pdf", "proof".getBytes(StandardCharsets.UTF_8)))
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token);
        if (session != null) {
            builder.cookie(session);
        }
        return builder;
    }

    private MockHttpServletRequestBuilder deleteDecision(UUID runId, long evidenceId, Cookie session) {
        String token = UUID.randomUUID().toString();
        return MockMvcRequestBuilders.delete(RUNS + "/" + runId + "/decision-evidence/" + evidenceId)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token)
                .cookie(session);
    }

    // ===== HELPERS =====

    private void seed() {
        new ClearingDemoSeeder(appJdbc, systemLogService, clock).run();
    }

    private ResultActions createRun(Cookie session, String periodMonth) throws Exception {
        return mvc.perform(post(RUNS, Map.of("periodMonth", periodMonth), session));
    }

    private ResultActions calculate(Cookie session, UUID runId) throws Exception {
        return mvc.perform(post(RUNS + "/" + runId + "/calculations", null, session));
    }

    private UUID openRun(Cookie session, String periodMonth) throws Exception {
        String body = createRun(session, periodMonth).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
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

    private void confirmAllStatements(UUID runId) throws Exception {
        UUID transercoId = statementId(runId, "TRANSERCO", 1);
        UUID metroId = statementId(runId, "METRO", 1);
        mvc.perform(post(STATEMENTS + "/" + transercoId + "/confirm", null, transercoCookie))
                .andExpect(status().isOk());
        mvc.perform(post(STATEMENTS + "/" + metroId + "/confirm", null, metroCookie))
                .andExpect(status().isOk());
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
