package vn.unipass.clearing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import vn.unipass.auth.AuthScenarioSupport;
import vn.unipass.database.ClearingDemoSeeder;
import vn.unipass.domain.clearing.PassAllocationWindow;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.enums.UserType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.impl.TemporaryPassAllocation;

/**
 * UNI-66 TEST.md T1–T32: open and calculate a monthly settlement run over HTTP on a real PostgreSQL, with the real demo seeder
 * and the real temporary PassAllocation, and FakeRideQuery in place of module Đo. The maker is FMC-003 (Q14 B). Every amount
 * is a locked figure; totals are only compared with their source (Q13).
 */
@Import(SettlementRunScenarioTest.ClearingTestBeans.class)
// The wallet demo passengers own wallets, which would stop AuthScenarioSupport from deleting passengers; keep them out whatever .env says.
@TestPropertySource(properties = "unipass.seed.wallet-demo.enabled=false")
class SettlementRunScenarioTest extends AuthScenarioSupport {

    private static final String RUNS = "/api/v1/settlement-runs";
    // TEST.md: the fixed test time 31/10/2026 10:00 (+07:00).
    private static final Instant OCTOBER_31 = OffsetDateTime.parse("2026-10-31T10:00:00+07:00").toInstant();
    private static final String TRANSERCO_ACCOUNTANT = "transerco.operator-accountant";
    private static final String T18_REASON = "UNI-66 T18";
    // SHA-256 of the empty string (FIPS 180-4), the hash of a run with no input (Q4).
    private static final String EMPTY_INPUT_HASH = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    // Locked amounts (08 §7; 00-danh-gia-va-pham-vi.md §5; srs-08 Q17; CLAUDE.md).
    private static final long METRO_300K = 216_585L;
    private static final long BUS_300K = 83_415L;
    private static final long BUS_500K = 209_924L;
    private static final long METRO_500K = 290_076L;

    @TestConfiguration
    static class ClearingTestBeans {

        @Bean
        @Primary
        FakeRideQuery fakeRideQuery() {
            return new FakeRideQuery();
        }
    }

    @Autowired
    FakeRideQuery rides;

    @Autowired
    TemporaryPassAllocation temporaryPassAllocation;

    @Autowired
    SystemLogService systemLogService;

    @Autowired
    JdbcTemplate appJdbc;

    @Autowired
    ApplicationContext context;

    int transerco;
    int metro;
    int fmc;

    @BeforeEach
    void cleanAndFixTime() {
        cleanClearingData();
        rides.clear();
        clock.set(OCTOBER_31);
        JdbcTemplate db = admin();
        // Staff roles are granted when StaffSeeder runs; move the grants far back so the fixed clock does not lose them
        // (as WalletScenarioSupport does for its riders).
        db.update("update tblUserRole set ValidFrom = timestamptz '2020-01-01' where UserAccountId in "
                + "(select UserAccountId from tblUserAccount where UserType = 'STAFF')");
        transerco = db.queryForObject("select OrganizationId from tblOrganization where OrganizationCode = 'TRANSERCO'", Integer.class);
        metro = db.queryForObject("select OrganizationId from tblOrganization where OrganizationCode = 'METRO'", Integer.class);
        fmc = db.queryForObject("select OrganizationId from tblOrganization where OrganizationCode = 'FMC'", Integer.class);
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        cleanClearingData();
    }

    // ----- seeder -----

    @Test
    @DisplayName("T1 without SEED_CLEARING_DEMO the seeder is not a bean and no allocation exists (B8, Q12 (a))")
    void t1_seederIsOffByDefault() {
        assertThat(context.getBeansOfType(ClearingDemoSeeder.class)).isEmpty();
        assertThat(count("select count(*) from tblPassAllocation")).isZero();
    }

