package vn.unipass.clearing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.unipass.domain.clearing.SubsidyLine;
import vn.unipass.enums.RevenueClass;
import vn.unipass.enums.UserType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.security.AuthenticatedUser;
import vn.unipass.service.FreeTicketSubsidy;
import vn.unipass.wallet.WalletScenarioSupport;

/**
 * UNI-99 TEST.md T1–T10, T12, T14, T15: the state-paid revenue of one month, read from finished rides on a real PostgreSQL, through
 * the FreeTicketSubsidy interface of module Thu. Rides are inserted directly in August 2026, a month nothing else uses, and removed
 * after each test. Every expected number comes from the spec: the sample of Q15, the DTi weights 651,200 and 250,800 of CLAUDE.md,
 * and the electronic bus fare 3,000 + 450/km of Q3a.
 */
class FreeTicketSubsidyScenarioTest extends WalletScenarioSupport {

    private static final LocalDate FROM = LocalDate.of(2026, 8, 1);
    private static final LocalDate TO = LocalDate.of(2026, 8, 31);
    private static final LocalDate DAY = LocalDate.of(2026, 8, 12);
    private static final long WEIGHT_ROUTE_A = 651_200L;
    private static final long WEIGHT_ROUTE_B = 250_800L;

    @Autowired
    FreeTicketSubsidy freeTicketSubsidy;

    private record Line(int organizationId, int routeId) {}

    private UUID fareMediumId;
    private UUID transitAccountId;
    private int routeA;
    private int orgA;
    private int routeB;
    private int orgB;

