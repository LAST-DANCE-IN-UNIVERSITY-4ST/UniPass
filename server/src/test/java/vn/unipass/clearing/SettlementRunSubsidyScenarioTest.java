package vn.unipass.clearing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import vn.unipass.auth.AuthScenarioSupport;
import vn.unipass.database.ClearingDemoSeeder;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.SystemLogService;

/**
 * UNI-99 TEST.md T11, T13, T14 (run level), T16: the state-paid lines inside a real MONTHLY run, its statements, and the extra approval
 * step of the Finance department. Expected numbers: 375,000 of the Q15 sample and 5,700 + 3,555 = 9,255 of Q3a, both on one route.
 * Gross is never recomputed here: it is the figure of the same run before the subsidy rides exist (UP-CLR-18).
 */
@Import(SettlementRunSubsidyScenarioTest.Beans.class)
@TestPropertySource(properties = "unipass.seed.wallet-demo.enabled=false")
class SettlementRunSubsidyScenarioTest extends AuthScenarioSupport {

    private static final String RUNS = "/api/v1/settlement-runs";
    private static final String STATEMENTS = "/api/v1/operator-statements";
    private static final Instant OCTOBER_31 = OffsetDateTime.parse("2026-10-31T10:00:00+07:00").toInstant();
    private static final LocalDate DAY = LocalDate.of(2026, 10, 12);

    @TestConfiguration
    static class Beans {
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
    private Cookie transercoCookie;
    private Cookie metroCookie;

    @BeforeEach
    void setUp() throws Exception {
        cleanData();
        rides.clear();
        clock.set(OCTOBER_31);
        admin().update("update tblUserRole set ValidFrom = timestamptz '2020-01-01' where UserAccountId in "
                + "(select UserAccountId from tblUserAccount where UserType = 'STAFF')");
        makerCookie = staffSession(FMC_003);
        fmcApproverCookie = staffSession(FMC_004);
        sgtvtApproverCookie = staffSession("sgtvt.regulator-approver");
        stcApproverCookie = staffSession("stc.finance-approver");
        transercoCookie = staffSession("transerco.operator-accountant");
        metroCookie = staffSession("metro.operator-accountant");
        new ClearingDemoSeeder(appJdbc, systemLogService, clock).run();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        cleanData();
    }

    @Test
    @DisplayName("T16 a month without a free ride keeps subsidy 0 on the run and every statement, and the run needs no Finance step (UP-CLR-18 regression)")
    void t16_noSubsidyChangesNothing() throws Exception {
        UUID runId = calculatedRun();

        assertThat(runTotal(runId, "TotalSubsidyVnd")).isZero();
        assertThat(admin().queryForObject("select coalesce(sum(SubsidyRevenueVnd), 0) from tblOperatorStatement where SettlementRunId = ?",
                Long.class, runId)).isZero();
        assertThat(admin().queryForObject("select count(*) from tblSettlementLine where SettlementRunId = ? and FundingSource = 'STATE_SUBSIDY'",
                Integer.class, runId)).isZero();
    }