    @Test
    @DisplayName("T2 the seeder writes 2 routes, a passenger and wallet, 2 passes and the allocations of 08 §7 as SYSTEM (B9–B11, Q12, Q15)")
    void t2_seederWritesTheLockedCases() {
        seed();
        JdbcTemplate db = admin();
        String system = SYSTEM_ID.toString();

        // The two lines are real routes of the seeded network (Transerco 01, Metro 2A), not routes the seeder makes up (UNI-90 S2).
        assertThat(db.queryForObject("select count(*) from tblRoute where RouteCode like 'DEMO-%'", Integer.class)).isZero();
        assertThat(db.queryForList("select RouteCode || '|' || ModeId || '|' || Status from tblRoute "
                + "where RouteCode in (?, ?) order by RouteCode", String.class, ClearingDemoSeeder.BUS_ROUTE_CODE, ClearingDemoSeeder.METRO_ROUTE_CODE))
                .containsExactly("01|1|ACTIVE", "METRO_2A|2|ACTIVE");
        assertThat(db.queryForObject("select coalesce(UserAccountId::text, '-') || '|' || VerificationLevel || '|' || Status || '|' "
                + "|| CreatedBy from tblPassenger where PassengerId = ?", String.class, ClearingDemoSeeder.passengerId()))
                .isEqualTo("-|NONE|ACTIVE|" + system);
        assertThat(db.queryForObject("select PassengerId || '|' || AccountType || '|' || Status || '|' || CreatedBy "
                + "from tblTransitAccount where TransitAccountId = ?", String.class, ClearingDemoSeeder.transitAccountId()))
                .isEqualTo(ClearingDemoSeeder.passengerId() + "|STORED_VALUE|ACTIVE|" + system);
        assertThat(db.queryForList("select t.TicketNo || '|' || t.PricePaidVnd || '|' || p.ProductCode || '|' || t.RiderClassApplied "
                + "|| '|' || t.Status || '|' || t.AllocationStatus || '|' || t.TransitAccountId || '|' || t.PassengerId || '|' || t.CreatedBy "
                + "from tblPassengerTicket t join tblTicketProduct p on p.TicketProductId = t.TicketProductId "
                + "where t.TicketNo like 'DEMO-CLR-%' order by t.TicketNo", String.class))
                .containsExactly(
                        "DEMO-CLR-300K|300000|MULTI_MONTH|STANDARD|EXPIRED|FINALIZED|" + ClearingDemoSeeder.transitAccountId() + "|"
                                + ClearingDemoSeeder.passengerId() + "|" + system,
                        "DEMO-CLR-500K|500000|MULTI_MONTH|STANDARD|EXPIRED|FINALIZED|" + ClearingDemoSeeder.transitAccountId() + "|"
                                + ClearingDemoSeeder.passengerId() + "|" + system);
        assertThat(db.queryForList("select t.TicketNo || '|' || a.WindowStart || '|' || a.WindowEnd || '|' || a.IsProvisional || '|' "
                + "|| a.PricePaidVnd || '|' || a.TotalWeightMilli || '|' || a.FormulaVersion || '|' || a.AllocationBucket || '|' "
                + "|| a.Status || '|' || coalesce(a.SettlementRunId::text, '-') || '|' || a.CreatedBy "
                + "from tblPassAllocation a join tblPassengerTicket t on t.PassengerTicketId = a.PassengerTicketId order by t.TicketNo", String.class))
                .containsExactly(
                        "DEMO-CLR-300K|2026-10-01|2026-10-30|false|300000|902000000|DTI_QD3316_2025_v1|ROUTE_PRORATA|CALCULATED|-|" + system,
                        "DEMO-CLR-500K|2026-10-01|2026-10-30|false|500000|196500000|DTI_QD3316_2025_v1|ROUTE_PRORATA|CALCULATED|-|" + system);
        assertThat(db.queryForList("select t.TicketNo || '|' || r.RouteCode || '|' || o.OrganizationCode || '|' || l.ModeId || '|' "
                + "|| l.BoardingsCount || '|' || l.TotalDistanceM || '|' || l.BaseFareVndUsed || '|' || l.PerKmVndUsed || '|' "
                + "|| l.WeightMilli || '|' || l.AllocatedAmountVnd || '|' || coalesce(l.RemainderRank::text, '-') "
                + "from tblPassAllocationLine l join tblPassAllocation a on a.PassAllocationId = l.PassAllocationId "
                + "join tblPassengerTicket t on t.PassengerTicketId = a.PassengerTicketId join tblRoute r on r.RouteId = l.RouteId "
                + "join tblOrganization o on o.OrganizationId = l.OrganizationId", String.class))
                .containsExactlyInAnyOrder(
                        "DEMO-CLR-300K|METRO_2A|METRO|2|44|352000|8000|850|651200000|" + METRO_300K + "|-",
                        "DEMO-CLR-300K|01|TRANSERCO|1|44|264000|3000|450|250800000|" + BUS_300K + "|1",
                        "DEMO-CLR-500K|01|TRANSERCO|1|20|50000|3000|450|82500000|" + BUS_500K + "|1",
                        "DEMO-CLR-500K|METRO_2A|METRO|2|10|40000|8000|850|114000000|" + METRO_500K + "|-");
    }

    @Test
    @DisplayName("T3 a second seeder run adds nothing (B8)")
    void t3_seederIsRepeatable() {
        seed();
        seed();
        // No made-up DEMO route is written any more (the lines use the real routes, UNI-90 S2): 0, then 2 tickets, 2 allocations, 4 lines.

        assertThat(List.of(count("select count(*) from tblRoute where RouteCode like 'DEMO-%'"),
                count("select count(*) from tblPassengerTicket where TicketNo like 'DEMO-CLR-%'"),
                count("select count(*) from tblPassAllocation"), count("select count(*) from tblPassAllocationLine")))
                .containsExactly(0, 2, 2, 4);
    }

    @Test
    @DisplayName("T4 the seeder writes no ride and opens no run (B13, Q14 B)")
    void t4_seederWritesNoRideAndNoRun() {
        seed();

        assertThat(count("select count(*) from tblRide")).isZero();
        assertThat(count("select count(*) from tblSettlementRun")).isZero();
    }

    // ----- create a run -----

    @Test
    @DisplayName("T5 FMC-003 opens October 2026: 201, CLR-20261001-001, REGULAR MONTHLY DRAFT v1, hash of zeros, totals 0 (B15–B19, Q5, Q7)")
    void t5_openOctober() throws Exception {
        Cookie maker = staffSession(FMC_003);
        UUID makerId = accountId(seedEmail(FMC_003));

        createRun(maker, "2026-10").andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.run.runNo").value("CLR-20261001-001"))
                .andExpect(jsonPath("$.data.statements.length()").value(0));

        Map<String, Object> run = runRow("CLR-20261001-001");
        assertThat(run).containsEntry("runtype", "REGULAR").containsEntry("periodtype", "MONTHLY")
                .containsEntry("periodstart", java.sql.Date.valueOf("2026-10-01")).containsEntry("periodend", java.sql.Date.valueOf("2026-10-31"))
                .containsEntry("runversion", 1).containsEntry("status", "DRAFT").containsEntry("inputdatahash", "0".repeat(64))
                .containsEntry("formulaversion", "DTI_QD3316_2025_v1")
                .containsEntry("totalgrossrevenuevnd", 0L).containsEntry("totalcashcollectedvnd", 0L).containsEntry("totaldeductionvnd", 0L)
                .containsEntry("totalnetpayablevnd", 0L).containsEntry("totalsubsidyvnd", 0L)
                .containsEntry("calculatedby", makerId).containsEntry("createdby", makerId)
                .containsEntry("calculatedat", null).containsEntry("adjustsrunid", null);
    }

