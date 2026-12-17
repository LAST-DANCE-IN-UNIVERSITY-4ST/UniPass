package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.allocation.PassAllocationLineResponse;
import vn.unipass.dto.response.allocation.PassAllocationResponse;
import vn.unipass.entity.PassAllocation;
import vn.unipass.entity.PassAllocationLine;
import vn.unipass.enums.AllocationBucket;
import vn.unipass.enums.PassAllocationStatus;

/** UNI-32 TEST.md U11: PassAllocationMapper copies, without a Spring context. */
class PassAllocationMapperTest {

    private final PassAllocationMapper mapper = Mappers.getMapper(PassAllocationMapper.class);

    @Test
    @DisplayName("U11a toLineResponse copies every column of one PassAllocationLine")
    void u11a_lineCopiesEveryField() {
        PassAllocationLine line = PassAllocationLine.builder()
                .passAllocationLineId(1L)
                .passAllocationId(UUID.randomUUID())
                .routeId(10)
                .organizationId(5)
                .modeId((short) 1)
                .boardingsCount(20)
                .totalDistanceM(50_000L)
                .baseFareVndUsed(3000)
                .perKmVndUsed(450)
                .weightMilli(82_500_000L)
                .allocatedAmountVnd(209_924L)
                .build();

        PassAllocationLineResponse response = mapper.toLineResponse(line);

        assertThat(response.getRouteId()).isEqualTo(10);
        assertThat(response.getOrganizationId()).isEqualTo(5);
        assertThat(response.getModeId()).isEqualTo((short) 1);
        assertThat(response.getBoardingsCount()).isEqualTo(20);
        assertThat(response.getTotalDistanceM()).isEqualTo(50_000L);
        assertThat(response.getWeightMilli()).isEqualTo(82_500_000L);
        assertThat(response.getAllocatedAmountVnd()).isEqualTo(209_924L);
    }

    @Test
    @DisplayName("U11b toResponse copies the allocation's columns and attaches the lines given to it")
    void u11b_allocationCopiesEveryFieldAndAttachesLines() {
        UUID id = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        PassAllocation allocation = PassAllocation.builder()
                .passAllocationId(id)
                .passengerTicketId(ticketId)
                .windowStart(LocalDate.of(2026, 10, 15))
                .windowEnd(LocalDate.of(2026, 10, 31))
                .isProvisional(false)
                .pricePaidVnd(283_333L)
                .totalWeightMilli(196_500_000L)
                .formulaVersion("DTI_QD3316_2025_v1")
                .allocationBucket(AllocationBucket.ROUTE_PRORATA)
                .status(PassAllocationStatus.CALCULATED)
                .build();
        List<PassAllocationLineResponse> lines = List.of(PassAllocationLineResponse.builder().routeId(10).build());

        PassAllocationResponse response = mapper.toResponse(allocation, lines);

        assertThat(response.getPassAllocationId()).isEqualTo(id);
        assertThat(response.getPassengerTicketId()).isEqualTo(ticketId);
        assertThat(response.getWindowStart()).isEqualTo(LocalDate.of(2026, 10, 15));
        assertThat(response.getWindowEnd()).isEqualTo(LocalDate.of(2026, 10, 31));
        assertThat(response.getPricePaidVnd()).isEqualTo(283_333L);
        assertThat(response.getAllocationBucket()).isEqualTo(AllocationBucket.ROUTE_PRORATA);
        assertThat(response.getStatus()).isEqualTo(PassAllocationStatus.CALCULATED);
        assertThat(response.getLines()).isEqualTo(lines);
    }
}