    @Test
    @DisplayName("T11, T14 a recalculation after the rides exist adds 375,000 FREE_IMPUTED + 9,255 RING1_SUBSIDY = 384,255 as subsidy, gross unchanged, net = gross + subsidy")
    void t11_t14_subsidyLinesInTheRun() throws Exception {
        UUID runId = calculatedRun();
        long gross = runTotal(runId, "TotalGrossRevenueVnd");
        long net = runTotal(runId, "TotalNetPayableVnd");
        addSubsidyRides();

        mvc.perform(post(RUNS + "/" + runId + "/recalculations", null, makerCookie)).andExpect(status().isOk());

        assertThat(runTotal(runId, "TotalSubsidyVnd")).isEqualTo(384_255L);
        assertThat(runTotal(runId, "TotalGrossRevenueVnd")).isEqualTo(gross);
        assertThat(runTotal(runId, "TotalNetPayableVnd")).isEqualTo(net + 384_255L);
        assertThat(admin().queryForList("select RevenueClass || '|' || FundingSource || '|' || AmountVnd from tblSettlementLine "
                + "where SettlementRunId = ? and RunVersion = 2 and FundingSource = 'STATE_SUBSIDY' order by RevenueClass", String.class, runId))
                .containsExactly("FREE_IMPUTED|STATE_SUBSIDY|375000", "RING1_SUBSIDY|STATE_SUBSIDY|9255");
        assertThat(admin().queryForObject("select SubsidyRevenueVnd from tblOperatorStatement where SettlementRunId = ? and RunVersion = 2 "
                + "and OrganizationId = (select OrganizationId from tblOrganization where OrganizationCode = 'TRANSERCO')", Long.class, runId))
                .isEqualTo(384_255L);
        assertThat(admin().queryForObject("select count(*) from tblFreeTicketMonthlyCalc where Status = 'CALCULATED'", Integer.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("T13 a run with subsidy is not APPROVED after the transport department; the Finance department closes it (UP-CLR-06, 28)")
    void t13_financeStepIsRequired() throws Exception {
        UUID runId = calculatedRun();
        addSubsidyRides();
        mvc.perform(post(RUNS + "/" + runId + "/recalculations", null, makerCookie)).andExpect(status().isOk());
        confirmStatements(runId);
        mvc.perform(post(RUNS + "/" + runId + "/submit", null, makerCookie)).andExpect(status().isOk());

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Cấp 1"), fmcApproverCookie)).andExpect(status().isOk());
        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Sở GTVT"), sgtvtApproverCookie)).andExpect(status().isOk());
        assertThat(runStatus(runId)).isNotEqualTo("APPROVED");

        mvc.perform(post(RUNS + "/" + runId + "/approve", Map.of("comment", "Sở Tài chính"), stcApproverCookie)).andExpect(status().isOk());
        assertThat(runStatus(runId)).isEqualTo("APPROVED");
    }

    // ----- helpers -----

    private UUID calculatedRun() throws Exception {
        String body = mvc.perform(post(RUNS, Map.of("periodMonth", "2026-10"), makerCookie)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode json = objectMapper.readTree(body);
        UUID runId = UUID.fromString(json.at("/data/run/settlementRunId").asText());
        mvc.perform(post(RUNS + "/" + runId + "/calculations", null, makerCookie)).andExpect(status().isOk());
        return runId;
    }

    private void confirmStatements(UUID runId) throws Exception {
        for (Map.Entry<String, Cookie> party : List.of(Map.entry("TRANSERCO", transercoCookie), Map.entry("METRO", metroCookie))) {
            UUID id = admin().queryForObject("select OperatorStatementId from tblOperatorStatement where SettlementRunId = ? "
                    + "and RunVersion = (select max(RunVersion) from tblOperatorStatement where SettlementRunId = ?) "
                    + "and OrganizationId = (select OrganizationId from tblOrganization where OrganizationCode = ?)",
                    UUID.class, runId, runId, party.getKey());
            mvc.perform(post(STATEMENTS + "/" + id + "/confirm", null, party.getValue())).andExpect(status().isOk());
        }
    }

    private long runTotal(UUID runId, String column) {
        return admin().queryForObject("select " + column + " from tblSettlementRun where SettlementRunId = ?", Long.class, runId);
    }

    private String runStatus(UUID runId) {
        return admin().queryForObject("select Status from tblSettlementRun where SettlementRunId = ?", String.class, runId);
    }

    // The sample of Q15 on Transerco route 01 (3 free riders 30,000 m, 2 month-pass riders 40,000 m) and two waived Ring 1 rides.
    private void addSubsidyRides() {
        JdbcTemplate db = admin();
        int organizationId = db.queryForObject("select OrganizationId from tblOrganization where OrganizationCode = 'TRANSERCO'", Integer.class);
        int routeId = db.queryForObject("select RouteId from tblRoute where RouteCode = ?", Integer.class, ClearingDemoSeeder.BUS_ROUTE_CODE);
        UUID system = vn.unipass.entity.UserAccount.SYSTEM_ACCOUNT_ID;
        UUID mediumId = UUID.randomUUID();
        db.update("insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'APP_QR', decode(?, 'hex'), 'ACTIVE', now(), ?, ?)", mediumId, ClearingDemoSeeder.transitAccountId(),
                UUID.randomUUID().toString().replace("-", ""), system, system);
        for (int i = 0; i < 3; i++) {
            ride(newPassenger(), mediumId, null, "FREE_ENTITLEMENT", "COVERED_BY_FREE", routeId, organizationId, 10_000, 100_000L, null, null);
        }
        for (int i = 0; i < 2; i++) {
            UUID passenger = newPassenger();
            UUID ticketId = UUID.randomUUID();
            OffsetDateTime start = OffsetDateTime.of(2026, 10, 1, 0, 0, 0, 0, ZoneOffset.ofHours(7));
            db.update("insert into tblPassengerTicket (PassengerTicketId, TicketNo, TicketProductId, TransitAccountId, PassengerId, "
                    + "RiderClassApplied, PricePaidVnd, Status, PurchasedAt, ActivatedAt, ValidFrom, ValidTo, AllocationStatus, "
                    + "AllocationWindowStart, AllocationWindowEnd, CreatedBy, UpdatedBy) "
                    + "select ?, ?, TicketProductId, ?, ?, 'STANDARD', 500000, 'EXPIRED', ?, ?, ?, ?, 'FINALIZED', ?, ?, ?, ? "
                    + "from tblTicketProduct where ProductCode = 'MULTI_MONTH'",
                    ticketId, "UNI99-" + ticketId.toString().substring(0, 8), ClearingDemoSeeder.transitAccountId(), passenger, start, start,
                    start, start.plusDays(30), LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 30), system, system);
            ride(passenger, mediumId, ticketId, "TIME_PASS", "COVERED_BY_PASS", routeId, organizationId, 20_000, 100_000L, null, null);
        }
        UUID rider = newPassenger();
        ride(rider, mediumId, null, "FREE_ENTITLEMENT", "WAIVED", routeId, organizationId, 6_000, null, 3_000, 450);
        ride(rider, mediumId, null, "FREE_ENTITLEMENT", "WAIVED", routeId, organizationId, 1_234, null, 3_000, 450);
    }

    private UUID newPassenger() {
        UUID id = UUID.randomUUID();
        UUID system = vn.unipass.entity.UserAccount.SYSTEM_ACCOUNT_ID;
        admin().update("insert into tblPassenger (PassengerId, FullName, VerificationLevel, Status, PreferredLanguage, CreatedBy, UpdatedBy) "
                + "values (?, 'UNI-99 rider', 'NONE', 'ACTIVE', 'vi', ?, ?)", id, system, system);
        return id;
    }

    private void ride(UUID passengerId, UUID mediumId, UUID ticketId, String coverage, String fareStatus, int routeId, int organizationId,
            int distanceM, Long weightMilli, Integer baseFareVnd, Integer perKmVnd) {
        admin().update("insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, PassengerId, PassengerTicketId, CoverageType, "
                + "RouteId, OrganizationId, ModeId, BoardedAt, DistanceM, DistanceSource, ExitInferred, FareAmountVnd, FareWeightMilli, "
                + "BaseFareVnd, PerKmVnd, Status, FareStatus, MatchingVersion) "
                + "values (?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, 'TAP_PAIR', false, 0, ?, ?, ?, 'COMPLETED', ?, 1)",
                DAY, mediumId, ClearingDemoSeeder.transitAccountId(), passengerId, ticketId, coverage, routeId, organizationId,
                DAY.atTime(8, 0).atOffset(ZoneOffset.ofHours(7)), distanceM, weightMilli, baseFareVnd, perKmVnd, fareStatus);
    }

    private static void cleanData() {
        JdbcTemplate db = admin();
        db.execute("drop trigger if exists uni66_t33 on tblPassAllocation");
        db.execute("drop function if exists uni66_t33_skip()");
        db.update("truncate tblSettlementRun, tblPassAllocation cascade");
        db.update("delete from tblRide where BusinessDate = ?", DAY);
        db.update("delete from tblPassengerTicket where TicketNo like 'UNI99-%'");
        db.update("delete from tblUserRole where Reason like 'T%' or Reason like 'UNI%'");
        db.update("delete from tblPassengerTicket where TicketNo like 'DEMO-CLR-%'");
        db.update("delete from tblFareMedium where TransitAccountId = ?", ClearingDemoSeeder.transitAccountId());
        db.update("delete from tblTransitAccount where TransitAccountId = ?", ClearingDemoSeeder.transitAccountId());
        db.update("delete from tblPassenger where PassengerId = ?", ClearingDemoSeeder.passengerId());
        db.update("delete from tblPassenger where FullName = 'UNI-99 rider'");
        db.update("delete from tblRoute where RouteCode like 'DEMO-%'");
    }
}
