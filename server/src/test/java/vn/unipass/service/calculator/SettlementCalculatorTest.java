package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.clearing.FakePassAllocation;
import vn.unipass.clearing.FakeRideQuery;
import vn.unipass.domain.clearing.PassAllocationRouteLine;
import vn.unipass.domain.clearing.PassAllocationWindow;
import vn.unipass.domain.clearing.SettlementCalculation;
import vn.unipass.domain.clearing.SettlementCalculation.LineDraft;
import vn.unipass.domain.clearing.SettlementCalculation.StatementFigures;
import vn.unipass.domain.clearing.SettlementParty;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.domain.clearing.SubsidyLine;
import vn.unipass.enums.AllocationBucket;
import vn.unipass.enums.FundingSource;
import vn.unipass.enums.RevenueClass;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.impl.NotConnectedRideQuery;

/**
 * UNI-66 TEST.md U4–U17: the money of one run, without Spring or a database. Inputs come from FakePassAllocation and
 * FakeRideQuery, which hold only locked figures (08 §7; CLAUDE.md). Totals are compared with their source, not with a new number (Q13).
 */
class SettlementCalculatorTest {

    private static final int TRANSERCO = 101;
    private static final int METRO = 102;
    private static final int NOT_A_PARTY = 103;
    private static final List<SettlementParty> PARTIES = List.of(
            new SettlementParty(METRO, "METRO"), new SettlementParty(TRANSERCO, "TRANSERCO"));
    private static final LocalDate OCTOBER_5 = LocalDate.parse("2026-10-05");
    private static final LocalDate OCTOBER_6 = LocalDate.parse("2026-10-06");
    // SHA-256 of the empty string (FIPS 180-4).
    private static final String EMPTY_INPUT_HASH = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";

    private FakePassAllocation allocations() {
        return new FakePassAllocation(TRANSERCO, METRO);
    }

