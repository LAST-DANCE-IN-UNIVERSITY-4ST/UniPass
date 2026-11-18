package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.dto.response.allocation.PassAllocationResponse;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.TransportMode;
import vn.unipass.service.TicketLifecycle;

/**
 * UNI-32 TEST.md T9 to T13, T16, T17: the DTi allocation job and the PassAllocation interface, called directly as a job
 * runner and as Kiên's settlement period would (no login, no HTTP). Each test buys and activates its own month pass.
 */
class PassAllocationScenarioTest extends AllocationScenarioSupport {

    private static final OffsetDateTime ACTIVATED_AT = OffsetDateTime.parse("2026-10-15T08:00:00Z");
    private static final LocalDate NOV_START = LocalDate.of(2026, 11, 1);
    private static final LocalDate NOV_END = LocalDate.of(2026, 11, 13);
    private static final LocalDate AS_OF = LocalDate.of(2026, 12, 1);

    @Autowired
    private TicketLifecycle lifecycle;

    private UUID buyAndActivateMonthPass() throws Exception {
        Wallet w = rider(false, 600_000);
        CreateTicketOrderRequest request = CreateTicketOrderRequest.builder().transitAccountId(w.transitAccountId())
                .lines(List.of(TicketOrderLineRequest.builder().productCode("MULTI_MONTH").quantity(1).build())).build();
        var placed = asRider(w, () -> orders.createOrder(request, clientKey()).body());
        asRider(w, () -> orders.payOrder(placed.getTicketOrderId(),
                PayTicketOrderRequest.builder().method(PaymentMethod.WALLET).pin(PIN).build(), clientKey()).body());
        lifecycle.activateOnFirstTap(w.transitAccountId(), ACTIVATED_AT);
        return admin().queryForObject("select PassengerTicketId from tblPassengerTicket where TransitAccountId = ?", UUID.class,
                w.transitAccountId());
    }

    @Test
    @DisplayName("UNI-32 T9, T11 a ride in November attributes to the November window (01/11-13/11); lines sum to the window's price (D3, E2, E3)")
    void t9AndT11_novemberRideAttributesToNovemberWindow() throws Exception {
        UUID ticketId = buyAndActivateMonthPass();
        int bus = busRoute("T9-BUS");
        int metro = metroRoute("T9-METRO");
        rideQuery.stub(ticketId, NOV_START, NOV_END, List.of(
                new RouteUsage(bus, transercoOrganizationId(), TransportMode.BUS, 5, 10_000),
                new RouteUsage(metro, metroOrganizationId(), TransportMode.METRO, 3, 6_000)));

        passAllocations.allocateDueWindows(AS_OF);

        Map<String, Object> allocation = passAllocationRow(ticketId, NOV_START, NOV_END);
        assertThat(allocation).containsEntry("allocationbucket", "ROUTE_PRORATA").containsEntry("pricepaidvnd", 216_667L);
        List<Map<String, Object>> lines = passAllocationLineRows((UUID) allocation.get("passallocationid"));
        assertThat(lines.stream().mapToLong(l -> ((Number) l.get("allocatedamountvnd")).longValue()).sum()).isEqualTo(216_667L);
        assertThat(lines.stream().mapToLong(l -> ((Number) l.get("weightmilli")).longValue()).sum())
                .isEqualTo((Long) allocation.get("totalweightmilli"));
    }

    @Test
    @DisplayName("UNI-32 T10 a November window with no ride is UNALLOCATED_POOL, no lines (E4, UP-CLR-11)")
    void t10_emptyWindowIsUnallocatedPool() throws Exception {
        UUID ticketId = buyAndActivateMonthPass();
        // No stub for this ticket's November window: FakeRideQuery answers an empty list by default.

        passAllocations.allocateDueWindows(AS_OF);

        Map<String, Object> allocation = passAllocationRow(ticketId, NOV_START, NOV_END);
        assertThat(allocation).containsEntry("allocationbucket", "UNALLOCATED_POOL").containsEntry("totalweightmilli", 0L);
        assertThat(passAllocationLineRows((UUID) allocation.get("passallocationid"))).isEmpty();
    }

