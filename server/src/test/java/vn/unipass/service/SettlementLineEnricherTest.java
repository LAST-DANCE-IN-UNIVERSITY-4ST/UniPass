package vn.unipass.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.clearing.FakeRideQuery;
import vn.unipass.domain.clearing.SingleRideUsage;
import vn.unipass.dto.response.clearing.SettlementLineResponse;
import vn.unipass.entity.Organization;
import vn.unipass.entity.SettlementLine;
import vn.unipass.enums.FundingSource;
import vn.unipass.enums.RevenueClass;
import vn.unipass.enums.SettlementDirection;
import vn.unipass.mapper.SettlementRunMapper;
import vn.unipass.mapper.SettlementRunMapperImpl;
import vn.unipass.repository.PassAllocationJdbcRepository;
import vn.unipass.repository.SubsidyJdbcRepository;
import vn.unipass.service.impl.SettlementLineEnricher;

class SettlementLineEnricherTest {

    SettlementRunMapper settlementRunMapper;
    Map<String, PassAllocationJdbcRepository.AllocationTicketDetail> stubbedDetails;
    PassAllocationJdbcRepository passAllocationJdbcRepository;
    SettlementLineEnricher enricher;
    FakeRideQuery rideQuery;

    @BeforeEach
    void setUp() {
        settlementRunMapper = new SettlementRunMapperImpl();
        stubbedDetails = new HashMap<>();
        passAllocationJdbcRepository = new PassAllocationJdbcRepository(null) {
            @Override
            public Map<String, AllocationTicketDetail> findTicketDetailsForAllocations(Collection<UUID> ids) {
                return stubbedDetails;
            }
        };
        rideQuery = new FakeRideQuery();
        enricher = new SettlementLineEnricher(settlementRunMapper, passAllocationJdbcRepository, rideQuery, new SubsidyJdbcRepository(null));
    }

