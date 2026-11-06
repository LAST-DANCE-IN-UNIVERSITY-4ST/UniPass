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
import vn.unipass.dto.response.clearing.SettlementLineResponse;
import vn.unipass.entity.Organization;
import vn.unipass.entity.SettlementLine;
import vn.unipass.enums.FundingSource;
import vn.unipass.enums.RevenueClass;
import vn.unipass.enums.SettlementDirection;
import vn.unipass.mapper.SettlementRunMapper;
import vn.unipass.mapper.SettlementRunMapperImpl;
import vn.unipass.repository.PassAllocationJdbcRepository;
import vn.unipass.service.impl.SettlementLineEnricher;

class SettlementLineEnricherTest {

    SettlementRunMapper settlementRunMapper;
    Map<String, PassAllocationJdbcRepository.AllocationTicketDetail> stubbedDetails;
    PassAllocationJdbcRepository passAllocationJdbcRepository;
    SettlementLineEnricher enricher;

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
        enricher = new SettlementLineEnricher(settlementRunMapper, passAllocationJdbcRepository);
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
}