    @Test
    @DisplayName("T6 a second run for October is refused with 409 and only one run exists (B17, UP-CLR-17)")
    void t6_secondRunOfTheMonthIsRefused() throws Exception {
        Cookie maker = staffSession(FMC_003);
        createRun(maker, "2026-10").andExpect(status().isCreated());

        createRun(maker, "2026-10").andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_ALREADY_EXISTS.getMessage()));

        assertThat(count("select count(*) from tblSettlementRun")).isEqualTo(1);
    }

    @Test
    @DisplayName("T7 November 2026 on 31/10/2026 10:00 Vietnam time is refused with 422 (Q7 (c))")
    void t7_futureMonthIsRefused() throws Exception {
        createRun(staffSession(FMC_003), "2026-11").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_PERIOD_IN_FUTURE.getMessage()));

        assertThat(count("select count(*) from tblSettlementRun")).isZero();
    }

    @Test
    @DisplayName("T8 September 2026 is allowed: CLR-20260901-001, 01/09 to 30/09 (Q7 (c)(d))")
    void t8_pastMonthIsAllowed() throws Exception {
        createRun(staffSession(FMC_003), "2026-09").andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.run.runNo").value("CLR-20260901-001"))
                .andExpect(jsonPath("$.data.run.periodStart").value("2026-09-01"))
                .andExpect(jsonPath("$.data.run.periodEnd").value("2026-09-30"));
    }

    @Test
    @DisplayName("T9 at 31/10/2026 17:30 UTC it is already November in Vietnam, so November is allowed (Q7 (b))")
    void t9_currentMonthIsVietnamTime() throws Exception {
        clock.set(Instant.parse("2026-10-31T17:30:00Z"));

        createRun(staffSession(FMC_003), "2026-11").andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.run.runNo").value("CLR-20261101-001"));
    }

    @ParameterizedTest(name = "T10 periodMonth \"{0}\" is refused with 400")
    @ValueSource(strings = {"2026-13", "202610", ""})
    @DisplayName("T10 a month that is not yyyy-MM is refused with 400 SETTLEMENT_PERIOD_INVALID (Q7 (a))")
    void t10_malformedMonthIsRefused(String periodMonth) throws Exception {
        createRun(staffSession(FMC_003), periodMonth).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_PERIOD_INVALID.getMessage()));
    }

    @Test
    @DisplayName("T11 without SETTLEMENT:RUN the create and calculate calls are refused with 403, for the approver and the Transerco accountant (B20, B27)")
    void t11_onlyTheMakerRoleMayCall() throws Exception {
        UUID runId = openRun(staffSession(FMC_003), "2026-10");
        Cookie approver = staffSession(FMC_004);
        Cookie accountant = staffSession(TRANSERCO_ACCOUNTANT);

        createRun(approver, "2026-09").andExpect(status().isForbidden());
        calculate(approver, runId).andExpect(status().isForbidden());
        createRun(accountant, "2026-09").andExpect(status().isForbidden());
        calculate(accountant, runId).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("T35 the approver, the auditor and the finance viewer read a run in full, with totals (B23, B24, UNI-66 Q11 (c) replaced)")
    void t35_readersWithTheWholeScopeSeeTheFullRun() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");
        calculate(maker, runId).andExpect(status().isOk());

        for (String user : new String[] {FMC_004, FMC_006, "stc.finance-viewer"}) {
            Cookie reader = staffSession(user);
            mvc.perform(get(RUNS + "/" + runId, reader)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.run.totalNetPayableVnd").isNumber())
                    .andExpect(jsonPath("$.data.run.inputDataHash").isNotEmpty())
                    .andExpect(jsonPath("$.data.statements.length()").value(2))
                    .andExpect(jsonPath("$.data.lines.length()").value(4));
            mvc.perform(get(RUNS + "?page=0&size=10", reader)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalElements").value(1))
                    .andExpect(jsonPath("$.data.items[0].totalNetPayableVnd").isNumber());
        }
    }

    @Test
    @DisplayName("T36 the Transerco accountant reads the run header, the own statement and the own lines only, with no totals, hash, maker or notes (B25, Q18 A)")
    void t36_operatorAccountantSeesOwnOrganizationOnly() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");
        calculate(maker, runId).andExpect(status().isOk());

        mvc.perform(get(RUNS + "/" + runId, staffSession(TRANSERCO_ACCOUNTANT))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.runNo").value("CLR-20261001-001"))
                .andExpect(jsonPath("$.data.run.status").value("CALCULATED"))
                .andExpect(jsonPath("$.data.run.runVersion").value(1))
                .andExpect(jsonPath("$.data.run.totalGrossRevenueVnd").doesNotExist())
                .andExpect(jsonPath("$.data.run.totalNetPayableVnd").doesNotExist())
                .andExpect(jsonPath("$.data.run.inputDataHash").doesNotExist())
                .andExpect(jsonPath("$.data.run.calculatedBy").doesNotExist())
                .andExpect(jsonPath("$.data.run.notes").doesNotExist())
                .andExpect(jsonPath("$.data.statements.length()").value(1))
                .andExpect(jsonPath("$.data.statements[0].organizationCode").value("TRANSERCO"))
                .andExpect(jsonPath("$.data.lines.length()").value(2));
    }

    @Test
    @DisplayName("T37 the accountant list holds only runs that have a statement of the own organization, header only; a DRAFT run is 404 and absent (B25, Q19 B)")
    void t37_operatorAccountantListAndDraft() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID calculated = openRun(maker, "2026-10");
        calculate(maker, calculated).andExpect(status().isOk());
        UUID draft = openRun(maker, "2026-09");
        Cookie accountant = staffSession(TRANSERCO_ACCOUNTANT);

        mvc.perform(get(RUNS + "?page=0&size=10", accountant)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.items[0].runNo").value("CLR-20261001-001"))
                .andExpect(jsonPath("$.data.items[0].totalNetPayableVnd").doesNotExist());
        mvc.perform(get(RUNS + "/" + draft, accountant)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_FOUND.getMessage()));
    }

    // ----- calculate a run -----

    @Test
    @DisplayName("T12 calculating October writes the four locked PASS_PRORATA lines, and each organization's total equals its AllocatedAmountVnd (B22, B26, Q8 (a), Q13)")
    void t12_passLinesCarryTheLockedShares() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk()).andExpect(jsonPath("$.data.run.status").value("CALCULATED"));

        UUID case300 = ClearingDemoSeeder.allocationId(1);
        UUID case500 = ClearingDemoSeeder.allocationId(2);
        assertThat(lineRows(runId)).containsExactlyInAnyOrder(
                "PASS_PRORATA|PASSENGER_FARE|CR|1|" + METRO_300K + "|METRO|METRO_2A|" + case300 + "|-",
                "PASS_PRORATA|PASSENGER_FARE|CR|1|" + BUS_300K + "|TRANSERCO|01|" + case300 + "|-",
                "PASS_PRORATA|PASSENGER_FARE|CR|1|" + BUS_500K + "|TRANSERCO|01|" + case500 + "|-",
                "PASS_PRORATA|PASSENGER_FARE|CR|1|" + METRO_500K + "|METRO|METRO_2A|" + case500 + "|-");
        assertThat(sumsByOrganization("select o.OrganizationCode, sum(l.AmountVnd) from tblSettlementLine l "
                + "join tblOrganization o on o.OrganizationId = l.OrganizationId where l.SettlementRunId = '" + runId + "' "
                + "and l.RevenueClass = 'PASS_PRORATA' group by o.OrganizationCode"))
                .isEqualTo(sumsByOrganization("select o.OrganizationCode, sum(l.AllocatedAmountVnd) from tblPassAllocationLine l "
                        + "join tblOrganization o on o.OrganizationId = l.OrganizationId group by o.OrganizationCode"));
        assertThat(count("select sum(AmountVnd) from tblSettlementLine where RevenueClass = 'PASS_PRORATA'"))
                .isEqualTo(count("select sum(AllocatedAmountVnd) from tblPassAllocationLine"));
    }

    @Test
    @DisplayName("T13 two DRAFT statements v1, numbered <RunNo>-<code>-V1; gross = its CR lines, net = gross, others 0; every line sits on its organization's statement (B27–B30, B33, Q8 (c))")
    void t13_oneStatementPerParty() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk());

        assertThat(admin().queryForList("select StatementNo || '|' || Status || '|' || RunVersion || '|' || SubsidyRevenueVnd || '|' "
                + "|| CashCollectedVnd || '|' || DeductionVnd || '|' || (NetPayableVnd = GrossRevenueVnd) from tblOperatorStatement "
                + "where SettlementRunId = ? order by StatementNo", String.class, runId))
                .containsExactly("CLR-20261001-001-METRO-V1|DRAFT|1|0|0|0|true", "CLR-20261001-001-TRANSERCO-V1|DRAFT|1|0|0|0|true");
        assertThat(sumsByOrganization("select o.OrganizationCode, s.GrossRevenueVnd from tblOperatorStatement s "
                + "join tblOrganization o on o.OrganizationId = s.OrganizationId where s.SettlementRunId = '" + runId + "'"))
                .isEqualTo(sumsByOrganization("select o.OrganizationCode, sum(l.AmountVnd) from tblSettlementLine l "
                        + "join tblOrganization o on o.OrganizationId = l.OrganizationId where l.SettlementRunId = '" + runId + "' "
                        + "and l.Direction = 'CR' group by o.OrganizationCode"));
        assertThat(count("select count(*) from tblSettlementLine l join tblOperatorStatement s on s.OperatorStatementId = l.OperatorStatementId "
                + "where l.SettlementRunId = '" + runId + "' and s.OrganizationId = l.OrganizationId and s.RunVersion = l.RunVersion"))
                .isEqualTo(count("select count(*) from tblSettlementLine where SettlementRunId = '" + runId + "'"));
    }

    @Test
    @DisplayName("T14 run totals: gross and net are the sums over the statements, subsidy, cash and deductions 0; CalculatedAt is the clock, CalculatedBy FMC-003 (B21, Q5, Q8 (d))")
    void t14_runTotals() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");
        Instant calculatedAt = clock.instant();

        calculate(maker, runId).andExpect(status().isOk());

        Map<String, Object> run = runRow("CLR-20261001-001");
        Map<String, Object> sums = admin().queryForMap("select sum(GrossRevenueVnd) as gross, sum(NetPayableVnd) as net "
                + "from tblOperatorStatement where SettlementRunId = ?", runId);
        assertThat(((Number) run.get("totalgrossrevenuevnd")).longValue()).isEqualTo(((Number) sums.get("gross")).longValue());
        assertThat(((Number) run.get("totalnetpayablevnd")).longValue()).isEqualTo(((Number) sums.get("net")).longValue());
        assertThat(run).containsEntry("totalsubsidyvnd", 0L).containsEntry("totalcashcollectedvnd", 0L).containsEntry("totaldeductionvnd", 0L)
                .containsEntry("calculatedby", accountId(seedEmail(FMC_003)));
        assertThat(((java.sql.Timestamp) run.get("calculatedat")).toInstant()).isEqualTo(calculatedAt);
    }

    @Test
    @DisplayName("T15 InputDataHash is SHA-256 of 'A:<smaller id>\\nA:<larger id>' (B31, Q4)")
    void t15_inputHashOfTheTwoWindows() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk());

        assertThat(runRow("CLR-20261001-001").get("inputdatahash")).isEqualTo(sha256(
                "A:" + ClearingDemoSeeder.allocationId(1) + "\nA:" + ClearingDemoSeeder.allocationId(2)));
    }

    @Test
    @DisplayName("T16 both windows become INCLUDED_IN_SETTLEMENT of the run (B32, Q1 (d))")
    void t16_windowsAreMarked() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk());

        assertThat(admin().queryForList("select Status || '|' || SettlementRunId from tblPassAllocation", String.class))
                .containsExactly("INCLUDED_IN_SETTLEMENT|" + runId, "INCLUDED_IN_SETTLEMENT|" + runId);
    }

    @Test
    @DisplayName("T17 calculating a CALCULATED run again is refused with 409 and writes nothing (Q10)")
    void t17_secondCalculationIsRefused() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");
        calculate(maker, runId).andExpect(status().isOk());

        calculate(maker, runId).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_DRAFT.getMessage()));

        assertThat(count("select count(*) from tblSettlementLine")).isEqualTo(4);
        assertThat(count("select count(*) from tblOperatorStatement")).isEqualTo(2);
    }

    @Test
    @DisplayName("T18 another clearing operator cannot calculate FMC-003's run: 403, the run stays DRAFT (Q6 (A))")
    void t18_onlyTheMakerCalculates() throws Exception {
        seed();
        UUID runId = openRun(staffSession(FMC_003), "2026-10");
        admin().update("insert into tblUserRole (UserAccountId, RoleId, ValidFrom, GrantedBy, Reason, CreatedBy, UpdatedBy) "
                + "select ?, RoleId, timestamptz '2020-01-01', ?, ?, ?, ? from tblRole where RoleCode = 'CLEARING_OPERATOR'",
                accountId(seedEmail(FMC_004)), SYSTEM_ID, T18_REASON, SYSTEM_ID, SYSTEM_ID);

        calculate(staffSession(FMC_004), runId).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_MAKER.getMessage()));

        assertThat(runRow("CLR-20261001-001")).containsEntry("status", "DRAFT");
    }

    @Test
    @DisplayName("T19 calculating an unknown run is 404 (§2.1)")
    void t19_unknownRun() throws Exception {
        calculate(staffSession(FMC_003), UUID.randomUUID()).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_FOUND.getMessage()));
    }

    @Test
    @DisplayName("T20 two metro single-ride rows become two SINGLE_RIDE lines, 8,595 on 05/10 and 18,625 on 06/10; METRO gross = its CR lines (B23, Q8 (b), Q13)")
    void t20_singleRideLines() throws Exception {
        seed();
        int metroRoute = routeId(ClearingDemoSeeder.METRO_ROUTE_CODE);
        rides.returning(
                new SingleRideFare(metro, metroRoute, LocalDate.parse("2026-10-05"), FakeRideQuery.METRO_1_TO_2, List.of(101L)),
                new SingleRideFare(metro, metroRoute, LocalDate.parse("2026-10-06"), FakeRideQuery.METRO_1_TO_12, List.of(102L)));
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk());

        assertThat(lineRows(runId)).contains(
                "SINGLE_RIDE|PASSENGER_FARE|CR|1|" + FakeRideQuery.METRO_1_TO_2 + "|METRO|METRO_2A|-|2026-10-05",
                "SINGLE_RIDE|PASSENGER_FARE|CR|1|" + FakeRideQuery.METRO_1_TO_12 + "|METRO|METRO_2A|-|2026-10-06");
        assertThat(count("select GrossRevenueVnd from tblOperatorStatement where SettlementRunId = '" + runId + "' and OrganizationId = " + metro))
                .isEqualTo(count("select sum(AmountVnd) from tblSettlementLine where SettlementRunId = '" + runId + "' and OrganizationId = "
                        + metro + " and Direction = 'CR'"));
    }

    @Test
    @DisplayName("T21 with rides the hash is SHA-256 of 'A:..\\nA:..\\nR:101\\nR:102' (B31, Q4)")
    void t21_inputHashWithRides() throws Exception {
        seed();
        int metroRoute = routeId(ClearingDemoSeeder.METRO_ROUTE_CODE);
        rides.returning(
                new SingleRideFare(metro, metroRoute, LocalDate.parse("2026-10-05"), FakeRideQuery.METRO_1_TO_2, List.of(101L)),
                new SingleRideFare(metro, metroRoute, LocalDate.parse("2026-10-06"), FakeRideQuery.METRO_1_TO_12, List.of(102L)));
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk());

        assertThat(runRow("CLR-20261001-001").get("inputdatahash")).isEqualTo(sha256("A:" + ClearingDemoSeeder.allocationId(1)
                + "\nA:" + ClearingDemoSeeder.allocationId(2) + "\nR:101\nR:102"));
    }

    @Test
    @DisplayName("T22 rides only: Transerco still gets a statement of zeros, METRO gross is 8,595, no PASS_PRORATA (B27, UP-CLR-25, Q13)")
    void t22_zeroStatementForAnOperatorWithoutLines() throws Exception {
        int metroRoute = insertRoute(ClearingDemoSeeder.METRO_ROUTE_CODE, 2, "METRO_LINE");
        rides.returning(new SingleRideFare(metro, metroRoute, LocalDate.parse("2026-10-05"), FakeRideQuery.METRO_1_TO_2, List.of(101L)));
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk());

        assertThat(admin().queryForList("select StatementNo || '|' || GrossRevenueVnd || '|' || SubsidyRevenueVnd || '|' || CashCollectedVnd "
                + "|| '|' || DeductionVnd || '|' || NetPayableVnd from tblOperatorStatement where SettlementRunId = ? order by StatementNo",
                String.class, runId))
                .containsExactly("CLR-20261001-001-METRO-V1|" + FakeRideQuery.METRO_1_TO_2 + "|0|0|0|" + FakeRideQuery.METRO_1_TO_2,
                        "CLR-20261001-001-TRANSERCO-V1|0|0|0|0|0");
        assertThat(count("select count(*) from tblSettlementLine where RevenueClass = 'PASS_PRORATA'")).isZero();
    }

    @Test
    @DisplayName("T23 an empty month: two statements of zeros, totals 0, no line, hash of the empty string (B27, Q4)")
    void t23_emptyMonth() throws Exception {
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk()).andExpect(jsonPath("$.data.statements.length()").value(2));

        Map<String, Object> run = runRow("CLR-20261001-001");
        assertThat(run).containsEntry("inputdatahash", EMPTY_INPUT_HASH).containsEntry("totalgrossrevenuevnd", 0L)
                .containsEntry("totalnetpayablevnd", 0L).containsEntry("status", "CALCULATED");
        assertThat(count("select count(*) from tblOperatorStatement where GrossRevenueVnd = 0 and NetPayableVnd = 0")).isEqualTo(2);
        assertThat(count("select count(*) from tblSettlementLine")).isZero();
    }

    @Test
    @DisplayName("T24 an UNALLOCATED_POOL window is taken without a line: marked INCLUDED and hashed (B22, Q1 (b))")
    void t24_unallocatedPoolWindow() throws Exception {
        seed();
        UUID pool = insertAllocation(LocalDate.parse("2026-10-02"), LocalDate.parse("2026-10-30"), "UNALLOCATED_POOL", "CALCULATED", null);
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk());

        assertThat(count("select count(*) from tblSettlementLine where SourcePassAllocationId = '" + pool + "'")).isZero();
        assertThat(admin().queryForObject("select Status || '|' || SettlementRunId from tblPassAllocation where PassAllocationId = ?",
                String.class, pool)).isEqualTo("INCLUDED_IN_SETTLEMENT|" + runId);
        assertThat(runRow("CLR-20261001-001").get("inputdatahash")).isEqualTo(sha256(sortedAllocationText(
                ClearingDemoSeeder.allocationId(1), ClearingDemoSeeder.allocationId(2), pool)));
    }

    @Test
    @DisplayName("T25 a DIRECT_SCOPE_ROUTE window stops the calculation with 422; nothing is written or marked (Q1 (c))")
    void t25_directScopeWindowIsRefused() throws Exception {
        seed();
        insertAllocation(LocalDate.parse("2026-10-02"), LocalDate.parse("2026-10-30"), "DIRECT_SCOPE_ROUTE", "CALCULATED", null);
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED.getMessage()));

        assertNothingWritten(runId);
    }

    @Test
    @DisplayName("T26 a single-ride row of FMC (not a settlement party) stops the calculation with 422; nothing is written (Q9 (A))")
    void t26_revenueOutsideTheSettlementPartiesIsRefused() throws Exception {
        seed();
        rides.returning(new SingleRideFare(fmc, routeId(ClearingDemoSeeder.METRO_ROUTE_CODE), LocalDate.parse("2026-10-05"),
                FakeRideQuery.METRO_1_TO_2, List.of(101L)));
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_PARTY_MISSING.getMessage()));

        assertNothingWritten(runId);
    }

    @Test
    @DisplayName("T27 only free CALCULATED windows ending in October are taken: November, VOID, CALCULATING and September's stay as they were (Q1 (a))")
    void t27_onlyTakeableWindowsAreTaken() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID september = openRun(maker, "2026-09");
        UUID november = insertAllocation(LocalDate.parse("2026-10-03"), LocalDate.parse("2026-11-02"), "ROUTE_PRORATA", "CALCULATED", null);
        UUID voided = insertAllocation(LocalDate.parse("2026-10-04"), LocalDate.parse("2026-10-30"), "ROUTE_PRORATA", "VOID", null);
        UUID calculating = insertAllocation(LocalDate.parse("2026-10-05"), LocalDate.parse("2026-10-30"), "ROUTE_PRORATA", "CALCULATING", null);
        UUID taken = insertAllocation(LocalDate.parse("2026-10-06"), LocalDate.parse("2026-10-30"), "ROUTE_PRORATA", "INCLUDED_IN_SETTLEMENT", september);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isOk());

        assertThat(count("select count(*) from tblSettlementLine where SettlementRunId = '" + runId + "'")).isEqualTo(4);
        assertThat(admin().queryForList("select PassAllocationId || '|' || Status || '|' || coalesce(SettlementRunId::text, '-') "
                + "from tblPassAllocation where PassAllocationId in (?, ?, ?, ?)", String.class, november, voided, calculating, taken))
                .containsExactlyInAnyOrder(november + "|CALCULATED|-", voided + "|VOID|-", calculating + "|CALCULATING|-",
                        taken + "|INCLUDED_IN_SETTLEMENT|" + september);
    }

    @Test
    @DisplayName("T28 marking a window that is no longer CALCULATED throws SETTLEMENT_ALLOCATION_CHANGED (409) (Q1 (d))")
    void t28_markingAChangedWindowFails() throws Exception {
        seed();
        UUID runId = openRun(staffSession(FMC_003), "2026-10");
        UUID voided = insertAllocation(LocalDate.parse("2026-10-04"), LocalDate.parse("2026-10-30"), "ROUTE_PRORATA", "VOID", null);
        actAs(accountId(seedEmail(FMC_003)));

        assertThatThrownBy(() -> temporaryPassAllocation.markIncluded(runId, List.of(voided)))
                .isInstanceOf(AppException.class)
                .extracting(error -> ((AppException) error).getErrorCode())
                .isEqualTo(ErrorCode.SETTLEMENT_ALLOCATION_CHANGED);
        assertThat(ErrorCode.SETTLEMENT_ALLOCATION_CHANGED.getCode()).isEqualTo(409);
    }

    @Test
    @DisplayName("T29 after the calculation, windowsForRun of the same run returns its own two windows with two lines each (Q1 (a))")
    void t29_aRunSeesItsOwnWindows() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");
        calculate(maker, runId).andExpect(status().isOk());

        List<PassAllocationWindow> windows = temporaryPassAllocation.windowsForRun(runId, LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-31"));

        assertThat(windows).extracting(PassAllocationWindow::passAllocationId)
                .containsExactlyInAnyOrder(ClearingDemoSeeder.allocationId(1), ClearingDemoSeeder.allocationId(2));
        assertThat(windows).allSatisfy(window -> assertThat(window.lines()).hasSize(2));
    }

    @Test
    @DisplayName("T33 when marking finds a window changed meanwhile, the whole calculation rolls back: 409, the run stays DRAFT, nothing written (Q1 (d), §2.1; REVIEW F2)")
    void t33_failedMarkRollsTheRunBack() throws Exception {
        seed();
        // Test-only trigger: the update of the 500,000 VND window is skipped, as if another writer had changed it first.
        admin().execute("create function uni66_t33_skip() returns trigger language plpgsql as $$ begin "
                + "if old.PassAllocationId = '" + ClearingDemoSeeder.allocationId(2) + "' then return null; end if; return new; end $$");
        admin().execute("create trigger uni66_t33 before update on tblPassAllocation for each row execute function uni66_t33_skip()");
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");

        calculate(maker, runId).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_ALLOCATION_CHANGED.getMessage()));

        assertNothingWritten(runId);
        assertThat(runRow("CLR-20261001-001")).containsEntry("inputdatahash", "0".repeat(64));
    }

    // ----- read -----

    @Test
    @DisplayName("T30 GET a calculated run: the run, two statements with code and name, four lines; an unknown id is 404 (Q11 (b))")
    void t30_readARun() throws Exception {
        seed();
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");
        calculate(maker, runId).andExpect(status().isOk());

        mvc.perform(get(RUNS + "/" + runId, maker)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.run.runNo").value("CLR-20261001-001"))
                .andExpect(jsonPath("$.data.run.status").value("CALCULATED"))
                .andExpect(jsonPath("$.data.statements.length()").value(2))
                .andExpect(jsonPath("$.data.statements[0].organizationCode").value("METRO"))
                .andExpect(jsonPath("$.data.statements[1].organizationCode").value("TRANSERCO"))
                .andExpect(jsonPath("$.data.statements[1].organizationName").isNotEmpty())
                .andExpect(jsonPath("$.data.lines.length()").value(4));
        mvc.perform(get(RUNS + "/" + UUID.randomUUID(), maker)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.SETTLEMENT_RUN_NOT_FOUND.getMessage()));
    }

    @Test
    @DisplayName("T31 the list shows October before September (Q11 (a))")
    void t31_listLatestFirst() throws Exception {
        Cookie maker = staffSession(FMC_003);
        openRun(maker, "2026-09");
        openRun(maker, "2026-10");

        mvc.perform(get(RUNS + "?page=0&size=10", maker)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.items[0].runNo").value("CLR-20261001-001"))
                .andExpect(jsonPath("$.data.items[1].runNo").value("CLR-20260901-001"));
    }

    @Test
    @DisplayName("T32 opening and calculating each write one tblSystemLog row with the RunNo (B36)")
    void t32_auditRows() throws Exception {
        Cookie maker = staffSession(FMC_003);
        UUID runId = openRun(maker, "2026-10");
        calculate(maker, runId).andExpect(status().isOk());

        assertThat(systemLogCount("Settlement run opened: CLR-20261001-001")).isEqualTo(1);
        assertThat(systemLogCount("Settlement run calculated: CLR-20261001-001")).isEqualTo(1);
    }

    // ----- helpers -----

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

    private Map<String, Object> runRow(String runNo) {
        return admin().queryForMap("select * from tblSettlementRun where RunNo = ?", runNo);
    }

    // class|funding|direction|version|amount|organization|route|source allocation|ride date, one per line of the run.
    private List<String> lineRows(UUID runId) {
        return admin().queryForList("select l.RevenueClass || '|' || l.FundingSource || '|' || l.Direction || '|' || l.RunVersion || '|' "
                + "|| l.AmountVnd || '|' || o.OrganizationCode || '|' || r.RouteCode || '|' || coalesce(l.SourcePassAllocationId::text, '-') "
                + "|| '|' || coalesce(l.SourceRideBusinessDate::text, '-') from tblSettlementLine l "
                + "join tblOrganization o on o.OrganizationId = l.OrganizationId join tblRoute r on r.RouteId = l.RouteId "
                + "where l.SettlementRunId = ?", String.class, runId);
    }

    private Map<String, Long> sumsByOrganization(String sql) {
        return admin().queryForList(sql).stream().collect(Collectors.toMap(
                row -> (String) row.get("organizationcode"), row -> ((Number) row.values().toArray()[1]).longValue()));
    }

    private int count(String sql) {
        Number value = admin().queryForObject(sql, Number.class);
        return value == null ? 0 : value.intValue();
    }

    private int routeId(String routeCode) {
        return admin().queryForObject("select RouteId from tblRoute where RouteCode = ?", Integer.class, routeCode);
    }

    private int insertRoute(String routeCode, int modeId, String routeKind) {
        admin().update("insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                + "values (?, 'Test route', ?, ?, false, date '2026-10-01', 'ACTIVE', ?, ?) on conflict (RouteCode) do nothing", routeCode, modeId, routeKind, SYSTEM_ID, SYSTEM_ID);
        return routeId(routeCode);
    }

    // One extra window on the 300,000 VND demo ticket (distinct dates keep UX_tblPassAllocation_Window satisfied).
    private UUID insertAllocation(LocalDate windowStart, LocalDate windowEnd, String bucket, String status, UUID settlementRunId) {
        UUID id = UUID.randomUUID();
        admin().update("insert into tblPassAllocation (PassAllocationId, PassengerTicketId, WindowStart, WindowEnd, IsProvisional, PricePaidVnd, "
                + "TotalWeightMilli, FormulaVersion, AllocationBucket, Status, SettlementRunId, CreatedBy, UpdatedBy) "
                + "values (?, ?, ?, ?, false, 0, 0, 'DTI_QD3316_2025_v1', ?, ?, ?, ?, ?)",
                id, ClearingDemoSeeder.ticketId(1), windowStart, windowEnd, bucket, status, settlementRunId, SYSTEM_ID, SYSTEM_ID);
        return id;
    }

    private void assertNothingWritten(UUID runId) {
        assertThat(runRow("CLR-20261001-001")).containsEntry("status", "DRAFT");
        assertThat(count("select count(*) from tblSettlementLine where SettlementRunId = '" + runId + "'")).isZero();
        assertThat(count("select count(*) from tblOperatorStatement where SettlementRunId = '" + runId + "'")).isZero();
        assertThat(count("select count(*) from tblPassAllocation where Status = 'INCLUDED_IN_SETTLEMENT'")).isZero();
    }

    private void actAs(UUID userAccountId) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new AuthenticatedUser(userAccountId, UserType.STAFF), null, List.of()));
    }

    // The Q4 text of a set of allocation ids: "A:" + lower-case id, sorted as text, joined by a line feed.
    private static String sortedAllocationText(UUID... ids) {
        return java.util.Arrays.stream(ids).map(UUID::toString).sorted().map(id -> "A:" + id).collect(Collectors.joining("\n"));
    }

    // Oracle of T15, T21, T24: the JDK's SHA-256 of the text Q4 defines.
    private static String sha256(String text) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    }

    // TRUNCATE does not fire the V20 delete triggers, so a calculated run can be removed between tests.
    private static void cleanClearingData() {
        JdbcTemplate db = admin();
        db.execute("drop trigger if exists uni66_t33 on tblPassAllocation");
        db.execute("drop function if exists uni66_t33_skip()");
        db.update("truncate tblSettlementRun, tblPassAllocation cascade");
        db.update("delete from tblUserRole where Reason = ?", T18_REASON);
        db.update("delete from tblPassengerTicket where TicketNo like 'DEMO-CLR-%'");
        db.update("delete from tblTransitAccount where TransitAccountId = ?", ClearingDemoSeeder.transitAccountId());
        db.update("delete from tblPassenger where PassengerId = ?", ClearingDemoSeeder.passengerId());
        db.update("delete from tblRoute where RouteCode like 'DEMO-%'");
    }
}
