package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.service.TicketLifecycle;

/**
 * UNI-90 TEST.md TR-02, TR-04 on a real PostgreSQL: the DTi allocation takes the refund off the months it covers.
 * The pass is the MULTI_MONTH of V18 (500,000, 30 days) activated on 15/10/2026, so its windows are 15/10-31/10 (17 days, 283,333)
 * and 01/11-13/11 (13 days, 216,667), the amounts PassAllocationScenarioTest T9 already asserts for November.
 */
class ConcessionRefundAllocationScenarioTest extends AllocationScenarioSupport {

    private static final OffsetDateTime ACTIVATED_AT = OffsetDateTime.parse("2026-10-15T08:00:00Z");
    private static final LocalDate OCT_START = LocalDate.of(2026, 10, 15);
    private static final LocalDate OCT_END = LocalDate.of(2026, 10, 31);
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

    private long allocatedPrice(UUID ticketId, LocalDate start, LocalDate end) {
        return ((Number) passAllocationRow(ticketId, start, end).get("pricepaidvnd")).longValue();
    }

    // Writes one refund bill line for the pass, the way the refund on approval does: the bill, its line and RefundedVnd on the pass.
    private void recordRefund(UUID ticketId, long refundVnd, LocalDate effectiveFrom) {
        UUID passengerId = admin().queryForObject("select PassengerId from tblPassengerTicket where PassengerTicketId = ?", UUID.class, ticketId);
        UUID accountId = admin().queryForObject("select TransitAccountId from tblPassengerTicket where PassengerTicketId = ?", UUID.class, ticketId);
        Integer legal = admin().query("select LegalDocumentId from tblLegalDocument limit 1", rs -> rs.next() ? rs.getInt(1) : null);
        if (legal == null) {
            legal = admin().queryForObject("insert into tblLegalDocument (DocumentCode, Title, IssuingBody, DocumentStatus, CreatedBy, UpdatedBy) "
                    + "values ('QD_ALLOC_TEST', 'QD test', 'UBND', 'OFFICIAL', ?, ?) returning LegalDocumentId", Integer.class, SYSTEM_ID, SYSTEM_ID);
        }
        admin().update("insert into tblEntitlementType (EntitlementCode, EntitlementName, EntitlementClass, AutoDerivedFromDob, RequiresEvidence, "
                + "LegalDocumentId, CreatedBy, UpdatedBy) select 'PRIORITY_STUDENT', 'Học sinh, sinh viên', 'PRIORITY', false, true, ?, ?, ? "
                + "where not exists (select 1 from tblEntitlementType where EntitlementCode = 'PRIORITY_STUDENT')", legal, SYSTEM_ID, SYSTEM_ID);
        short typeId = admin().queryForObject("select EntitlementTypeId from tblEntitlementType where EntitlementCode = 'PRIORITY_STUDENT'", Short.class);
        UUID userId = admin().queryForObject("select UserAccountId from tblPassenger where PassengerId = ?", UUID.class, passengerId);
        UUID entitlementId = UUID.randomUUID();
        // A second concession of the same type would overlap the first in time, so each refund gets its own dated validity.
        admin().update("insert into tblPassengerEntitlement (PassengerEntitlementId, PassengerId, EntitlementTypeId, ApprovalStatus, ValidFrom, ValidTo, "
                + "SourceChannel, CreatedBy, UpdatedBy) values (?, ?, ?, 'APPROVED', ?, ?, 'APP', ?, ?)",
                entitlementId, passengerId, typeId, effectiveFrom, effectiveFrom.plusDays(1), userId, userId);
        UUID receiptId = UUID.randomUUID();
        admin().update("insert into tblConcessionRefundReceipt (ConcessionRefundReceiptId, ReceiptNo, PassengerId, TransitAccountId, PassengerEntitlementId, "
                + "TotalRefundVnd, BalanceAfterVnd, ApprovedAt, CreatedBy, UpdatedBy) values (?, ?, ?, ?, ?, ?, 0, now(), ?, ?)",
                receiptId, "HT-T-" + Long.toString(System.nanoTime(), 36), passengerId, accountId, entitlementId, refundVnd, userId, userId);
        admin().update("insert into tblConcessionRefundLine (ConcessionRefundReceiptId, PassengerEntitlementId, PassengerTicketId, LineNo, StandardPriceVnd, "
                + "ConcessionPriceVnd, DifferenceVnd, ValidityDays, RefundDays, EffectiveFrom, RefundVnd, CreatedBy, UpdatedBy) "
                + "values (?, ?, ?, 1, 500000, 250000, 250000, 30, 9, ?, ?, ?, ?)",
                receiptId, entitlementId, ticketId, effectiveFrom, refundVnd, userId, userId);
        admin().update("update tblPassengerTicket set RefundedVnd = RefundedVnd + ?, RefundEffectiveFrom = ? where PassengerTicketId = ?",
                refundVnd, effectiveFrom, ticketId);
    }

    @Test
    @DisplayName("UNI-90 TR-02 a refund of 75,000 from 05/11 leaves October at 283,333 and takes November from 216,667 to 141,667")
    void refundFromApprovalDayIsTakenFromNovemberOnly() throws Exception {
        UUID ticketId = buyAndActivateMonthPass();
        recordRefund(ticketId, 75_000, LocalDate.of(2026, 11, 5));

        passAllocations.allocateDueWindows(AS_OF);

        assertThat(allocatedPrice(ticketId, OCT_START, OCT_END)).isEqualTo(283_333L);
        assertThat(allocatedPrice(ticketId, NOV_START, NOV_END)).isEqualTo(141_667L);
    }

    @Test
    @DisplayName("UNI-90 TR-04 a refund of 250,000 from the first day of the pass is spread over both months and the two windows add up to 500,000 - 250,000")
    void refundFromTheFirstDayIsSpreadOverTheWholePass() throws Exception {
        UUID ticketId = buyAndActivateMonthPass();
        recordRefund(ticketId, 250_000, LocalDate.of(2026, 10, 15));

        passAllocations.allocateDueWindows(AS_OF);

        assertThat(allocatedPrice(ticketId, OCT_START, OCT_END) + allocatedPrice(ticketId, NOV_START, NOV_END)).isEqualTo(250_000L);
    }

    @Test
    @DisplayName("UNI-90 TR-17 two refunds of 30,000 (from 02/11) and 20,000 (from 08/11) are both taken from November: October 283,333, November 216,667 - 50,000 = 166,667")
    void twoRefundsAreBothTakenFromTheirMonths() throws Exception {
        UUID ticketId = buyAndActivateMonthPass();
        recordRefund(ticketId, 30_000, LocalDate.of(2026, 11, 2));
        recordRefund(ticketId, 20_000, LocalDate.of(2026, 11, 8));

        passAllocations.allocateDueWindows(AS_OF);

        assertThat(allocatedPrice(ticketId, OCT_START, OCT_END)).isEqualTo(283_333L);
        assertThat(allocatedPrice(ticketId, NOV_START, NOV_END)).isEqualTo(166_667L);
    }
}
