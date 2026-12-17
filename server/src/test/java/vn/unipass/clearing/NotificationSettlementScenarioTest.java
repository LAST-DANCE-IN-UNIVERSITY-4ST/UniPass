package vn.unipass.clearing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.auth.AuthScenarioSupport;
import vn.unipass.config.ClearingProperties;
import vn.unipass.database.ClearingDemoSeeder;
import vn.unipass.service.OperatorStatementService;
import vn.unipass.service.SystemLogService;

/**
 * UNI-81 TEST.md T4, T5, T27 to T34: who is told at each step of a settlement run, on a real PostgreSQL with the seeded staff and the
 * demo allocations of the 300,000 and 500,000 VND cases. The run is calculated, submitted, approved and rejected through the HTTP API;
 * the notifications are read back from tblNotification. Money in the texts is compared with the amounts stored on the run and on the
 * statements, written here with dots by the JDK, not by the code under test.
 * Source: .vibe/UNI-81/SPECS.md B15, B19, B20, Q7, Q19, Q24 to Q29; docs/specs/kien/srs-08-bu-tru.md UP-CLR-13, 14, 22, 26, 27, 28, 30, 32.
 */
@Import(SettlementApprovalScenarioTest.ClearingTestBeans.class)
@TestPropertySource(properties = {
        "unipass.tap.gps-stop-radius-meters=100",
        "unipass.tap.same-trip-minutes=30",
        "unipass.seed.wallet-demo.enabled=false",
        "spring.data.redis.port=1",
        "spring.data.redis.connect-timeout=300ms",
        "spring.data.redis.timeout=300ms"
})
class NotificationSettlementScenarioTest extends AuthScenarioSupport {

    private static final String RUNS = "/api/v1/settlement-runs";
    private static final String STATEMENTS = "/api/v1/operator-statements";
    private static final Instant OCTOBER_31 = OffsetDateTime.parse("2026-10-31T10:00:00+07:00").toInstant();

    private static final String MAKER = FMC_003;
    private static final String STEP_ONE_APPROVER = FMC_004;
    private static final String TRANSERCO_ACCOUNTANT = "transerco.operator-accountant";
    private static final String METRO_ACCOUNTANT = "metro.operator-accountant";
    private static final String REGULATOR_APPROVER = "sgtvt.regulator-approver";
    private static final String FINANCE_APPROVER = "stc.finance-approver";

    @Autowired
    FakeRideQuery rides;

    @Autowired
    SystemLogService systemLogService;

    @Autowired
    JdbcTemplate appJdbc;

    @Autowired
    OperatorStatementService operatorStatementService;

    @Autowired
    ClearingProperties clearingProperties;

    private Cookie makerCookie;
    private Cookie stepOneCookie;
    private Cookie regulatorCookie;
    private Cookie financeCookie;
    private Cookie transercoCookie;
    private Cookie metroCookie;

    @BeforeEach
    void setUp() throws Exception {
        cleanClearingData();
        rides.clear();
        clock.set(OCTOBER_31);
        admin().update("update tblUserRole set ValidFrom = timestamptz '2020-01-01' where UserAccountId in "
                + "(select UserAccountId from tblUserAccount where UserType = 'STAFF')");
        makerCookie = staffSession(MAKER);
        stepOneCookie = staffSession(STEP_ONE_APPROVER);
        regulatorCookie = staffSession(REGULATOR_APPROVER);
        financeCookie = staffSession(FINANCE_APPROVER);
        transercoCookie = staffSession(TRANSERCO_ACCOUNTANT);
        metroCookie = staffSession(METRO_ACCOUNTANT);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        cleanClearingData();
    }

    // ----------------------------------------------------------------------------------------------- helpers

    private UUID who(String loginLocalPart) {
        return accountId(seedEmail(loginLocalPart));
    }

    // The notifications an account holds for one event code on one channel, oldest first.
    private List<Map<String, Object>> notices(String loginLocalPart, String templateCode, String channel) {
        return admin().queryForList("select n.* from tblNotification n join tblNotificationTemplate t on t.NotificationTemplateId = n.NotificationTemplateId "
                + "where n.UserAccountId = ? and t.TemplateCode = ? and n.Channel = ? order by n.NotificationId", who(loginLocalPart), templateCode, channel);
    }