    @BeforeEach
    void setUpMonth() {
        cleanMonth();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new AuthenticatedUser(SYSTEM_ID, UserType.STAFF), null, List.of()));
        Wallet wallet = newWallet("ACTIVE");
        transitAccountId = wallet.transitAccountId();
        fareMediumId = UUID.randomUUID();
        admin().update("insert into tblFareMedium (FareMediumId, TransitAccountId, MediumType, TokenHash, Status, IssuedAt, "
                        + "CreatedBy, UpdatedBy) values (?, ?, 'APP_QR', decode(?, 'hex'), 'ACTIVE', now(), ?, ?)",
                fareMediumId, transitAccountId, UUID.randomUUID().toString().replace("-", ""), SYSTEM_ID, SYSTEM_ID);
        int[] a = newOperatorAndRoute(true);
        int[] b = newOperatorAndRoute(true);
        orgA = a[0];
        routeA = a[1];
        orgB = b[0];
        routeB = b[1];
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        cleanMonth();
    }

    // ----- free entitlements (QĐ 3316 mục 3.3) -----

    @Test
    @DisplayName("T1, T2 3 free riders over 30,000 m and 2 month-pass riders over 40,000 m at 250,000: 125,000 each, 375,000 in total, split 270,732 and 104,268 over the two routes")
    void t1_t2_sampleMonthAndItsSplit() {
        standardMonth();

        List<SubsidyLine> lines = freeTicketSubsidy.subsidyForRun(newRun(), FROM, TO);

        Map<String, Object> calc = liveFreeCalc();
        assertThat(((Number) calc.get("imputedvalueperticketvnd")).longValue()).isEqualTo(125_000L);
        assertThat(((Number) calc.get("activefreeticketscount")).intValue()).isEqualTo(3);
        assertThat(((Number) calc.get("totalimputedrevenuevnd")).longValue()).isEqualTo(375_000L);
        assertThat(((Number) calc.get("avgprioritymonthpricevnd")).longValue()).isEqualTo(250_000L);
        assertThat(calc.get("status")).isEqualTo("CALCULATED");

        assertThat(admin().queryForList("select OrganizationId || '|' || RouteId || '|' || BoardingsCount || '|' || WeightMilli || '|' "
                + "|| AllocatedAmountVnd from tblFreeTicketAllocationLine order by RouteId", String.class))
                .containsExactly(orgA + "|" + routeA + "|2|" + WEIGHT_ROUTE_A + "|270732", orgB + "|" + routeB + "|1|" + WEIGHT_ROUTE_B + "|104268");
        assertThat(lines).extracting(SubsidyLine::organizationId, SubsidyLine::routeId, SubsidyLine::revenueClass, SubsidyLine::amountVnd)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(orgA, routeA, RevenueClass.FREE_IMPUTED, 270_732L),
                        org.assertj.core.groups.Tuple.tuple(orgB, routeB, RevenueClass.FREE_IMPUTED, 104_268L));
        assertThat(lines.stream().mapToLong(SubsidyLine::amountVnd).sum()).isEqualTo(375_000L);
    }

    @Test
    @DisplayName("T3 a rider with two free rides is one rider (Q8): 10,000 m over 1 rider and 20,000 m over 1 month-pass rider gives 125,000")
    void t3_aRiderCountsOnce() {
        UUID freeRider = newPassengerWithoutAccount().passengerId();
        UUID passRider = newPassengerWithoutAccount().passengerId();
        insertFreeRide(freeRider, routeA, orgA, 5_000, 300_000L);
        insertFreeRide(freeRider, routeA, orgA, 5_000, 351_200L);
        insertPassRide(passRider, 20_000);

        freeTicketSubsidy.subsidyForRun(newRun(), FROM, TO);

        Map<String, Object> calc = liveFreeCalc();
        assertThat(((Number) calc.get("activefreeticketscount")).intValue()).isEqualTo(1);
        assertThat(((Number) calc.get("totalimputedrevenuevnd")).longValue()).isEqualTo(125_000L);
    }

    @Test
    @DisplayName("T4 an OPEN free ride and an EXIT_INFERRED free ride are left out of the riders and the metres (Q5, A1)")
    void t4_unfinishedRidesAreIgnored() {
        standardMonth();
        insertRide(newPassengerWithoutAccount().passengerId(), null, "FREE_ENTITLEMENT", "COVERED_BY_FREE", "OPEN", routeA, orgA, 1, null,
                null, null, null, null, false);
        insertRide(newPassengerWithoutAccount().passengerId(), null, "FREE_ENTITLEMENT", "COVERED_BY_FREE", "EXIT_INFERRED", routeA, orgA, 1,
                99_999, 1_000_000L, null, null, null, true);

        freeTicketSubsidy.subsidyForRun(newRun(), FROM, TO);

        Map<String, Object> calc = liveFreeCalc();
        assertThat(((Number) calc.get("activefreeticketscount")).intValue()).isEqualTo(3);
        assertThat(((Number) calc.get("totalimputedrevenuevnd")).longValue()).isEqualTo(375_000L);
        assertThat(((Number) calc.get("totaldistancefreem")).longValue()).isEqualTo(30_000L);
    }

    @Test
    @DisplayName("T5 free riders but nobody on a month pass: FREE_SUBSIDY_COHORT_EMPTY and no calculation is left behind (Q10)")
    void t5_noMonthPassRiders() {
        insertFreeRide(newPassengerWithoutAccount().passengerId(), routeA, orgA, 10_000, WEIGHT_ROUTE_A);

        UUID run = newRun();
        assertThatThrownBy(() -> freeTicketSubsidy.subsidyForRun(run, FROM, TO))
                .isInstanceOf(AppException.class)
                .extracting(error -> ((AppException) error).getErrorCode()).isEqualTo(ErrorCode.FREE_SUBSIDY_COHORT_EMPTY);

        assertThat(count("select count(*) from tblFreeTicketMonthlyCalc where Status = 'CALCULATED'")).isZero();
    }

    @Test
    @DisplayName("T6 a month with no free ride: one calculation row with total 0 and no subsidy line (Q10)")
    void t6_noFreeRides() {
        List<SubsidyLine> lines = freeTicketSubsidy.subsidyForRun(newRun(), FROM, TO);

        assertThat(lines).isEmpty();
        Map<String, Object> calc = liveFreeCalc();
        assertThat(((Number) calc.get("totalimputedrevenuevnd")).longValue()).isZero();
        assertThat(((Number) calc.get("activefreeticketscount")).intValue()).isZero();
        assertThat(count("select count(*) from tblFreeTicketAllocationLine")).isZero();
    }

    // ----- Ring 1 waiver (NQ 68/2026 Điều 8 khoản 1) -----

    @Test
    @DisplayName("T7 two finished waived bus rides of 6,000 m and 1,234 m: 5,700 + 3,555 = 9,255 on one RING1_SUBSIDY line, not rounded up (Q3a, Q3b-1)")
    void t7_ring1Fares() {
        UUID rider = newPassengerWithoutAccount().passengerId();
        insertWaivedRide(rider, routeA, orgA, 1, 6_000);
        insertWaivedRide(rider, routeA, orgA, 1, 1_234);

        List<SubsidyLine> lines = freeTicketSubsidy.subsidyForRun(newRun(), FROM, TO);

        assertThat(lines).extracting(SubsidyLine::organizationId, SubsidyLine::routeId, SubsidyLine::revenueClass, SubsidyLine::amountVnd)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(orgA, routeA, RevenueClass.RING1_SUBSIDY, 9_255L));
        Map<String, Object> calc = liveRing1Calc();
        assertThat(((Number) calc.get("totalsubsidyvnd")).longValue()).isEqualTo(9_255L);
        assertThat(((Number) calc.get("ridescount")).intValue()).isEqualTo(2);
        assertThat(((Number) calc.get("totaldistancem")).longValue()).isEqualTo(7_234L);
        assertThat(count("select count(*) from tblRing1SubsidyLine where AllocatedAmountVnd = 9255")).isEqualTo(1);
    }

    @Test
    @DisplayName("T8 a Ring 1 boarding still OPEN is paid 0 and counted as an exception (Q3a, Q3b-2)")
    void t8_openRing1BoardingIsCounted() {
        UUID rider = newPassengerWithoutAccount().passengerId();
        insertWaivedRide(rider, routeA, orgA, 1, 6_000);
        int ring1Stop = newStop("RING1");
        insertRide(rider, null, "STORED_VALUE", "PENDING", "OPEN", routeA, orgA, 1, null, null, 3_000, 450, ring1Stop, false);

        List<SubsidyLine> lines = freeTicketSubsidy.subsidyForRun(newRun(), FROM, TO);

        assertThat(lines).extracting(SubsidyLine::amountVnd).containsExactly(5_700L);
        assertThat(((Number) liveRing1Calc().get("openridesexcludedcount")).intValue()).isEqualTo(1);
    }

    @Test
    @DisplayName("T9 a waived ride on a metro line is not a Ring 1 bus ride and earns nothing (Q3a: buses only)")
    void t9_metroIsNotCounted() {
        insertWaivedRide(newPassengerWithoutAccount().passengerId(), routeA, orgA, 2, 6_000);

        List<SubsidyLine> lines = freeTicketSubsidy.subsidyForRun(newRun(), FROM, TO);

        assertThat(lines).isEmpty();
        assertThat(((Number) liveRing1Calc().get("ridescount")).intValue()).isZero();
    }

    @Test
    @DisplayName("T10 the same rider with a free-entitlement ride and a waived ride is counted once in each, never twice in one (Q3 b)")
    void t10_noDoubleCounting() {
        UUID rider = newPassengerWithoutAccount().passengerId();
        UUID passRider = newPassengerWithoutAccount().passengerId();
        insertFreeRide(rider, routeA, orgA, 10_000, WEIGHT_ROUTE_A);
        insertPassRide(passRider, 20_000);
        insertWaivedRide(rider, routeB, orgB, 1, 6_000);

        List<SubsidyLine> lines = freeTicketSubsidy.subsidyForRun(newRun(), FROM, TO);

        assertThat(lines).extracting(SubsidyLine::revenueClass, SubsidyLine::organizationId, SubsidyLine::amountVnd).containsExactlyInAnyOrder(
                org.assertj.core.groups.Tuple.tuple(RevenueClass.FREE_IMPUTED, orgA, 125_000L),
                org.assertj.core.groups.Tuple.tuple(RevenueClass.RING1_SUBSIDY, orgB, 5_700L));
        assertThat(((Number) liveFreeCalc().get("activefreeticketscount")).intValue()).isEqualTo(1);
        assertThat(((Number) liveRing1Calc().get("ridescount")).intValue()).isEqualTo(1);
    }

    // ----- period, recalculation, void (Q11) -----

    @Test
    @DisplayName("T12 a period that is not one calendar month (a day) is refused with SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED (Q11)")
    void t12_onlyAWholeMonth() {
        UUID run = newRun();

        assertThatThrownBy(() -> freeTicketSubsidy.subsidyForRun(run, DAY, DAY))
                .isInstanceOf(AppException.class)
                .extracting(error -> ((AppException) error).getErrorCode()).isEqualTo(ErrorCode.SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED);
    }

    @Test
    @DisplayName("T14 a recalculation voids the old calculation of the month and writes one new, with the same totals (Q11)")
    void t14_recalculationVoidsTheOld() {
        standardMonth();
        UUID run = newRun();

        List<SubsidyLine> first = freeTicketSubsidy.subsidyForRun(run, FROM, TO);
        List<SubsidyLine> second = freeTicketSubsidy.subsidyForRun(run, FROM, TO);

        assertThat(count("select count(*) from tblFreeTicketMonthlyCalc where Status = 'CALCULATED'")).isEqualTo(1);
        assertThat(count("select count(*) from tblFreeTicketMonthlyCalc where Status = 'VOID'")).isEqualTo(1);
        assertThat(count("select count(*) from tblRing1SubsidyCalc where Status = 'CALCULATED'")).isEqualTo(1);
        assertThat(count("select count(*) from tblRing1SubsidyCalc where Status = 'VOID'")).isEqualTo(1);
        assertThat(second.stream().mapToLong(SubsidyLine::amountVnd).sum()).isEqualTo(first.stream().mapToLong(SubsidyLine::amountVnd).sum())
                .isEqualTo(375_000L);
    }

    @Test
    @DisplayName("T15 voiding the run voids its calculations, so the month can be calculated again by a new run (Q11)")
    void t15_voidingTheRunFreesTheMonth() {
        standardMonth();
        UUID run = newRun();
        freeTicketSubsidy.subsidyForRun(run, FROM, TO);

        assertThat(freeTicketSubsidy.voidForRun(run)).isEqualTo(2);

        assertThat(count("select count(*) from tblFreeTicketMonthlyCalc where Status = 'CALCULATED'")).isZero();
        assertThat(count("select count(*) from tblRing1SubsidyCalc where Status = 'CALCULATED'")).isZero();
        // The run itself is VOID after SettlementRunService.voidRun; only then may a new REGULAR run of the month exist (UP-CLR-17).
        admin().update("update tblSettlementRun set Status = 'VOID' where SettlementRunId = ?", run);
        List<SubsidyLine> again = freeTicketSubsidy.subsidyForRun(newRun(), FROM, TO);
        assertThat(again.stream().mapToLong(SubsidyLine::amountVnd).sum()).isEqualTo(375_000L);
    }

    // ----- fixtures -----

    // The sample of Q15: 3 free riders over 30,000 m (routes A, B, A with the DTi weights 651,200, 250,800 and 0), and 2 month-pass
    // riders over 40,000 m, at the seeded priority price 250,000.
    private void standardMonth() {
        insertFreeRide(newPassengerWithoutAccount().passengerId(), routeA, orgA, 10_000, WEIGHT_ROUTE_A);
        insertFreeRide(newPassengerWithoutAccount().passengerId(), routeB, orgB, 10_000, WEIGHT_ROUTE_B);
        insertFreeRide(newPassengerWithoutAccount().passengerId(), routeA, orgA, 10_000, 0L);
        insertPassRide(newPassengerWithoutAccount().passengerId(), 20_000);
        insertPassRide(newPassengerWithoutAccount().passengerId(), 20_000);
    }

    private int[] newOperatorAndRoute(boolean subsidized) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        JdbcTemplate db = admin();
        int organizationId = db.queryForObject(
                "insert into tblOrganization (OrganizationCode, OrganizationName, OrganizationType, IsSettlementParty, IsActive, "
                        + "CreatedBy, UpdatedBy) values (?, 'UNI-99 operator', 'BUS_OPERATOR', true, true, ?, ?) returning OrganizationId",
                Integer.class, "U99-" + suffix, SYSTEM_ID, SYSTEM_ID);
        int routeId = db.queryForObject(
                "insert into tblRoute (RouteCode, RouteName, ModeId, RouteKind, IsSubsidized, OpenedDate, Status, CreatedBy, UpdatedBy) "
                        + "values (?, 'UNI-99 route', 1, 'BUS_CITY', ?, current_date, 'ACTIVE', ?, ?) returning RouteId",
                Integer.class, "U99" + suffix, subsidized, SYSTEM_ID, SYSTEM_ID);
        return new int[] {organizationId, routeId};
    }

    private int newStop(String zoneCode) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return admin().queryForObject("insert into tblStop (StopCode, StopName, StopKind, Latitude, Longitude, ZoneCode, Status, CreatedBy, UpdatedBy) "
                + "values (?, 'UNI-99 stop', 'BUS_STOP', 21.0, 105.8, ?, 'ACTIVE', ?, ?) returning StopId",
                Integer.class, "U99S" + suffix, zoneCode, SYSTEM_ID, SYSTEM_ID);
    }

    private UUID newRun() {
        UUID runId = UUID.randomUUID();
        admin().update("insert into tblSettlementRun (SettlementRunId, RunNo, RunType, PeriodType, PeriodStart, PeriodEnd, RunVersion, Status, "
                        + "InputDataHash, FormulaVersion, TotalGrossRevenueVnd, TotalCashCollectedVnd, TotalDeductionVnd, TotalNetPayableVnd, "
                        + "TotalSubsidyVnd, CalculatedBy, CreatedBy, UpdatedBy) values (?, ?, 'REGULAR', 'MONTHLY', ?, ?, 1, 'DRAFT', "
                        + "repeat('0', 64), 'DTI_QD3316_2025_v1', 0, 0, 0, 0, 0, ?, ?, ?)",
                runId, "UNI99-" + runId.toString().substring(0, 8), FROM, TO, SYSTEM_ID, SYSTEM_ID, SYSTEM_ID);
        return runId;
    }

    // A finished ride on a free entitlement (COVERED_BY_FREE), the weight being the DTi weight the tap-out wrote.
    private void insertFreeRide(UUID passengerId, int routeId, int organizationId, int distanceM, long weightMilli) {
        insertRide(passengerId, null, "FREE_ENTITLEMENT", "COVERED_BY_FREE", "COMPLETED", routeId, organizationId, 1, distanceM, weightMilli,
                null, null, null, false);
    }

    // A finished ride on a MULTI_MONTH pass of that rider.
    private void insertPassRide(UUID passengerId, int distanceM) {
        UUID ticketId = UUID.randomUUID();
        OffsetDateTime start = OffsetDateTime.of(2026, 8, 1, 0, 0, 0, 0, ZoneOffset.ofHours(7));
        admin().update("insert into tblPassengerTicket (PassengerTicketId, TicketNo, TicketProductId, TransitAccountId, PassengerId, "
                        + "RiderClassApplied, PricePaidVnd, Status, PurchasedAt, ActivatedAt, ValidFrom, ValidTo, AllocationStatus, "
                        + "AllocationWindowStart, AllocationWindowEnd, CreatedBy, UpdatedBy) "
                        + "select ?, ?, TicketProductId, ?, ?, 'STANDARD', 500000, 'EXPIRED', ?, ?, ?, ?, 'FINALIZED', ?, ?, ?, ? "
                        + "from tblTicketProduct where ProductCode = 'MULTI_MONTH'",
                ticketId, "UNI99-" + ticketId.toString().substring(0, 8), transitAccountId, passengerId, start, start, start,
                start.plusDays(30), FROM, TO, SYSTEM_ID, SYSTEM_ID);
        insertRide(passengerId, ticketId, "TIME_PASS", "COVERED_BY_PASS", "COMPLETED", routeA, orgA, 1, distanceM, 100_000L, null, null, null, false);
    }

    // A finished bus or metro ride that the Ring 1 waiver made free: FREE_ENTITLEMENT with FareStatus WAIVED, boarded at 3,000 + 450/km.
    private void insertWaivedRide(UUID passengerId, int routeId, int organizationId, int modeId, int distanceM) {
        insertRide(passengerId, null, "FREE_ENTITLEMENT", "WAIVED", "COMPLETED", routeId, organizationId, modeId, distanceM, null, 3_000, 450,
                null, false);
    }

    private void insertRide(UUID passengerId, UUID ticketId, String coverageType, String fareStatus, String status, int routeId,
            int organizationId, int modeId, Integer distanceM, Long weightMilli, Integer baseFareVnd, Integer perKmVnd, Integer originStopId,
            boolean exitInferred) {
        admin().update("insert into tblRide (BusinessDate, FareMediumId, TransitAccountId, PassengerId, PassengerTicketId, CoverageType, "
                        + "RouteId, OrganizationId, ModeId, OriginStopId, BoardedAt, DistanceM, DistanceSource, ExitInferred, FareAmountVnd, "
                        + "FareWeightMilli, BaseFareVnd, PerKmVnd, Status, FareStatus, MatchingVersion) "
                        + "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?, ?, ?, ?, 1)",
                DAY, fareMediumId, transitAccountId, passengerId, ticketId, coverageType, routeId, organizationId, modeId, originStopId,
                DAY.atTime(8, 0).atOffset(ZoneOffset.ofHours(7)), distanceM,
                exitInferred ? "TERMINAL_DEFAULT" : (distanceM == null ? null : "TAP_PAIR"), exitInferred, weightMilli, baseFareVnd, perKmVnd,
                status, fareStatus);
    }

    private Map<String, Object> liveFreeCalc() {
        return admin().queryForMap("select * from tblFreeTicketMonthlyCalc where Status = 'CALCULATED'");
    }

    private Map<String, Object> liveRing1Calc() {
        return admin().queryForMap("select * from tblRing1SubsidyCalc where Status = 'CALCULATED'");
    }

    private int count(String sql) {
        Number value = admin().queryForObject(sql, Number.class);
        return value == null ? 0 : value.intValue();
    }

    // TRUNCATE does not fire the delete triggers; the subsidy tables go with the run through their foreign keys.
    private void cleanMonth() {
        JdbcTemplate db = admin();
        db.update("truncate tblSettlementRun cascade");
        db.update("delete from tblRide where BusinessDate between ? and ?", FROM, TO);
        db.update("delete from tblPassengerTicket where TicketNo like 'UNI99-%'");
    }
}