    @Test
    @DisplayName("Deduction and cash offset lines have null unitPriceModeText")
    void deductionAndCashOffsetLinesHaveNullUnitPrice() {
        SettlementLine deduction = SettlementLine.builder()
                .settlementLineId(1L)
                .organizationId(1)
                .revenueClass(RevenueClass.DEDUCTION)
                .fundingSource(FundingSource.STATE_SUBSIDY)
                .direction(SettlementDirection.DR)
                .amountVnd(50_000L)
                .build();

        SettlementLine cashOffset = SettlementLine.builder()
                .settlementLineId(2L)
                .organizationId(1)
                .revenueClass(RevenueClass.CASH_OFFSET)
                .fundingSource(FundingSource.OPERATOR_CASH_KEPT)
                .direction(SettlementDirection.DR)
                .amountVnd(10_000L)
                .build();

        Organization org = Organization.builder()
                .organizationId(1)
                .organizationCode("TRANSERCO")
                .organizationName("Tổng công ty Vận tải Hà Nội")
                .build();

        List<SettlementLineResponse> results = enricher.enrich(List.of(deduction, cashOffset), org);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getUnitPriceModeText()).isNull();
        assertThat(results.get(1).getUnitPriceModeText()).isNull();
    }

    @Test
    @DisplayName("Pass allocation line uses BaseFareVndUsed and PerKmVndUsed from repository")
    void passAllocationUsesBaseAndPerKmRates() {
        UUID allocId = UUID.randomUUID();
        SettlementLine line = SettlementLine.builder()
                .settlementLineId(10L)
                .organizationId(2)
                .routeId(101)
                .revenueClass(RevenueClass.PASS_PRORATA)
                .fundingSource(FundingSource.PASSENGER_FARE)
                .direction(SettlementDirection.CR)
                .amountVnd(216_585L)
                .sourcePassAllocationId(allocId)
                .build();

        Organization org = Organization.builder()
                .organizationId(2)
                .organizationCode("METRO")
                .organizationName("Hà Nội Metro")
                .build();

        PassAllocationJdbcRepository.AllocationTicketDetail detail = new PassAllocationJdbcRepository.AllocationTicketDetail(
                allocId, 101, "2A", "Cát Linh - Hà Đông", "TK-202610-001", "MULTI_MONTH", "Nguyễn Văn A", 44, 352_000L,
                (short) 2, 8_000, 850);

        stubbedDetails.put(allocId + "_101", detail);

        List<SettlementLineResponse> results = enricher.enrich(List.of(line), Map.of(2, org));

        assertThat(results).hasSize(1);
        SettlementLineResponse res = results.get(0);
        assertThat(res.getUnitPriceModeText()).isEqualTo("Metro: 8.000đ + 850đ/km");
        assertThat(res.getTicketNo()).isEqualTo("TK-202610-001");
        assertThat(res.getTicketName()).isEqualTo("Vé tháng liên thông đa phương thức");
        assertThat(res.getPassengerName()).isEqualTo("Nguyễn Văn A");
        assertThat(res.getRouteCode()).isEqualTo("2A");
        assertThat(res.getRouteName()).isEqualTo("Cát Linh - Hà Đông");
        assertThat(res.getAiBoardings()).isEqualTo(44);
        assertThat(res.getTotalDistanceM()).isEqualTo(352_000L);
    }

    @Test
    @DisplayName("Single ride line generates VL ticket code and standard unit price")
    void singleRideGeneratesVlTicketAndStandardRate() {
        SettlementLine line = SettlementLine.builder()
                .settlementLineId(20L)
                .organizationId(1)
                .revenueClass(RevenueClass.SINGLE_RIDE)
                .fundingSource(FundingSource.PASSENGER_FARE)
                .direction(SettlementDirection.CR)
                .amountVnd(8_595L)
                .sourceRideBusinessDate(LocalDate.of(2026, 10, 15))
                .build();

        Organization org = Organization.builder()
                .organizationId(1)
                .organizationCode("METRO")
                .build();

        List<SettlementLineResponse> results = enricher.enrich(List.of(line), org);

        assertThat(results).hasSize(1);
        SettlementLineResponse res = results.get(0);
        assertThat(res.getTicketNo()).isEqualTo("VL-261015");
        assertThat(res.getUnitPriceModeText()).isEqualTo("Metro: 8.000đ + 850đ/km");
    }

    // ---- UNI-84: kilometres, rides and route of a SINGLE_RIDE line (SPECS B6, B6a, Q3, Q5, Q6, Q9, Q10) ----

    private static final LocalDate DAY = LocalDate.of(2026, 10, 15);

    private static SettlementLine singleRideLine(long id, int organizationId, int routeId, LocalDate day, long amountVnd) {
        return SettlementLine.builder()
                .settlementLineId(id)
                .organizationId(organizationId)
                .routeId(routeId)
                .revenueClass(RevenueClass.SINGLE_RIDE)
                .fundingSource(FundingSource.PASSENGER_FARE)
                .direction(SettlementDirection.CR)
                .amountVnd(amountVnd)
                .sourceRideBusinessDate(day)
                .build();
    }

    private static SingleRideUsage usage(int organizationId, int routeId, LocalDate day, int rides, Long metres) {
        return new SingleRideUsage(organizationId, routeId, day, rides, metres, "BUS_04", "Buýt 04 Giáp Bát–Nhổn", List.of(), 0);
    }

    private static SingleRideUsage usageWithRiders(int rides, List<String> names, int riderCount) {
        return new SingleRideUsage(1, 7, DAY, rides, 1_000L, "BUS_04", "Buýt 04 Giáp Bát–Nhổn", names, riderCount);
    }

    private static Organization transerco() {
        return Organization.builder().organizationId(1).organizationCode("TRANSERCO").build();
    }

    private static SettlementLine passLine(UUID allocId) {
        return SettlementLine.builder()
                .settlementLineId(10L).organizationId(2).routeId(101).revenueClass(RevenueClass.PASS_PRORATA)
                .fundingSource(FundingSource.PASSENGER_FARE).direction(SettlementDirection.CR).amountVnd(216_585L)
                .sourcePassAllocationId(allocId).build();
    }

    private static PassAllocationJdbcRepository.AllocationTicketDetail metro2aDetail(UUID allocId, long totalDistanceM) {
        return new PassAllocationJdbcRepository.AllocationTicketDetail(
                allocId, 101, "2A", "Cát Linh - Hà Đông", "TK-202610-001", "MULTI_MONTH", "Nguyễn Văn A", 44, totalDistanceM,
                (short) 2, 8_000, 850);
    }

    private static Organization metro() {
        return Organization.builder().organizationId(2).organizationCode("METRO").build();
    }

    @Test
    @DisplayName("UNI-84 T01 single ride line gets the metres its group's rides recorded")
    void t01_singleRideGetsMetresOfItsGroup() {
        rideQuery.returningUsage(usage(1, 7, DAY, 2, 3_500L));

        SettlementLineResponse res = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 8_595L)), transerco()).get(0);

        assertThat(res.getTotalDistanceM()).isEqualTo(3_500L);
    }

    @Test
    @DisplayName("UNI-84 T02 single ride line gets the count of its group's rides, not a fixed 1")
    void t02_singleRideGetsRideCount() {
        rideQuery.returningUsage(usage(1, 7, DAY, 2, 3_500L));

        SettlementLineResponse res = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 8_595L)), transerco()).get(0);

        assertThat(res.getAiBoardings()).isEqualTo(2);
    }

    @Test
    @DisplayName("UNI-84 T03 single ride line gets the route code and name of its group")
    void t03_singleRideGetsRoute() {
        rideQuery.returningUsage(usage(1, 7, DAY, 2, 3_500L));

        SettlementLineResponse res = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 8_595L)), transerco()).get(0);

        assertThat(res.getRouteCode()).isEqualTo("BUS_04");
        assertThat(res.getRouteName()).isEqualTo("Buýt 04 Giáp Bát–Nhổn");
    }

    @Test
    @DisplayName("UNI-84 T04 the amount stays the locked 8,595 and the ticket number stays VL-261015")
    void t04_amountAndTicketNoDoNotChange() {
        rideQuery.returningUsage(usage(1, 7, DAY, 1, 1_000L));

        SettlementLineResponse res = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 8_595L)), transerco()).get(0);

        assertThat(res.getAmountVnd()).isEqualTo(8_595L);
        assertThat(res.getTicketNo()).isEqualTo("VL-261015");
    }

    @Test
    @DisplayName("UNI-84 T05 no matching group leaves metres and rides null and does not throw")
    void t05_noMatchingGroupIsNull() {
        SettlementLineResponse res = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 8_595L)), transerco()).get(0);

        assertThat(res.getTotalDistanceM()).isNull();
        assertThat(res.getAiBoardings()).isNull();
    }

    @Test
    @DisplayName("UNI-84 T06 two routes on one day each get the metres of their own route")
    void t06_routesDoNotMix() {
        rideQuery.returningUsage(usage(1, 7, DAY, 1, 3_500L), usage(1, 8, DAY, 1, 1_200L));

        List<SettlementLineResponse> res = enricher.enrich(
                List.of(singleRideLine(30L, 1, 7, DAY, 8_595L), singleRideLine(31L, 1, 8, DAY, 8_595L)), transerco());

        assertThat(res.get(0).getTotalDistanceM()).isEqualTo(3_500L);
        assertThat(res.get(1).getTotalDistanceM()).isEqualTo(1_200L);
    }

    @Test
    @DisplayName("UNI-84 T07 three single ride lines on three days read RideQuery once over the first to the last day")
    void t07_oneCallOverTheDateRange() {
        LocalDate first = LocalDate.of(2026, 10, 14);
        LocalDate last = LocalDate.of(2026, 10, 16);

        enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 8_595L), singleRideLine(31L, 1, 7, last, 8_595L),
                singleRideLine(32L, 1, 7, first, 8_595L)), transerco());

        assertThat(rideQuery.usageCalls()).hasSize(1);
        assertThat(rideQuery.usageCalls().get(0)).containsExactly(first, last);
    }

    @Test
    @DisplayName("UNI-84 T08 lines that are not single rides do not call RideQuery and a pass line keeps its metres")
    void t08_noSingleRideNoCall() {
        UUID allocId = UUID.randomUUID();
        stubbedDetails.put(allocId + "_101", metro2aDetail(allocId, 352_000L));

        List<SettlementLineResponse> res = enricher.enrich(List.of(passLine(allocId)), metro());

        assertThat(rideQuery.usageCalls()).isEmpty();
        assertThat(res.get(0).getTotalDistanceM()).isEqualTo(352_000L);
    }

    @Test
    @DisplayName("UNI-84 T09 a pass line whose allocation recorded 0 metres has null metres")
    void t09_passLineWithZeroMetresIsNull() {
        UUID allocId = UUID.randomUUID();
        stubbedDetails.put(allocId + "_101", metro2aDetail(allocId, 0L));

        SettlementLineResponse res = enricher.enrich(List.of(passLine(allocId)), metro()).get(0);

        assertThat(res.getTotalDistanceM()).isNull();
    }

    @Test
    @DisplayName("UNI-84 T17 a group whose rides recorded 0 metres gives 0, not null")
    void t17_zeroMetresStaysZero() {
        rideQuery.returningUsage(usage(1, 7, DAY, 1, 0L));

        SettlementLineResponse res = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 3_000L)), transerco()).get(0);

        assertThat(res.getTotalDistanceM()).isEqualTo(0L);
        assertThat(res.getAiBoardings()).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-84 T23 single ride line carries the rider names and the rider count of its group")
    void t23_singleRideGetsRiders() {
        rideQuery.returningUsage(usageWithRiders(5, List.of("Nguyễn Văn An", "Trần Thị Bình", "Lê Văn Chi"), 5));

        SettlementLineResponse res = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 3_000L)), transerco()).get(0);

        assertThat(res.getPassengerNames()).containsExactly("Nguyễn Văn An", "Trần Thị Bình", "Lê Văn Chi");
        assertThat(res.getPassengerCount()).isEqualTo(5);
    }

    @Test
    @DisplayName("UNI-84 T24 a group of guests only has no names and a rider count of 1")
    void t24_guestsOnlyHaveNoNames() {
        rideQuery.returningUsage(usageWithRiders(2, List.of(), 1));

        SettlementLineResponse res = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 3_000L)), transerco()).get(0);

        assertThat(res.getPassengerNames()).isEmpty();
        assertThat(res.getPassengerCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-84 T25 no matching group and a pass line carry no rider figure")
    void t25_noRiderFigureWithoutAGroup() {
        UUID allocId = UUID.randomUUID();
        stubbedDetails.put(allocId + "_101", metro2aDetail(allocId, 352_000L));

        SettlementLineResponse single = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 3_000L)), transerco()).get(0);
        SettlementLineResponse pass = enricher.enrich(List.of(passLine(allocId)), metro()).get(0);

        assertThat(single.getPassengerNames()).isNull();
        assertThat(single.getPassengerCount()).isNull();
        assertThat(pass.getPassengerNames()).isNull();
        assertThat(pass.getPassengerCount()).isNull();
    }

    @Test
    @DisplayName("UNI-84 T18 a group with no recorded distance has null metres")
    void t18_noRecordedDistanceIsNull() {
        rideQuery.returningUsage(usage(1, 7, DAY, 1, null));

        SettlementLineResponse res = enricher.enrich(List.of(singleRideLine(30L, 1, 7, DAY, 3_000L)), transerco()).get(0);

        assertThat(res.getTotalDistanceM()).isNull();
    }
}