    @Test
    @DisplayName("UNI-32 T12 running the job twice for the same window does not duplicate the allocation (E3, UX_tblPassAllocation_Window)")
    void t12_jobIsIdempotent() throws Exception {
        UUID ticketId = buyAndActivateMonthPass();

        passAllocations.allocateDueWindows(AS_OF);
        passAllocations.allocateDueWindows(AS_OF);

        Long count = admin().queryForObject(
                "select count(*) from tblPassAllocation where PassengerTicketId = ? and WindowStart = ? and WindowEnd = ?",
                Long.class, ticketId, NOV_START, NOV_END);
        assertThat(count).isEqualTo(1L);
    }

    @Test
    @DisplayName("UNI-32 T13 findForPeriod and markIncludedInSettlement work as Kiên's period would call them directly (E5, Q81, Q5)")
    void t13_findAndMarkForSettlementPeriod() throws Exception {
        UUID ticketId = buyAndActivateMonthPass();
        passAllocations.allocateDueWindows(AS_OF);
        UUID allocationId = (UUID) passAllocationRow(ticketId, NOV_START, NOV_END).get("passallocationid");
        UUID runId = insertSettlementRun();
        UUID otherRunId = insertSettlementRun();

        List<PassAllocationResponse> beforeMark = passAllocations.findForPeriod(NOV_START, NOV_END, runId);
        assertThat(beforeMark).extracting(PassAllocationResponse::getPassAllocationId).contains(allocationId);

        passAllocations.markIncludedInSettlement(List.of(allocationId), runId);

        assertThat(passAllocations.findForPeriod(NOV_START, NOV_END, otherRunId))
                .extracting(PassAllocationResponse::getPassAllocationId).doesNotContain(allocationId);
        assertThat(passAllocations.findForPeriod(NOV_START, NOV_END, runId))
                .extracting(PassAllocationResponse::getPassAllocationId).contains(allocationId);
    }

    @Test
    @DisplayName("UNI-32 T16 findForPeriod never returns a VOID allocation, even inside the window (review R1)")
    void t16_voidAllocationNeverReturned() throws Exception {
        UUID ticketId = buyAndActivateMonthPass();
        passAllocations.allocateDueWindows(AS_OF);
        UUID allocationId = (UUID) passAllocationRow(ticketId, NOV_START, NOV_END).get("passallocationid");
        admin().update("update tblPassAllocation set Status = 'VOID' where PassAllocationId = ?", allocationId);
        UUID runId = insertSettlementRun();

        assertThat(passAllocations.findForPeriod(NOV_START, NOV_END, runId))
                .extracting(PassAllocationResponse::getPassAllocationId).doesNotContain(allocationId);
    }

    @Test
    @DisplayName("UNI-32 T17 markIncludedInSettlement skips an allocation already under a different run, "
            + "and still marks the rest of the batch (review R2)")
    void t17_markSkipsAllocationUnderAnotherRun() throws Exception {
        UUID firstTicketId = buyAndActivateMonthPass();
        UUID secondTicketId = buyAndActivateMonthPass();
        passAllocations.allocateDueWindows(AS_OF);
        UUID firstAllocationId = (UUID) passAllocationRow(firstTicketId, NOV_START, NOV_END).get("passallocationid");
        UUID secondAllocationId = (UUID) passAllocationRow(secondTicketId, NOV_START, NOV_END).get("passallocationid");
        UUID approvedRunId = insertSettlementRun();
        passAllocations.markIncludedInSettlement(List.of(firstAllocationId), approvedRunId);
        UUID newRunId = insertSettlementRun();

        passAllocations.markIncludedInSettlement(List.of(firstAllocationId, secondAllocationId), newRunId);

        assertThat(passAllocationRow(firstTicketId, NOV_START, NOV_END)).containsEntry("settlementrunid", approvedRunId);
        assertThat(passAllocationRow(secondTicketId, NOV_START, NOV_END)).containsEntry("settlementrunid", newRunId);
    }
}
