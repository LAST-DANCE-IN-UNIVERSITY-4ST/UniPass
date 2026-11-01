package vn.unipass.clearing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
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
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.EvidenceValidator;

/**
 * Scenario tests for operator statements, dispute evidence, and recalculation (TEST.md T1–T25).
 * Tests run against real PostgreSQL using demo seeder allocations (300k and 500k cases).
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-13, 14, 19, 20, 29; UP-IAM-11; 08 §4.10, §4.14.
 */
@Import(OperatorStatementScenarioTest.ClearingTestBeans.class)
@TestPropertySource(properties = "unipass.seed.wallet-demo.enabled=false")
class OperatorStatementScenarioTest extends AuthScenarioSupport {

    private static final String RUNS = "/api/v1/settlement-runs";
    private static final String STATEMENTS = "/api/v1/operator-statements";
    private static final Instant OCTOBER_31 = OffsetDateTime.parse("2026-10-31T10:00:00+07:00").toInstant();
    private static final String TRANSERCO_ACCOUNTANT = "transerco.operator-accountant";
    private static final String METRO_ACCOUNTANT = "metro.operator-accountant";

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
            int lastSlash = key.lastIndexOf('/');
            String filename = (lastSlash >= 0) ? key.substring(lastSlash + 1) : key;
            return new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return filename;
                }
            };
        }

        @Override
        public void delete(String key) {
            storage.remove(key);
        }

        @Override
        public boolean exists(String key) {
            return storage.containsKey(key);
        }

        public void clear() {
            storage.clear();
        }
    }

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
            return new InMemoryEvidenceStorage();
        }
    }

    @Autowired
    FakeRideQuery rides;

    @Autowired
    EvidenceStorage fakeEvidenceStorage;

    @Autowired
    SystemLogService systemLogService;

    @Autowired
    JdbcTemplate appJdbc;

    UUID runId;
    UUID transercoStatementId;
    UUID metroStatementId;
    Cookie makerCookie;
    Cookie transercoCookie;
    Cookie metroCookie;

    @BeforeEach
    void setUp() throws Exception {
        cleanClearingData();
        rides.clear();
        if (fakeEvidenceStorage instanceof InMemoryEvidenceStorage inMemory) {
            inMemory.clear();
        }
        clock.set(OCTOBER_31);

        JdbcTemplate db = admin();
        db.update("update tblUserRole set ValidFrom = timestamptz '2020-01-01' where UserAccountId in "
                + "(select UserAccountId from tblUserAccount where UserType = 'STAFF')");

        // Seed demo passes and allocations
        new ClearingDemoSeeder(appJdbc, systemLogService, clock).run();
        UUID case300 = ClearingDemoSeeder.allocationId(1);
        db.update("delete from tblPassAllocationLine where PassAllocationId = ?", case300);
        db.update("delete from tblPassAllocation where PassAllocationId = ?", case300);

        // Login actors
        makerCookie = staffSession(FMC_003);
        transercoCookie = staffSession(TRANSERCO_ACCOUNTANT);
        metroCookie = staffSession(METRO_ACCOUNTANT);

        // Open and calculate October 2026 run
        runId = openRun(makerCookie, "2026-10");
        calculate(makerCookie, runId).andExpect(status().isOk());

        // Locate statement IDs for TRANSERCO and METRO
        transercoStatementId = db.queryForObject(
                "select OperatorStatementId from tblOperatorStatement where SettlementRunId = ? and RunVersion = 1 "
                        + "and OrganizationId = (select OrganizationId from tblOrganization where OrganizationCode = 'TRANSERCO')",
                UUID.class, runId);
        metroStatementId = db.queryForObject(
                "select OperatorStatementId from tblOperatorStatement where SettlementRunId = ? and RunVersion = 1 "
                        + "and OrganizationId = (select OrganizationId from tblOrganization where OrganizationCode = 'METRO')",
                UUID.class, runId);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        cleanClearingData();
    }

    // ===== STATEMENTS VIEWING & SCOPE (T1–T6) =====

    @Test
    @DisplayName("T1 Transerco accountant lists statements: only sees Transerco statement (UP-IAM-11, B1, B6)")
    void t1_transercoAccountantOnlySeesTransercoStatement() throws Exception {
        mvc.perform(get(RUNS + "/" + runId + "/statements", transercoCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].organizationCode").value("TRANSERCO"))
                .andExpect(jsonPath("$.data[0].operatorStatementId").value(transercoStatementId.toString()));
    }

    @Test
    @DisplayName("T2 Metro accountant cannot view Transerco statement: 403 UNAUTHORIZED (UP-IAM-11, B1, B2, Task)")
    void t2_metroAccountantCannotViewTransercoStatement() throws Exception {
        mvc.perform(get(STATEMENTS + "/" + transercoStatementId, metroCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
    }

    @Test
    @DisplayName("T3 Metro accountant views Metro statement: 200 OK (UP-IAM-11, B1)")
    void t3_metroAccountantCanViewMetroStatement() throws Exception {
        mvc.perform(get(STATEMENTS + "/" + metroStatementId, metroCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statement.organizationCode").value("METRO"))
                .andExpect(jsonPath("$.data.statement.operatorStatementId").value(metroStatementId.toString()));
    }

    @Test
    @DisplayName("T4 FMC clearing operator sees both statements: length 2 (UP-CLR-19, B3)")
    void t4_fmcOperatorSeesBothStatements() throws Exception {
        mvc.perform(get(RUNS + "/" + runId + "/statements", makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    @DisplayName("T5 Transerco statement detail has route breakdown: bus 20 boardings, 50 km, 209,924 VND (UP-CLR-19, B4, B5, Task)")
    void t5_transercoRouteBreakdown() throws Exception {
        mvc.perform(get(STATEMENTS + "/" + transercoStatementId, transercoCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statement.organizationCode").value("TRANSERCO"))
                .andExpect(jsonPath("$.data.routeItems.length()").value(Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.routeItems[0].routeCode").value("DEMO-BUS-01"))
                .andExpect(jsonPath("$.data.routeItems[0].boardingsCount").value(20))
                .andExpect(jsonPath("$.data.routeItems[0].totalDistanceM").value(50000))
                .andExpect(jsonPath("$.data.routeItems[0].totalDistanceKm").value(50.0))
                .andExpect(jsonPath("$.data.routeItems[0].amountVnd").value(209924));
    }

    @Test
    @DisplayName("T6 Metro statement detail has route breakdown: metro 10 boardings, 40 km, 290,076 VND (UP-CLR-19, B4, B5, Task)")
    void t6_metroRouteBreakdown() throws Exception {
        mvc.perform(get(STATEMENTS + "/" + metroStatementId, metroCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statement.organizationCode").value("METRO"))
                .andExpect(jsonPath("$.data.routeItems.length()").value(Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.routeItems[0].routeCode").value("DEMO-METRO-01"))
                .andExpect(jsonPath("$.data.routeItems[0].boardingsCount").value(10))
                .andExpect(jsonPath("$.data.routeItems[0].totalDistanceM").value(40000))
                .andExpect(jsonPath("$.data.routeItems[0].totalDistanceKm").value(40.0))
                .andExpect(jsonPath("$.data.routeItems[0].amountVnd").value(290076));
    }

    // ===== EVIDENCE UPLOAD & VALIDATION (T7–T12, T25) =====

    @Test
    @DisplayName("T7 Transerco accountant uploads valid PDF (100 KB): 201 Created (UP-CLR-29, B21, B28)")
    void t7_uploadValidEvidence() throws Exception {
        byte[] pdfContent = "%PDF-1.4 mock evidence content".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "evidence.pdf", "application/pdf", pdfContent);

        mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.fileName").value("evidence.pdf"))
                .andExpect(jsonPath("$.data.contentType").value("application/pdf"))
                .andExpect(jsonPath("$.data.sizeBytes").value(pdfContent.length))
                .andExpect(jsonPath("$.data.sha256").value(EvidenceValidator.sha256(pdfContent)));
    }

    @Test
    @DisplayName("T8 6 MB file is refused: 400 EVIDENCE_FILE_SIZE_EXCEEDED (UP-CLR-29, B23, Task)")
    void t8_refuse6MbFile() throws Exception {
        byte[] largeContent = new byte[6 * 1024 * 1024]; // 6 MB
        MockMultipartFile file = new MockMultipartFile("file", "huge.pdf", "application/pdf", largeContent);

        mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.EVIDENCE_FILE_SIZE_EXCEEDED.getMessage()));
    }

    @Test
    @DisplayName("T9 .docx file is refused: 400 EVIDENCE_FILE_TYPE_UNSUPPORTED (UP-CLR-29, B22, Task)")
    void t9_refuseDocxFile() throws Exception {
        byte[] docxContent = "PK mock docx".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", docxContent);

        mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.EVIDENCE_FILE_TYPE_UNSUPPORTED.getMessage()));
    }

    @Test
    @DisplayName("T10 6th evidence file is refused: 400 EVIDENCE_FILE_COUNT_EXCEEDED (UP-CLR-29, B24, Task)")
    void t10_refuse6thFile() throws Exception {
        byte[] content = "file content".getBytes(StandardCharsets.UTF_8);
        for (int i = 1; i <= 5; i++) {
            MockMultipartFile file = new MockMultipartFile("file", "evidence" + i + ".png", "image/png", content);
            mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                    .andExpect(status().isCreated());
        }

        MockMultipartFile sixth = new MockMultipartFile("file", "evidence6.png", "image/png", content);
        mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", sixth, transercoCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.EVIDENCE_FILE_COUNT_EXCEEDED.getMessage()));
    }

    @Test
    @DisplayName("T11 0-byte file is refused: 400 EVIDENCE_FILE_EMPTY (UP-CLR-29, B23)")
    void t11_refuseEmptyFile() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", empty, transercoCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.EVIDENCE_FILE_EMPTY.getMessage()));
    }

    @Test
    @DisplayName("T12 Transerco accountant can delete evidence while statement is DRAFT: 200 OK (UP-CLR-29, B29)")
    void t12_deleteEvidenceWhileDraft() throws Exception {
        byte[] content = "temp evidence".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "temp.pdf", "application/pdf", content);

        String uploadResp = mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long evidenceId = objectMapper.readTree(uploadResp).at("/data/statementEvidenceId").asLong();

        mvc.perform(deleteRequest(STATEMENTS + "/" + transercoStatementId + "/evidence/" + evidenceId, transercoCookie))
                .andExpect(status().isOk());

        // Verify gone
        assertThat(count("select count(*) from tblStatementEvidence where StatementEvidenceId = " + evidenceId)).isZero();
    }

    @Test
    @DisplayName("T25 Uploaded evidence computes and stores correct Sha256 in DB (UP-CLR-29, B27)")
    void t25_sha256StoredCorrectlyInDb() throws Exception {
        byte[] content = "UniPass unique evidence 2026".getBytes(StandardCharsets.UTF_8);
        String expectedHash = EvidenceValidator.sha256(content);
        MockMultipartFile file = new MockMultipartFile("file", "sha_check.pdf", "application/pdf", content);

        String uploadResp = mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long evidenceId = objectMapper.readTree(uploadResp).at("/data/statementEvidenceId").asLong();

        String dbHash = admin().queryForObject(
                "select trim(Sha256) from tblStatementEvidence where StatementEvidenceId = ?", String.class, evidenceId);
        assertThat(dbHash).isEqualTo(expectedHash);
    }

    // ===== STATEMENT DISPUTE & LOCKING (T13–T18) =====

    @Test
    @DisplayName("T13 Transerco accountant disputes statement: status DISPUTED, run stays CALCULATED (UP-CLR-13, 14, B12, B13)")
    void t13_disputeStatement() throws Exception {
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/dispute",
                Map.of("comment", "Sản lượng tuyến DEMO-BUS-01 không khớp đối soát nội bộ"), transercoCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statement.status").value("DISPUTED"))
                .andExpect(jsonPath("$.data.statement.confirmComment").value("Sản lượng tuyến DEMO-BUS-01 không khớp đối soát nội bộ"));

        // Verify run stays in CALCULATED
        String runStatus = admin().queryForObject(
                "select Status from tblSettlementRun where SettlementRunId = ?", String.class, runId);
        assertThat(runStatus).isEqualTo("CALCULATED");
    }

    @Test
    @DisplayName("T14 Dispute with blank comment is rejected: 400 STATEMENT_DISPUTE_REASON_REQUIRED (UP-CLR-13, B12)")
    void t14_disputeWithoutReasonRejected() throws Exception {
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/dispute",
                Map.of("comment", "   "), transercoCookie))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.STATEMENT_DISPUTE_REASON_REQUIRED.getMessage()));
    }

    @Test
    @DisplayName("T15 After statement is DISPUTED, deleting evidence is locked: 409 EVIDENCE_LOCKED_AFTER_DISPUTE (UP-CLR-29, B30)")
    void t15_cannotDeleteEvidenceAfterDispute() throws Exception {
        byte[] content = "dispute proof".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "proof.pdf", "application/pdf", content);

        String uploadResp = mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long evidenceId = objectMapper.readTree(uploadResp).at("/data/statementEvidenceId").asLong();

        // Dispute
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/dispute",
                Map.of("comment", "Sai so lieu"), transercoCookie)).andExpect(status().isOk());

        // Try deleting evidence
        mvc.perform(deleteRequest(STATEMENTS + "/" + transercoStatementId + "/evidence/" + evidenceId, transercoCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.EVIDENCE_LOCKED_AFTER_DISPUTE.getMessage()));
    }

    @Test
    @DisplayName("T16 After statement is DISPUTED, uploading new evidence is rejected: 409 STATEMENT_NOT_DRAFT (UP-CLR-29, B28)")
    void t16_cannotUploadEvidenceAfterDispute() throws Exception {
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/dispute",
                Map.of("comment", "Sai so lieu"), transercoCookie)).andExpect(status().isOk());

        MockMultipartFile file = new MockMultipartFile("file", "late.pdf", "application/pdf", "late".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.STATEMENT_NOT_DRAFT.getMessage()));
    }

    @Test
    @DisplayName("T17 Metro accountant cannot download Transerco evidence: 403 UNAUTHORIZED (UP-CLR-29, B32, Task)")
    void t17_metroAccountantCannotDownloadTransercoEvidence() throws Exception {
        byte[] content = "confidential transerco proof".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "transerco_proof.pdf", "application/pdf", content);

        String uploadResp = mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long evidenceId = objectMapper.readTree(uploadResp).at("/data/statementEvidenceId").asLong();

        mvc.perform(get(STATEMENTS + "/" + transercoStatementId + "/evidence/" + evidenceId + "/download", metroCookie))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.UNAUTHORIZED.getMessage()));
    }

    @Test
    @DisplayName("T18 Transerco accountant downloads Transerco evidence: 200 OK, bytes match (UP-CLR-29, B32)")
    void t18_transercoAccountantDownloadsEvidence() throws Exception {
        byte[] content = "valid transerco proof bytes".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "valid_proof.pdf", "application/pdf", content);

        String uploadResp = mvc.perform(multipartRequest(STATEMENTS + "/" + transercoStatementId + "/evidence", file, transercoCookie))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long evidenceId = objectMapper.readTree(uploadResp).at("/data/statementEvidenceId").asLong();

        byte[] downloaded = mvc.perform(get(STATEMENTS + "/" + transercoStatementId + "/evidence/" + evidenceId + "/download", transercoCookie))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, Matchers.containsString("valid_proof.pdf")))
                .andReturn().getResponse().getContentAsByteArray();

        assertThat(downloaded).isEqualTo(content);
    }

    // ===== RECALCULATION & SUPERSEDED STATEMENTS (T19–T24) =====

    @Test
    @DisplayName("T19 Maker recalculates run: RunVersion = 2, V1 statements SUPERSEDED, V2 in DRAFT (UP-CLR-14, 20, B17, B18)")
    void t19_recalculateIncrementsVersionAndSupersedesOld() throws Exception {
        // Transerco disputes statement
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/dispute",
                Map.of("comment", "Sai so lieu"), transercoCookie)).andExpect(status().isOk());

        // Maker recalculates
        mvc.perform(post(RUNS + "/" + runId + "/recalculations", null, makerCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.runVersion").value(2))
                .andExpect(jsonPath("$.data.run.status").value("CALCULATED"))
                .andExpect(jsonPath("$.data.statements.length()").value(2))
                .andExpect(jsonPath("$.data.statements[0].runVersion").value(2))
                .andExpect(jsonPath("$.data.statements[0].status").value("DRAFT"))
                .andExpect(jsonPath("$.data.statements[1].runVersion").value(2))
                .andExpect(jsonPath("$.data.statements[1].status").value("DRAFT"));

        // Check V1 statements in DB are now SUPERSEDED
        String v1Status = admin().queryForObject(
                "select Status from tblOperatorStatement where OperatorStatementId = ?", String.class, transercoStatementId);
        assertThat(v1Status).isEqualTo("SUPERSEDED");
    }

    @Test
    @DisplayName("T20 Transerco accountant reads V1 statement (?version=1): figures preserved, SUPERSEDED, comment intact (UP-CLR-20, B6, B7, B20)")
    void t20_readSupersededVersion1Statement() throws Exception {
        // Dispute then recalculate
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/dispute",
                Map.of("comment", "Lý do tranh chấp V1"), transercoCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/recalculations", null, makerCookie)).andExpect(status().isOk());

        // Query version 1 statements
        mvc.perform(get(RUNS + "/" + runId + "/statements?version=1", transercoCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].runVersion").value(1))
                .andExpect(jsonPath("$.data[0].status").value("SUPERSEDED"))
                .andExpect(jsonPath("$.data[0].grossRevenueVnd").value(209924))
                .andExpect(jsonPath("$.data[0].confirmComment").value("Lý do tranh chấp V1"));
    }

    @Test
    @DisplayName("T21 Non-maker cannot recalculate run: 403 SETTLEMENT_RUN_NOT_MAKER (UP-CLR-14, B15)")
    void t21_nonMakerCannotRecalculate() throws Exception {
        admin().update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, Reason, CreatedBy, UpdatedBy) "
                + "select ?, RoleId, timestamptz '2020-01-01', ?, ?, ?, ? from tblRole where RoleCode = 'CLEARING_OPERATOR'",
                accountId(seedEmail(FMC_004)), SYSTEM_ID, "T21 non-maker test", SYSTEM_ID, SYSTEM_ID);
        Cookie otherMaker = staffSession(FMC_004);
        mvc.perform(post(RUNS + "/" + runId + "/recalculations", null, otherMaker))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_MAKER.getMessage()));
    }

    @Test
    @DisplayName("T22 Transerco accountant confirms V2 statement: 200 OK, CONFIRMED (UP-CLR-13, B11)")
    void t22_confirmV2TransercoStatement() throws Exception {
        // Dispute then recalculate to get V2
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/dispute",
                Map.of("comment", "Sai so lieu V1"), transercoCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/recalculations", null, makerCookie)).andExpect(status().isOk());

        UUID v2TransercoId = admin().queryForObject(
                "select OperatorStatementId from tblOperatorStatement where SettlementRunId = ? and RunVersion = 2 "
                        + "and OrganizationId = (select OrganizationId from tblOrganization where OrganizationCode = 'TRANSERCO')",
                UUID.class, runId);

        mvc.perform(post(STATEMENTS + "/" + v2TransercoId + "/confirm",
                Map.of("comment", "Đã khớp sau khi tính lại"), transercoCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statement.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.statement.confirmComment").value("Đã khớp sau khi tính lại"));
    }

    @Test
    @DisplayName("T23 Metro accountant confirms V2 statement: 200 OK, CONFIRMED (UP-CLR-13, B11)")
    void t23_confirmV2MetroStatement() throws Exception {
        // Dispute then recalculate to get V2
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/dispute",
                Map.of("comment", "Sai so lieu V1"), transercoCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/recalculations", null, makerCookie)).andExpect(status().isOk());

        UUID v2MetroId = admin().queryForObject(
                "select OperatorStatementId from tblOperatorStatement where SettlementRunId = ? and RunVersion = 2 "
                        + "and OrganizationId = (select OrganizationId from tblOrganization where OrganizationCode = 'METRO')",
                UUID.class, runId);

        mvc.perform(post(STATEMENTS + "/" + v2MetroId + "/confirm", null, metroCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statement.status").value("CONFIRMED"));
    }

    @Test
    @DisplayName("T24 Confirming an already CONFIRMED statement is rejected: 409 STATEMENT_NOT_DRAFT (UP-CLR-13, B10)")
    void t24_cannotConfirmAlreadyConfirmedStatement() throws Exception {
        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/confirm", null, transercoCookie))
                .andExpect(status().isOk());

        mvc.perform(post(STATEMENTS + "/" + transercoStatementId + "/confirm", null, transercoCookie))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.STATEMENT_NOT_DRAFT.getMessage()));
    }

    // ===== HELPERS =====

    private ResultActions calculate(Cookie session, UUID runId) throws Exception {
        return mvc.perform(post(RUNS + "/" + runId + "/calculations", null, session));
    }

    private UUID openRun(Cookie session, String periodMonth) throws Exception {
        String body = mvc.perform(post(RUNS, Map.of("periodMonth", periodMonth), session))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        return UUID.fromString(json.at("/data/run/settlementRunId").asText());
    }

    private MockMultipartHttpServletRequestBuilder multipartRequest(String path, MockMultipartFile file, Cookie session) {
        String token = UUID.randomUUID().toString();
        MockMultipartHttpServletRequestBuilder builder = MockMvcRequestBuilders.multipart(path.startsWith("/api") ? path : API + path);
        builder.file(file)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token);
        if (session != null) {
            builder.cookie(session);
        }
        return builder;
    }

    private MockHttpServletRequestBuilder deleteRequest(String path, Cookie session) {
        String token = UUID.randomUUID().toString();
        MockHttpServletRequestBuilder builder = MockMvcRequestBuilders.delete(path.startsWith("/api") ? path : API + path)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token);
        if (session != null) {
            builder.cookie(session);
        }
        return builder;
    }

    private int count(String sql) {
        Integer n = admin().queryForObject(sql, Integer.class);
        return n == null ? 0 : n;
    }

    private static void cleanClearingData() {
        JdbcTemplate db = admin();
        db.update("truncate tblSettlementRun, tblPassAllocation cascade");
        db.update("delete from tblPassengerTicket where TicketNo like 'DEMO-CLR-%'");
        db.update("delete from tblTransitAccount where TransitAccountId = ?", ClearingDemoSeeder.transitAccountId());
        db.update("delete from tblPassenger where PassengerId = ?", ClearingDemoSeeder.passengerId());
        db.update("delete from tblRoute where RouteCode like 'DEMO-%'");
        db.update("delete from tblUserRole where Reason = 'T21 non-maker test'");
    }
}

