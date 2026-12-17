package vn.unipass.wallet;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.junit.jupiter.api.BeforeEach;
import vn.unipass.service.PassAllocationService;
import vn.unipass.service.RideQuery;
import vn.unipass.service.SalesQuery;

/** Base of the UNI-32 allocation scenario tests: adds a route fixture and the fake RideQuery module Đo has not built yet. */
@Import(AllocationScenarioSupport.AllocationBeans.class)
public abstract class AllocationScenarioSupport extends TicketSalesScenarioSupport {

    @TestConfiguration
    static class AllocationBeans {

        // The real RideQuery of module Đo does not exist yet (UNI-32 Q2); tests stub it directly.
        @Bean
        @Primary
        FakeRideQuery fakeRideQuery() {
            return new FakeRideQuery();
        }

        // No FastAPI container in tests (UNI-37); defaults to the same 0.5 the real client falls back to.
        @Bean
        @Primary
        FakeRecommendationScoringClient fakeRecommendationScoringClient() {
            return new FakeRecommendationScoringClient();
        }
    }

    @Autowired
    protected FakeRideQuery rideQuery;

    @Autowired
    protected FakeRecommendationScoringClient recommendationScoringClient;

    @Autowired
    protected PassAllocationService passAllocations;

    @Autowired
    protected SalesQuery salesQuery;

    @BeforeEach
    void clearRideQueryStubs() {
        rideQuery.clear();
        recommendationScoringClient.stub(0.5);
    }

    // ----- fixtures -----

    /** A minimal ACTIVE bus route, for the RouteId foreign key of tblPassAllocationLine. */
    protected Integer busRoute(String routeCode) {
        return insertRoute(routeCode, (short) 1, "BUS_CITY");
    }

    /** A minimal ACTIVE metro route, for the RouteId foreign key of tblPassAllocationLine. */
    protected Integer metroRoute(String routeCode) {
        return insertRoute(routeCode, (short) 2, "METRO_LINE");
    }

    private Integer insertRoute(String routeCode, short modeId, String routeKind) {
        return admin().queryForObject(
                "insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                        + "values (?, ?, ?, ?, false, current_date, 'ACTIVE', ?, ?) returning RouteId",
                Integer.class, routeCode, routeCode, modeId, routeKind, SYSTEM_ID, SYSTEM_ID);
    }

    /** Seeded at every startup by StaffSeeder (srs-01 §3.3): the two demo operators. */
    protected int transercoOrganizationId() {
        return admin().queryForObject("select OrganizationId from tblOrganization where OrganizationCode = 'TRANSERCO'", Integer.class);
    }

    protected int metroOrganizationId() {
        return admin().queryForObject("select OrganizationId from tblOrganization where OrganizationCode = 'METRO'", Integer.class);
    }

    protected Map<String, Object> passAllocationRow(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd) {
        return admin().queryForMap(
                "select * from tblPassAllocation where PassengerTicketId = ? and WindowStart = ? and WindowEnd = ?",
                passengerTicketId, windowStart, windowEnd);
    }

    protected List<Map<String, Object>> passAllocationLineRows(UUID passAllocationId) {
        return admin().queryForList("select * from tblPassAllocationLine where PassAllocationId = ? order by RouteId", passAllocationId);
    }

    // A different calendar month per call, so two test runs never collide on UX_tblSettlementRun_Regular (PeriodType, PeriodStart).
    private static final java.util.concurrent.atomic.AtomicInteger SETTLEMENT_RUN_MONTH_OFFSET = new java.util.concurrent.atomic.AtomicInteger();

    /** A minimal DRAFT settlement run, only so markIncludedInSettlement has a real SettlementRunId to point at (FK). */
    protected UUID insertSettlementRun() {
        UUID id = UUID.randomUUID();
        LocalDate periodStart = LocalDate.of(2026, 1, 1).plusMonths(SETTLEMENT_RUN_MONTH_OFFSET.getAndIncrement());
        admin().update(
                "insert into tblSettlementRun (SettlementRunId, RunNo, RunType, PeriodType, PeriodStart, PeriodEnd, RunVersion, "
                        + "Status, InputDataHash, FormulaVersion, TotalGrossRevenueVnd, TotalCashCollectedVnd, TotalDeductionVnd, "
                        + "TotalNetPayableVnd, TotalSubsidyVnd, CalculatedBy, CreatedBy, UpdatedBy) "
                        + "values (?, ?, 'REGULAR', 'MONTHLY', ?, ?, 1, 'DRAFT', ?, 'TEST', 0, 0, 0, 0, 0, ?, ?, ?)",
                id, "TEST-" + id.toString().substring(0, 8), periodStart, periodStart.withDayOfMonth(periodStart.lengthOfMonth()),
                "0".repeat(64), SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);
        return id;
    }
}