    private int noticeCount(String loginLocalPart, String templateCode) {
        return notices(loginLocalPart, templateCode, "IN_APP").size();
    }

    private String body(Map<String, Object> notice) {
        return (String) notice.get("body");
    }

    // 300000 is written 300.000đ, with the German dot separator of the JDK, so the test does not use the code under test to write money.
    private static String vnd(long amount) {
        return String.format(Locale.GERMANY, "%,d", amount) + "đ";
    }

    private String fullName(String loginLocalPart) {
        return admin().queryForObject("select s.FullName from tblStaff s where s.StaffId = ?", String.class, who(loginLocalPart));
    }

    private String organizationNameOf(String loginLocalPart) {
        return admin().queryForObject("select o.OrganizationName from tblStaff s join tblOrganization o on o.OrganizationId = s.OrganizationId "
                + "where s.StaffId = ?", String.class, who(loginLocalPart));
    }

    private Map<String, Object> statement(UUID runId, String orgCode, int version) {
        return admin().queryForMap("select s.StatementNo, s.GrossRevenueVnd, s.NetPayableVnd, o.OrganizationName from tblOperatorStatement s "
                + "join tblOrganization o on o.OrganizationId = s.OrganizationId where s.SettlementRunId = ? and s.RunVersion = ? "
                + "and o.OrganizationCode = ?", runId, version, orgCode);
    }

    private Map<String, Object> runRow(UUID runId) {
        return admin().queryForMap("select RunNo, TotalGrossRevenueVnd, TotalNetPayableVnd from tblSettlementRun where SettlementRunId = ?", runId);
    }

    private void seed() {
        new ClearingDemoSeeder(appJdbc, systemLogService, clock).run();
    }