    private static List<PassAllocationWindow> windowsOf(FakePassAllocation fake) {
        return fake.windowsForRun(UUID.randomUUID(), LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-31"));
    }

    private static List<SingleRideFare> faresOf(FakeRideQuery fake) {
        return fake.singleRideFares(LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-31"));
    }

    private static StatementFigures statementOf(SettlementCalculation calculation, int organizationId) {
        return calculation.statements().stream().filter(s -> s.party().organizationId() == organizationId).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("U4 the 300,000 VND window becomes two PASS_PRORATA CR lines: METRO 216,585 and TRANSERCO 83,415, from its allocation (Q8 (a), 08 §7)")
    void u4_lineOf300kCase() {
        SettlementCalculation calculation = SettlementCalculator.calculate(windowsOf(allocations().with300kCase()), List.of(), PARTIES);

        assertThat(calculation.lines()).containsExactlyInAnyOrder(
                new LineDraft(METRO, FakePassAllocation.METRO_ROUTE, RevenueClass.PASS_PRORATA, 216_585L, FakePassAllocation.CASE_300K, null),
                new LineDraft(TRANSERCO, FakePassAllocation.BUS_ROUTE, RevenueClass.PASS_PRORATA, 83_415L, FakePassAllocation.CASE_300K, null));
    }

    @Test
    @DisplayName("U5 the 500,000 VND window becomes TRANSERCO 209,924 and METRO 290,076 (08 §7, Q17)")
    void u5_lineOf500kCase() {
        SettlementCalculation calculation = SettlementCalculator.calculate(windowsOf(allocations().with500kCase()), List.of(), PARTIES);

        assertThat(calculation.lines()).extracting(LineDraft::organizationId, LineDraft::amountVnd)
                .containsExactlyInAnyOrder(org.assertj.core.groups.Tuple.tuple(TRANSERCO, 209_924L), org.assertj.core.groups.Tuple.tuple(METRO, 290_076L));
    }

    @Test
    @DisplayName("U6 300,000 VND only: METRO gross 216,585, TRANSERCO 83,415, net = gross, the rest 0; run gross and net 300,000 (CLAUDE.md, Q8 (c)(d))")
    void u6_statementsAndTotalsOf300kCase() {
        SettlementCalculation calculation = SettlementCalculator.calculate(windowsOf(allocations().with300kCase()), List.of(), PARTIES);

        assertThat(statementOf(calculation, METRO)).isEqualTo(new StatementFigures(PARTIES.get(0), 216_585L, 0L, 0L, 0L, 216_585L));
        assertThat(statementOf(calculation, TRANSERCO)).isEqualTo(new StatementFigures(PARTIES.get(1), 83_415L, 0L, 0L, 0L, 83_415L));
        assertThat(List.of(calculation.totalGrossRevenueVnd(), calculation.totalNetPayableVnd(), calculation.totalSubsidyVnd(),
                calculation.totalCashCollectedVnd(), calculation.totalDeductionVnd()))
                .containsExactly(300_000L, 300_000L, 0L, 0L, 0L);
    }

    @Test
    @DisplayName("U7 with both cases, each organization's PASS_PRORATA total equals the sum of its allocated amounts (UP-CLR-12)")
    void u7_passTotalsEqualTheirSource() {
        FakePassAllocation fake = allocations().with300kCase().with500kCase();
        List<PassAllocationWindow> windows = windowsOf(fake);

        SettlementCalculation calculation = SettlementCalculator.calculate(windows, List.of(), PARTIES);

        Map<Integer, Long> fromLines = calculation.lines().stream()
                .collect(Collectors.groupingBy(LineDraft::organizationId, Collectors.summingLong(LineDraft::amountVnd)));
        Map<Integer, Long> fromSource = windows.stream().flatMap(window -> window.lines().stream())
                .collect(Collectors.groupingBy(PassAllocationRouteLine::organizationId, Collectors.summingLong(PassAllocationRouteLine::allocatedAmountVnd)));
        assertThat(fromLines).isEqualTo(fromSource);
    }

    @Test
    @DisplayName("U8 two metro rows give two SINGLE_RIDE lines, 8,595 on 05/10 and 18,625 on 06/10 (Q8 (b), Q83)")
    void u8_singleRideLines() {
        FakeRideQuery rides = new FakeRideQuery().returning(
                new SingleRideFare(METRO, FakePassAllocation.METRO_ROUTE, OCTOBER_5, FakeRideQuery.METRO_1_TO_2, List.of(1L)),
                new SingleRideFare(METRO, FakePassAllocation.METRO_ROUTE, OCTOBER_6, FakeRideQuery.METRO_1_TO_12, List.of(2L)));

        SettlementCalculation calculation = SettlementCalculator.calculate(List.of(), faresOf(rides), PARTIES);

        assertThat(calculation.lines()).containsExactlyInAnyOrder(
                new LineDraft(METRO, FakePassAllocation.METRO_ROUTE, RevenueClass.SINGLE_RIDE, 8_595L, null, OCTOBER_5),
                new LineDraft(METRO, FakePassAllocation.METRO_ROUTE, RevenueClass.SINGLE_RIDE, 18_625L, null, OCTOBER_6));
    }

    @Test
    @DisplayName("U9 a zero share and a zero fare write no line, but the ride id still goes to the hash input (CK AmountVnd > 0, Q8)")
    void u9_zeroAmountsWriteNoLine() {
        UUID window = UUID.randomUUID();
        FakePassAllocation fake = allocations().with(new PassAllocationWindow(window, AllocationBucket.ROUTE_PRORATA,
                List.of(new PassAllocationRouteLine(FakePassAllocation.BUS_ROUTE, TRANSERCO, FakePassAllocation.BUS, 0, 0L, 0L))));
        FakeRideQuery rides = new FakeRideQuery().returning(
                new SingleRideFare(METRO, FakePassAllocation.METRO_ROUTE, OCTOBER_5, 0L, List.of(7L)));

        SettlementCalculation calculation = SettlementCalculator.calculate(windowsOf(fake), faresOf(rides), PARTIES);

        assertThat(calculation.lines()).isEmpty();
        assertThat(calculation.rideIds()).containsExactly(7L);
        assertThat(calculation.acceptedAllocationIds()).containsExactly(window);
    }

    @Test
    @DisplayName("U10 an UNALLOCATED_POOL window writes no line but is taken by the run (UP-CLR-11, Q1 (b))")
    void u10_unallocatedPoolIsTakenWithoutALine() {
        UUID pool = UUID.randomUUID();
        FakePassAllocation fake = allocations().with(new PassAllocationWindow(pool, AllocationBucket.UNALLOCATED_POOL, List.of()));

        SettlementCalculation calculation = SettlementCalculator.calculate(windowsOf(fake), List.of(), PARTIES);

        assertThat(calculation.lines()).isEmpty();
        assertThat(calculation.acceptedAllocationIds()).containsExactly(pool);
    }

    @Test
    @DisplayName("U11 a DIRECT_SCOPE_ROUTE window stops the calculation (Q1 (c))")
    void u11_directScopeIsRefused() {
        List<PassAllocationWindow> windows = windowsOf(allocations().with(
                new PassAllocationWindow(UUID.randomUUID(), AllocationBucket.DIRECT_SCOPE_ROUTE, List.of())));

        assertThatThrownBy(() -> SettlementCalculator.calculate(windows, List.of(), PARTIES))
                .isInstanceOf(AppException.class)
                .extracting(error -> ((AppException) error).getErrorCode())
                .isEqualTo(ErrorCode.SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED);
    }

    @Test
    @DisplayName("U12 revenue of an organization that is not a settlement party stops the calculation (Q9 (A))")
    void u12_revenueOutsideThePartiesIsRefused() {
        List<SingleRideFare> fares = faresOf(new FakeRideQuery().returning(
                new SingleRideFare(NOT_A_PARTY, FakePassAllocation.METRO_ROUTE, OCTOBER_5, FakeRideQuery.METRO_1_TO_2, List.of(1L))));

        assertThatThrownBy(() -> SettlementCalculator.calculate(List.of(), fares, PARTIES))
                .isInstanceOf(AppException.class)
                .extracting(error -> ((AppException) error).getErrorCode())
                .isEqualTo(ErrorCode.SETTLEMENT_PARTY_MISSING);
    }

    @Test
    @DisplayName("U18 a zero-fare row of an organization that is not a settlement party is refused too (Q9 (A); REVIEW F1)")
    void u18_zeroRowOutsideThePartiesIsRefused() {
        List<SingleRideFare> fares = faresOf(new FakeRideQuery().returning(
                new SingleRideFare(NOT_A_PARTY, FakePassAllocation.METRO_ROUTE, OCTOBER_5, 0L, List.of(1L))));

        assertThatThrownBy(() -> SettlementCalculator.calculate(List.of(), fares, PARTIES))
                .isInstanceOf(AppException.class)
                .extracting(error -> ((AppException) error).getErrorCode())
                .isEqualTo(ErrorCode.SETTLEMENT_PARTY_MISSING);
    }

    @Test
    @DisplayName("U19 a 0 VND route share of an organization that is not a settlement party is refused too (Q9 (A); REVIEW-2 R1)")
    void u19_zeroShareOutsideThePartiesIsRefused() {
        List<PassAllocationWindow> windows = windowsOf(allocations().with(new PassAllocationWindow(UUID.randomUUID(),
                AllocationBucket.ROUTE_PRORATA,
                List.of(new PassAllocationRouteLine(FakePassAllocation.BUS_ROUTE, NOT_A_PARTY, FakePassAllocation.BUS, 0, 0L, 0L)))));

        assertThatThrownBy(() -> SettlementCalculator.calculate(windows, List.of(), PARTIES))
                .isInstanceOf(AppException.class)
                .extracting(error -> ((AppException) error).getErrorCode())
                .isEqualTo(ErrorCode.SETTLEMENT_PARTY_MISSING);
    }

    @Test
    @DisplayName("U13 no window and no ride: one statement of zeros per party, no line (UP-CLR-25)")
    void u13_zeroStatements() {
        SettlementCalculation calculation = SettlementCalculator.calculate(List.of(), List.of(), PARTIES);

        assertThat(calculation.statements()).containsExactly(
                new StatementFigures(PARTIES.get(0), 0L, 0L, 0L, 0L, 0L), new StatementFigures(PARTIES.get(1), 0L, 0L, 0L, 0L, 0L));
        assertThat(calculation.lines()).isEmpty();
    }

    @Test
    @DisplayName("U14 the hash of no input is the SHA-256 of the empty string (Q4)")
    void u14_hashOfNothing() {
        assertThat(SettlementCalculator.inputDataHash(Set.of(), Set.of())).isEqualTo(EMPTY_INPUT_HASH);
    }

    @Test
    @DisplayName("U15 allocation ids are hashed as 'A:<id>' lines sorted as text, whatever the input order (Q4)")
    void u15_allocationIdsAreSorted() throws Exception {
        UUID a = UUID.fromString("00000000-0000-7000-8102-000000000001");
        UUID b = UUID.fromString("00000000-0000-7000-8102-000000000002");

        assertThat(SettlementCalculator.inputDataHash(List.of(b, a), List.of())).isEqualTo(sha256("A:" + a + "\nA:" + b));
        assertThat(SettlementCalculator.inputDataHash(List.of(b, a), List.of())).isEqualTo(SettlementCalculator.inputDataHash(List.of(a, b), List.of()));
    }

    @Test
    @DisplayName("U16 ride ids are sorted as numbers: 9 before 10 (Q4)")
    void u16_rideIdsAreSortedAsNumbers() throws Exception {
        assertThat(SettlementCalculator.inputDataHash(List.of(), List.of(10L, 9L))).isEqualTo(sha256("R:9\nR:10"));
    }

    @Test
    @DisplayName("U17 the temporary RideQuery answers with no fares and does not throw (Q3 (A))")
    void u17_notConnectedRideQueryIsEmpty() {
        assertThat(new NotConnectedRideQuery().singleRideFares(LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-31"))).isEmpty();
    }

    @Test
    @DisplayName("UNI-99 U10 a state-paid line is Subsidy, not Gross: gross 1,500 from two fares, subsidy 375,000, net 376,500, run subsidy 375,000 (08 §4.10)")
    void u99_10_subsidyIsNotGross() {
        UUID freeCalc = UUID.randomUUID();
        List<SingleRideFare> fares = List.of(
                new SingleRideFare(TRANSERCO, 1, OCTOBER_5, 1_000L, List.of(1L)),
                new SingleRideFare(TRANSERCO, 1, OCTOBER_6, 500L, List.of(2L)));
        List<SubsidyLine> subsidies = List.of(new SubsidyLine(TRANSERCO, 1, RevenueClass.FREE_IMPUTED, 375_000L, freeCalc, null));

        SettlementCalculation calculation = SettlementCalculator.calculate(List.of(), fares, subsidies, PARTIES);

        StatementFigures transerco = statementOf(calculation, TRANSERCO);
        assertThat(transerco.grossRevenueVnd()).isEqualTo(1_500L);
        assertThat(transerco.subsidyRevenueVnd()).isEqualTo(375_000L);
        assertThat(transerco.netPayableVnd()).isEqualTo(376_500L);
        assertThat(statementOf(calculation, METRO).subsidyRevenueVnd()).isZero();
        assertThat(calculation.totalGrossRevenueVnd()).isEqualTo(1_500L);
        assertThat(calculation.totalSubsidyVnd()).isEqualTo(375_000L);
        assertThat(calculation.totalNetPayableVnd()).isEqualTo(376_500L);
        assertThat(calculation.lines()).contains(new LineDraft(TRANSERCO, 1, RevenueClass.FREE_IMPUTED, 375_000L, null, null,
                FundingSource.STATE_SUBSIDY, freeCalc, null));
    }

    @Test
    @DisplayName("UNI-99 U11 a run with no subsidy line keeps subsidy 0 and the figures it had before (regression of UP-CLR-18)")
    void u99_11_noSubsidyKeepsOldFigures() {
        SettlementCalculation calculation = SettlementCalculator.calculate(windowsOf(allocations().with300kCase()), List.of(), PARTIES);

        assertThat(calculation.totalSubsidyVnd()).isZero();
        assertThat(statementOf(calculation, METRO).subsidyRevenueVnd()).isZero();
        assertThat(statementOf(calculation, METRO).netPayableVnd()).isEqualTo(216_585L);
    }

    @Test
    @DisplayName("UNI-99 U12 a subsidy line of an organization that is not a settlement party is refused with SETTLEMENT_PARTY_MISSING")
    void u99_12_subsidyOfANonPartyIsRefused() {
        List<SubsidyLine> subsidies = List.of(
                new SubsidyLine(NOT_A_PARTY, 1, RevenueClass.RING1_SUBSIDY, 9_255L, null, UUID.randomUUID()));

        assertThatThrownBy(() -> SettlementCalculator.calculate(List.of(), List.of(), subsidies, PARTIES))
                .isInstanceOf(AppException.class)
                .extracting(error -> ((AppException) error).getErrorCode()).isEqualTo(ErrorCode.SETTLEMENT_PARTY_MISSING);
    }

    // Oracle of U15, U16: the JDK's SHA-256 of the text Q4 defines.
    private static String sha256(String text) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
    }
}