    private UUID calculatedRun() throws Exception {
        seed();
        String created = mvc.perform(post(RUNS, Map.of("periodMonth", "2026-10"), makerCookie)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID runId = UUID.fromString(objectMapper.readTree(created).at("/data/run/settlementRunId").asText());
        mvc.perform(post(RUNS + "/" + runId + "/calculations", null, makerCookie)).andExpect(status().isOk());
        return runId;
    }

    private UUID statementId(UUID runId, String orgCode, int version) {
        return admin().queryForObject("select OperatorStatementId from tblOperatorStatement where SettlementRunId = ? and RunVersion = ? "
                + "and OrganizationId = (select OrganizationId from tblOrganization where OrganizationCode = ?)", UUID.class, runId, version, orgCode);
    }

    private void confirmAll(UUID runId) throws Exception {
        mvc.perform(post(STATEMENTS + "/" + statementId(runId, "TRANSERCO", 1) + "/confirm", null, transercoCookie)).andExpect(status().isOk());
        mvc.perform(post(STATEMENTS + "/" + statementId(runId, "METRO", 1) + "/confirm", null, metroCookie)).andExpect(status().isOk());
    }

    private UUID submittedRun() throws Exception {
        UUID runId = calculatedRun();
        confirmAll(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());
        return runId;
    }

    private void approve(UUID runId, Cookie who, String comment) throws Exception {
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", comment), who)).andExpect(status().isOk());
    }

    private MockMultipartHttpServletRequestBuilder upload(String path, Cookie session) {
        String token = UUID.randomUUID().toString();
        MockMultipartHttpServletRequestBuilder builder = MockMvcRequestBuilders.multipart(path);
        builder.file(new MockMultipartFile("file", "proof.pdf", "application/pdf", "proof".getBytes(StandardCharsets.UTF_8)))
                .cookie(new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token).cookie(session);
        return builder;
    }

    private void rejectAsStepOne(UUID runId, String reason) throws Exception {
        mvc.perform(upload(RUNS + "/" + runId + "/decision-evidence", stepOneCookie)).andExpect(status().isCreated());
        mvc.perform(post(RUNS + "/" + runId + "/reject", Map.of("comment", reason), stepOneCookie)).andExpect(status().isOk());
    }

    private void markRunSubsidised(UUID runId) {
        admin().update("update tblSettlementRun set TotalSubsidyVnd = 100000 where SettlementRunId = ?", runId);
    }

    private static void cleanClearingData() {
        JdbcTemplate db = admin();
        db.update("delete from tblNotification");
        db.execute("drop trigger if exists uni66_t33 on tblPassAllocation");
        db.execute("drop function if exists uni66_t33_skip()");
        db.update("truncate tblSettlementRun, tblPassAllocation cascade");
        db.update("delete from tblUserRole where Reason like 'T%' or Reason like 'UNI%'");
        db.update("delete from tblPassengerTicket where TicketNo like 'DEMO-CLR-%'");
        db.update("delete from tblTransitAccount where TransitAccountId = ?", ClearingDemoSeeder.transitAccountId());
        db.update("delete from tblPassenger where PassengerId = ?", ClearingDemoSeeder.passengerId());
        db.update("delete from tblRoute where RouteCode like 'DEMO-%'");
    }

    // ----------------------------------------------------------------------------------------------- T28

    @Test
    @DisplayName("T28 a calculation tells each operator accountant about the own statement only, with the figures, the period and the deadline; a recalculation tells them again for version 2; the maker is not told (UP-CLR-13, 22, 30)")
    void t28_calculationAndRecalculationTellTheAccountants() throws Exception {
        UUID runId = calculatedRun();

        Map<String, Object> transerco = statement(runId, "TRANSERCO", 1);
        Map<String, Object> metro = statement(runId, "METRO", 1);
        List<Map<String, Object>> forTranserco = notices(TRANSERCO_ACCOUNTANT, "SETTLEMENT_STATEMENT_READY", "IN_APP");
        List<Map<String, Object>> forMetro = notices(METRO_ACCOUNTANT, "SETTLEMENT_STATEMENT_READY", "IN_APP");
        assertThat(forTranserco).hasSize(1);
        assertThat(forTranserco.get(0).get("title")).isEqualTo("Sao kê " + transerco.get("statementno") + " chờ bạn xác nhận");
        assertThat(body(forTranserco.get(0))).contains("01/10/2026 – 31/10/2026").contains("phiên bản 1").contains(transerco.get("statementno").toString())
                .contains("doanh thu " + vnd((Long) transerco.get("grossrevenuevnd"))).contains("thực nhận " + vnd((Long) transerco.get("netpayablevnd")))
                .contains("quá hạn hệ thống sẽ tự xác nhận").doesNotContain(metro.get("statementno").toString());
        assertThat(forMetro).hasSize(1);
        assertThat(body(forMetro.get(0))).contains(metro.get("statementno").toString()).doesNotContain(transerco.get("statementno").toString());
        assertThat(notices(TRANSERCO_ACCOUNTANT, "SETTLEMENT_STATEMENT_READY", "EMAIL")).hasSize(1);
        assertThat(noticeCount(MAKER, "SETTLEMENT_STATEMENT_READY")).isZero();

        mvc.perform(post(RUNS + "/" + runId + "/recalculations", null, makerCookie)).andExpect(status().isOk());

        List<Map<String, Object>> afterRecalculation = notices(TRANSERCO_ACCOUNTANT, "SETTLEMENT_STATEMENT_READY", "IN_APP");
        assertThat(afterRecalculation).hasSize(2);
        assertThat(body(afterRecalculation.get(1))).contains("phiên bản 2").contains(statement(runId, "TRANSERCO", 2).get("statementno").toString());
    }

    // The stored payload of the newest notification of an account for one event code on the in-app channel, as text.
    private String payloadOf(String loginLocalPart, String templateCode) {
        return admin().queryForObject("select n.Payload::text from tblNotification n join tblNotificationTemplate t on t.NotificationTemplateId = n.NotificationTemplateId "
                + "where n.UserAccountId = ? and t.TemplateCode = ? and n.Channel = 'IN_APP' order by n.NotificationId desc limit 1", String.class,
                who(loginLocalPart), templateCode);
    }

    // ----------------------------------------------------------------------------------------------- T12, T23, T24 (data side)

    @Test
    @DisplayName("T12 T24 the notification of a new statement carries the id of the accountant's own statement and the detail lines of that statement (UNI-98 Q4 A, Q13)")
    void t12_newStatementPayloadCarriesTheStatementIdAndTheLines() throws Exception {
        UUID runId = calculatedRun();
        Map<String, Object> transerco = statement(runId, "TRANSERCO", 1);
        UUID statementId = statementId(runId, "TRANSERCO", 1);

        String payload = payloadOf(TRANSERCO_ACCOUNTANT, "SETTLEMENT_STATEMENT_READY");

        assertThat(payload).contains("\"settlementRunId\": \"" + runId + "\"").contains("\"operatorStatementId\": \"" + statementId + "\"");
        assertThat(payload).contains("\"mailDetails\"").contains("Mã sao kê").contains(transerco.get("statementno").toString()).contains("Phải trả ròng")
                .contains(vnd((Long) transerco.get("netpayablevnd"))).contains("Hạn xác nhận").contains("Tiền mặt đã thu");
        assertThat(payload).doesNotContain(statement(runId, "METRO", 1).get("statementno").toString());
    }

    @Test
    @DisplayName("T23 the notification that asks the step-1 approver carries the run detail lines with the stored totals (UNI-98 Q13)")
    void t23_pendingApprovalPayloadCarriesTheRunLines() throws Exception {
        UUID runId = submittedRun();
        Map<String, Object> run = runRow(runId);

        String payload = payloadOf(STEP_ONE_APPROVER, "SETTLEMENT_PENDING_APPROVAL");

        assertThat(payload).contains("\"mailDetails\"").contains("Mã kỳ").contains(run.get("runno").toString()).contains("Tổng doanh thu")
                .contains(vnd((Long) run.get("totalgrossrevenuevnd"))).contains("Phải trả ròng").contains(vnd((Long) run.get("totalnetpayablevnd")))
                .contains("Cấp duyệt").contains("Người lập kỳ");
    }

    // ----------------------------------------------------------------------------------------------- T30

    @Test
    @DisplayName("T30 each confirmation tells the maker the progress 1/2 then 2/2, and the last one says the run can be submitted (UP-CLR-14)")
    void t30_confirmationsTellTheMakerTheProgress() throws Exception {
        UUID runId = calculatedRun();

        mvc.perform(post(STATEMENTS + "/" + statementId(runId, "TRANSERCO", 1) + "/confirm", Map.of("comment", "Số liệu khớp"), transercoCookie))
                .andExpect(status().isOk());
        List<Map<String, Object>> afterFirst = notices(MAKER, "SETTLEMENT_STATEMENT_CONFIRMED", "IN_APP");
        assertThat(afterFirst).hasSize(1);
        assertThat(afterFirst.get(0).get("title").toString()).endsWith("đã được xác nhận (1/2)");
        assertThat(body(afterFirst.get(0))).contains("đã xác nhận sao kê").contains("Ghi chú: Số liệu khớp.").contains("Tiến độ: 1/2 sao kê đã được xác nhận.")
                .doesNotContain("đủ điều kiện");

        mvc.perform(post(STATEMENTS + "/" + statementId(runId, "METRO", 1) + "/confirm", null, metroCookie)).andExpect(status().isOk());
        List<Map<String, Object>> afterSecond = notices(MAKER, "SETTLEMENT_STATEMENT_CONFIRMED", "IN_APP");
        assertThat(afterSecond).hasSize(2);
        assertThat(body(afterSecond.get(1))).contains("Tiến độ: 2/2 sao kê đã được xác nhận.").contains("Kỳ đã đủ điều kiện để trình duyệt.");
        assertThat(notices(MAKER, "SETTLEMENT_STATEMENT_CONFIRMED", "EMAIL")).isEmpty();
        assertThat(noticeCount(TRANSERCO_ACCOUNTANT, "SETTLEMENT_STATEMENT_CONFIRMED")).isZero();
    }

    @Test
    @DisplayName("T30 a statement the system confirms after the deadline tells the maker 'Hệ thống đã tự xác nhận' with the number of days, and the last one reaches 2/2 (UP-CLR-30)")
    void t30_autoConfirmationTellsTheMaker() throws Exception {
        calculatedRun();
        int days = clearingProperties.autoConfirmDays();
        clock.advance(Duration.ofDays(days + 1L));

        int confirmed = operatorStatementService.autoConfirmOverdueStatements();

        assertThat(confirmed).isEqualTo(2);
        List<Map<String, Object>> told = notices(MAKER, "SETTLEMENT_STATEMENT_CONFIRMED", "IN_APP");
        assertThat(told).hasSize(2);
        assertThat(body(told.get(0))).contains("Hệ thống đã tự xác nhận (quá hạn " + days + " ngày)").doesNotContain("Ghi chú");
        assertThat(body(told.get(1))).contains("Tiến độ: 2/2 sao kê đã được xác nhận.").contains("Kỳ đã đủ điều kiện để trình duyệt.");
    }

    // ----------------------------------------------------------------------------------------------- T27

    @Test
    @DisplayName("T27 a rejected statement tells the maker and the operations center staff, with the reason and the number of files; not the other operator, not the one who rejected it (UP-CLR-13, 14, 33)")
    void t27_disputedStatementTellsTheOperationsCenter() throws Exception {
        UUID runId = calculatedRun();
        Map<String, Object> transerco = statement(runId, "TRANSERCO", 1);
        UUID statementId = statementId(runId, "TRANSERCO", 1);
        mvc.perform(upload(STATEMENTS + "/" + statementId + "/evidence", transercoCookie)).andExpect(status().isCreated());

        mvc.perform(post(STATEMENTS + "/" + statementId + "/dispute", Map.of("comment", "Sản lượng tuyến buýt không khớp"), transercoCookie))
                .andExpect(status().isOk());

        List<Map<String, Object>> forMaker = notices(MAKER, "SETTLEMENT_STATEMENT_DISPUTED", "IN_APP");
        assertThat(forMaker).hasSize(1);
        assertThat(forMaker.get(0).get("title")).isEqualTo("Sao kê " + transerco.get("statementno") + " bị " + transerco.get("organizationname") + " từ chối");
        assertThat(body(forMaker.get(0))).contains("Lý do: Sản lượng tuyến buýt không khớp.").contains("kèm 1 tệp đính kèm")
                .contains("Kỳ chưa thể trình duyệt cho đến khi sao kê được giải quyết.").contains("01/10/2026 – 31/10/2026");
        assertThat(notices(MAKER, "SETTLEMENT_STATEMENT_DISPUTED", "EMAIL")).hasSize(1);
        assertThat(noticeCount(STEP_ONE_APPROVER, "SETTLEMENT_STATEMENT_DISPUTED")).isEqualTo(1);
        assertThat(noticeCount(METRO_ACCOUNTANT, "SETTLEMENT_STATEMENT_DISPUTED")).isZero();
        assertThat(noticeCount(TRANSERCO_ACCOUNTANT, "SETTLEMENT_STATEMENT_DISPUTED")).isZero();
    }

    // ----------------------------------------------------------------------------------------------- T31, T4

    @Test
    @DisplayName("T31 submitting asks the step-1 approver and informs each accountant (with the own statement) and the operations center staff; nobody twice, not the maker (UP-CLR-14, 32)")
    void t31_submissionAsksAndInforms() throws Exception {
        UUID runId = submittedRun();
        Map<String, Object> run = runRow(runId);
        Map<String, Object> transerco = statement(runId, "TRANSERCO", 1);

        List<Map<String, Object>> asked = notices(STEP_ONE_APPROVER, "SETTLEMENT_PENDING_APPROVAL", "IN_APP");
        assertThat(asked).hasSize(1);
        assertThat(asked.get(0).get("title")).isEqualTo("Kỳ " + run.get("runno") + " chờ bạn duyệt cấp 1");
        assertThat(body(asked.get(0))).contains("do " + fullName(MAKER) + " lập").contains("Tổng doanh thu " + vnd((Long) run.get("totalgrossrevenuevnd")))
                .contains("thực chi " + vnd((Long) run.get("totalnetpayablevnd")));
        assertThat(notices(STEP_ONE_APPROVER, "SETTLEMENT_PENDING_APPROVAL", "EMAIL")).hasSize(1);

        List<Map<String, Object>> informed = notices(TRANSERCO_ACCOUNTANT, "SETTLEMENT_SUBMITTED", "IN_APP");
        assertThat(informed).hasSize(1);
        assertThat(informed.get(0).get("title")).isEqualTo("Kỳ " + run.get("runno") + " đã được trình duyệt");
        assertThat(body(informed.get(0))).contains("Sao kê " + transerco.get("statementno") + " của " + transerco.get("organizationname") + " nằm trong kỳ này")
                .contains("doanh thu " + vnd((Long) transerco.get("grossrevenuevnd"))).contains("đang chờ duyệt cấp 1");
        assertThat(noticeCount(METRO_ACCOUNTANT, "SETTLEMENT_SUBMITTED")).isEqualTo(1);
        assertThat(noticeCount(MAKER, "SETTLEMENT_SUBMITTED") + noticeCount(MAKER, "SETTLEMENT_PENDING_APPROVAL")).isZero();
        assertThat(noticeCount(STEP_ONE_APPROVER, "SETTLEMENT_SUBMITTED")).isZero();
        assertThat(admin().queryForList("select n.UserAccountId from tblNotification n join tblNotificationTemplate t on t.NotificationTemplateId = n.NotificationTemplateId "
                + "where t.TemplateCode in ('SETTLEMENT_PENDING_APPROVAL', 'SETTLEMENT_SUBMITTED') and n.Channel = 'IN_APP' "
                + "group by n.UserAccountId having count(*) > 1")).isEmpty();
    }

    @Test
    @DisplayName("T4 only the account with the policy role in an organization of the policy type is asked to approve step 1: not the maker (even with the role), not a holder of the role in an operator, not the regulator (08 §4.12 mục 1, 2)")
    void t4_onlyTheEligibleApproverIsAsked() throws Exception {
        calculatedRunWithRoleGrants();
        UUID runId = admin().queryForObject("select SettlementRunId from tblSettlementRun", UUID.class);
        confirmAll(runId);

        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        assertThat(noticeCount(STEP_ONE_APPROVER, "SETTLEMENT_PENDING_APPROVAL")).isEqualTo(1);
        assertThat(noticeCount(MAKER, "SETTLEMENT_PENDING_APPROVAL")).isZero();
        assertThat(noticeCount(METRO_ACCOUNTANT, "SETTLEMENT_PENDING_APPROVAL")).isZero();
        assertThat(noticeCount(REGULATOR_APPROVER, "SETTLEMENT_PENDING_APPROVAL")).isZero();
        assertThat(noticeCount(TRANSERCO_ACCOUNTANT, "SETTLEMENT_PENDING_APPROVAL")).isZero();
    }

    // The maker and a metro accountant also hold the step-1 role; only the FMC approver may be asked. Source: 08 §4.12 mục 1, 2.
    private void calculatedRunWithRoleGrants() throws Exception {
        calculatedRun();
        grantRole(MAKER, "CLEARING_APPROVER");
        grantRole(METRO_ACCOUNTANT, "CLEARING_APPROVER");
    }

    private void grantRole(String loginLocalPart, String roleCode) {
        admin().update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, Reason, CreatedBy, UpdatedBy) "
                + "select ?, RoleId, timestamptz '2020-01-01', ?, 'UNI-81 T4', ?, ? from tblRole where RoleCode = ?",
                who(loginLocalPart), SYSTEM_ID, SYSTEM_ID, SYSTEM_ID, roleCode);
    }

    // ----------------------------------------------------------------------------------------------- T33, T5

    @Test
    @DisplayName("T33 step 1 approved: the step-2 approver is asked, the others read who approved and 'đang chờ duyệt cấp 2', the approver is told nothing; step 2 approved: all but the last signer read that both steps passed (UP-CLR-27)")
    void t33_stepOneThenFinalApproval() throws Exception {
        UUID runId = submittedRun();
        Map<String, Object> run = runRow(runId);

        approve(runId, stepOneCookie, "FMC duyệt bước 1");

        assertThat(noticeCount(REGULATOR_APPROVER, "SETTLEMENT_PENDING_APPROVAL")).isEqualTo(1);
        assertThat(body(notices(REGULATOR_APPROVER, "SETTLEMENT_PENDING_APPROVAL", "IN_APP").get(0))).contains("chờ bạn duyệt cấp 2");
        assertThat(noticeCount(REGULATOR_APPROVER, "SETTLEMENT_STEP_APPROVED")).isZero();
        List<Map<String, Object>> stepApproved = notices(TRANSERCO_ACCOUNTANT, "SETTLEMENT_STEP_APPROVED", "IN_APP");
        assertThat(stepApproved).hasSize(1);
        assertThat(stepApproved.get(0).get("title")).isEqualTo("Kỳ " + run.get("runno") + ": " + fullName(STEP_ONE_APPROVER) + " đã duyệt cấp 1");
        assertThat(body(stepApproved.get(0))).contains(fullName(STEP_ONE_APPROVER) + " (" + organizationNameOf(STEP_ONE_APPROVER) + ")")
                .contains("Ghi chú: FMC duyệt bước 1.").contains("Kỳ đã qua cấp 1 và đang chờ duyệt cấp 2.");
        assertThat(noticeCount(MAKER, "SETTLEMENT_STEP_APPROVED")).isEqualTo(1);
        assertThat(noticeCount(STEP_ONE_APPROVER, "SETTLEMENT_STEP_APPROVED")).isZero();

        approve(runId, regulatorCookie, "SGTVT duyệt bước 2");

        List<Map<String, Object>> forMaker = notices(MAKER, "SETTLEMENT_APPROVED", "IN_APP");
        assertThat(forMaker).hasSize(1);
        assertThat(forMaker.get(0).get("title")).isEqualTo("Kỳ " + run.get("runno") + " đã được duyệt đủ hai cấp");
        assertThat(body(forMaker.get(0))).contains("bước cuối do " + fullName(REGULATOR_APPROVER) + " (" + organizationNameOf(REGULATOR_APPROVER) + ")")
                .contains("Tổng doanh thu " + vnd((Long) run.get("totalgrossrevenuevnd"))).contains("thực chi " + vnd((Long) run.get("totalnetpayablevnd")))
                .contains("Các sao kê của kỳ chuyển sang trạng thái chốt.");
        assertThat(notices(MAKER, "SETTLEMENT_APPROVED", "EMAIL")).hasSize(1);
        assertThat(noticeCount(STEP_ONE_APPROVER, "SETTLEMENT_APPROVED")).isEqualTo(1);
        assertThat(noticeCount(TRANSERCO_ACCOUNTANT, "SETTLEMENT_APPROVED")).isEqualTo(1);
        assertThat(noticeCount(METRO_ACCOUNTANT, "SETTLEMENT_APPROVED")).isEqualTo(1);
        assertThat(noticeCount(REGULATOR_APPROVER, "SETTLEMENT_APPROVED")).isZero();
    }

    @Test
    @DisplayName("T32 step 2 with two approvers (regulator and finance): the first signature tells the others 'Cấp 2 còn chờ thêm người duyệt' and does not ask the finance approver again; the second finishes the run (UP-CLR-27, 28)")
    void t32_partialSecondStep() throws Exception {
        // the subsidy is part of the run's figures, which a database trigger freezes once the run is submitted, so it is set before
        UUID runId = calculatedRun();
        confirmAll(runId);
        markRunSubsidised(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());
        approve(runId, stepOneCookie, "FMC duyệt bước 1");
        assertThat(noticeCount(REGULATOR_APPROVER, "SETTLEMENT_PENDING_APPROVAL")).isEqualTo(1);
        assertThat(noticeCount(FINANCE_APPROVER, "SETTLEMENT_PENDING_APPROVAL")).isEqualTo(1);

        approve(runId, regulatorCookie, "SGTVT duyệt");

        List<Map<String, Object>> partial = notices(MAKER, "SETTLEMENT_STEP_APPROVED", "IN_APP");
        assertThat(partial).hasSize(2);
        assertThat(body(partial.get(1))).contains(fullName(REGULATOR_APPROVER)).contains("ở cấp 2").contains("Cấp 2 còn chờ thêm người duyệt.");
        assertThat(noticeCount(STEP_ONE_APPROVER, "SETTLEMENT_STEP_APPROVED")).isEqualTo(1);
        assertThat(noticeCount(REGULATOR_APPROVER, "SETTLEMENT_STEP_APPROVED")).isZero();
        assertThat(noticeCount(FINANCE_APPROVER, "SETTLEMENT_PENDING_APPROVAL")).isEqualTo(1);
        assertThat(noticeCount(MAKER, "SETTLEMENT_APPROVED")).isZero();

        approve(runId, financeCookie, "STC duyệt");

        assertThat(noticeCount(MAKER, "SETTLEMENT_APPROVED")).isEqualTo(1);
        assertThat(noticeCount(REGULATOR_APPROVER, "SETTLEMENT_APPROVED")).isEqualTo(1);
        assertThat(noticeCount(STEP_ONE_APPROVER, "SETTLEMENT_APPROVED")).isEqualTo(1);
        assertThat(noticeCount(FINANCE_APPROVER, "SETTLEMENT_APPROVED")).isZero();
    }

    @Test
    @DisplayName("T5 the maker is asked nothing and told at every signature: 'đã duyệt cấp 1' after step 1, 'đã được duyệt đủ hai cấp' after step 2 (Q19, Q28)")
    void t5_theMakerFollowsTheApproval() throws Exception {
        UUID runId = submittedRun();

        approve(runId, stepOneCookie, "FMC duyệt");
        assertThat(noticeCount(MAKER, "SETTLEMENT_PENDING_APPROVAL")).isZero();
        assertThat(body(notices(MAKER, "SETTLEMENT_STEP_APPROVED", "IN_APP").get(0))).contains("ở cấp 1");

        approve(runId, regulatorCookie, "SGTVT duyệt");
        assertThat(noticeCount(MAKER, "SETTLEMENT_APPROVED")).isEqualTo(1);
    }

    // ----------------------------------------------------------------------------------------------- T34, T29

    @Test
    @DisplayName("T34 an approver's rejection tells the maker to recalculate and the others that the maker will; the rejecter is told nothing; the maker also gets an email (UP-CLR-22)")
    void t34_rejectionTellsEveryoneElse() throws Exception {
        UUID runId = submittedRun();
        Map<String, Object> run = runRow(runId);

        rejectAsStepOne(runId, "Cần rà soát số liệu Transerco");

        List<Map<String, Object>> forMaker = notices(MAKER, "SETTLEMENT_REJECTED", "IN_APP");
        assertThat(forMaker).hasSize(1);
        assertThat(forMaker.get(0).get("title")).isEqualTo("Kỳ " + run.get("runno") + " bị từ chối");
        assertThat(body(forMaker.get(0))).contains("bởi " + fullName(STEP_ONE_APPROVER) + " (" + organizationNameOf(STEP_ONE_APPROVER) + ", cấp 1)")
                .contains("Lý do: Cần rà soát số liệu Transerco.").contains("Bạn cần tính lại kỳ rồi trình duyệt lại từ cấp 1.");
        assertThat(notices(MAKER, "SETTLEMENT_REJECTED", "EMAIL")).hasSize(1);
        List<Map<String, Object>> forAccountant = notices(TRANSERCO_ACCOUNTANT, "SETTLEMENT_REJECTED", "IN_APP");
        assertThat(forAccountant).hasSize(1);
        assertThat(body(forAccountant.get(0))).contains("Người lập kỳ sẽ tính lại kỳ và trình duyệt lại từ cấp 1.").doesNotContain("Bạn cần tính lại");
        assertThat(noticeCount(METRO_ACCOUNTANT, "SETTLEMENT_REJECTED")).isEqualTo(1);
        assertThat(noticeCount(STEP_ONE_APPROVER, "SETTLEMENT_REJECTED")).isZero();
    }

    @Test
    @DisplayName("T29 when the input data changed the run is rejected by the system with a 409 and every party is still told, 'tự động bởi hệ thống' with the reason (UP-CLR-26)")
    void t29_automaticRejectionStillTellsEveryone() throws Exception {
        UUID runId = submittedRun();
        admin().update("update tblPassAllocation set Status = 'VOID' where PassAllocationId = ?", ClearingDemoSeeder.allocationId(1));

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Duyệt thử"), stepOneCookie)).andExpect(status().isConflict());

        List<Map<String, Object>> forMaker = notices(MAKER, "SETTLEMENT_REJECTED", "IN_APP");
        assertThat(forMaker).hasSize(1);
        assertThat(body(forMaker.get(0))).contains("tự động bởi hệ thống").contains("Lý do: dữ liệu đầu vào đã đổi.")
                .contains("Bạn cần tính lại kỳ rồi trình duyệt lại từ cấp 1.");
        assertThat(noticeCount(TRANSERCO_ACCOUNTANT, "SETTLEMENT_REJECTED")).isEqualTo(1);
        assertThat(noticeCount(METRO_ACCOUNTANT, "SETTLEMENT_REJECTED")).isEqualTo(1);
        assertThat(noticeCount(STEP_ONE_APPROVER, "SETTLEMENT_REJECTED")).isEqualTo(1);
    }
}
