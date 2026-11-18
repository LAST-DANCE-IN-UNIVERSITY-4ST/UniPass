package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.EntitlementTypeRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.service.ConcessionRefundService;

/**
 * UNI-90 TEST.md TR-09, TR-12, TR-13: the refund paid when a concession is approved after a month pass was bought, on a real PostgreSQL.
 * The month pass is inserted directly, like TicketCancelScenarioTest does. Prices are the seeded ones of V18 (MULTI_MONTH: STANDARD
 * 500,000, PRIORITY 250,000), so a pass not yet tapped is refunded the whole difference, 250,000 (SPECS 4c rule 2).
 */
class ConcessionRefundScenarioTest extends WalletScenarioSupport {

    @Autowired
    private ConcessionRefundService refunds;

    @Autowired
    private PassengerEntitlementRepository entitlements;

    @Autowired
    private EntitlementTypeRepository types;

    private short studentTypeId() {
        Integer legal = admin().query("select LegalDocumentId from tblLegalDocument where DocumentCode = 'QD_VE_LIEN_THONG_2025' limit 1",
                rs -> rs.next() ? rs.getInt(1) : null);
        if (legal == null) {
            legal = admin().queryForObject("insert into tblLegalDocument (DocumentCode, Title, IssuingBody, DocumentStatus, CreatedBy, UpdatedBy) "
                    + "values ('QD_VE_LIEN_THONG_2025', 'QD test', 'UBND', 'OFFICIAL', ?, ?) returning LegalDocumentId", Integer.class, SYSTEM_ID, SYSTEM_ID);
        }
        admin().update("insert into tblEntitlementType (EntitlementCode, EntitlementName, EntitlementClass, AutoDerivedFromDob, RequiresEvidence, "
                + "LegalDocumentId, CreatedBy, UpdatedBy) select 'PRIORITY_STUDENT', 'Học sinh, sinh viên', 'PRIORITY', false, true, ?, ?, ? "
                + "where not exists (select 1 from tblEntitlementType where EntitlementCode = 'PRIORITY_STUDENT')", legal, SYSTEM_ID, SYSTEM_ID);
        return admin().queryForObject("select EntitlementTypeId from tblEntitlementType where EntitlementCode = 'PRIORITY_STUDENT'", Short.class);
    }

    // An approved concession whose application was filed two days ago (SPECS 4b R3: only passes bought after the application count).
    private UUID approvedEntitlement(Wallet w, short typeId) {
        UUID id = UUID.randomUUID();
        admin().update("insert into tblPassengerEntitlement (PassengerEntitlementId, PassengerId, EntitlementTypeId, ApprovalStatus, ValidFrom, "
                + "SourceChannel, CreatedAt, CreatedBy, UpdatedBy) values (?, ?, ?, 'APPROVED', current_date, 'APP', ?, ?, ?)",
                id, w.passengerId(), typeId, OffsetDateTime.now(ZoneOffset.UTC).minusDays(2), w.userId(), w.userId());
        return id;
    }

    // A month pass not yet tapped, bought one day ago at the standard price 500,000 (V18); returns the ticket id.
    private UUID monthPassNotYetTapped(Wallet w, OffsetDateTime purchasedAt) {
        UUID orderId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        String suffix = Long.toString(System.nanoTime(), 36);
        int productId = admin().queryForObject("select TicketProductId from tblTicketProduct where ProductCode = 'MULTI_MONTH'", Integer.class);
        admin().update("insert into tblTicketOrder (TicketOrderId, OrderNo, Channel, BuyerTransitAccountId, HolderPassengerId, Status, CurrencyCode, "
                + "SubtotalVnd, DiscountVnd, TotalAmountVnd, PaidAmountVnd, PlacedAt, PaidAt, IssuedAt, IdempotencyKey, CreatedBy, UpdatedBy) "
                + "values (?, ?, 'WEB', ?, ?, 'ISSUED', 'VND', 500000, 0, 500000, 500000, now(), now(), now(), ?, ?, ?)",
                orderId, "TO-" + suffix, w.transitAccountId(), w.passengerId(), "seed-" + orderId, w.userId(), w.userId());
        long lineId = admin().queryForObject("insert into tblTicketOrderLine (TicketOrderId, LineNo, TicketProductId, RiderClassApplied, Quantity, "
                + "UnitPriceVnd, LineAmountVnd, CreatedBy, UpdatedBy) values (?, 1, ?, 'STANDARD', 1, 500000, 500000, ?, ?) returning TicketOrderLineId",
                Long.class, orderId, productId, w.userId(), w.userId());
        admin().update("insert into tblPassengerTicket (PassengerTicketId, TicketNo, TicketOrderLineId, TicketProductId, TransitAccountId, PassengerId, "
                + "RiderClassApplied, PricePaidVnd, Status, PurchasedAt, AllocationStatus, CreatedBy, UpdatedBy) "
                + "values (?, ?, ?, ?, ?, ?, 'STANDARD', 500000, 'ISSUED', ?, 'PENDING', ?, ?)",
                ticketId, "TK-" + suffix, lineId, productId, w.transitAccountId(), w.passengerId(), purchasedAt, w.userId(), w.userId());
        return ticketId;
    }

    private Optional<UUID> approve(UUID entitlementId, UUID reviewer) {
        PassengerEntitlement entitlement = entitlements.findById(entitlementId).orElseThrow();
        EntitlementType type = types.findById(entitlement.getEntitlementTypeId()).orElseThrow();
        return refunds.refundOnApproval(entitlement, type, reviewer);
    }

    @Test
    @DisplayName("UNI-90 TR-13, TR-09 an approval refunds the difference 250,000 to the wallet once, writes the bill and the two notices, and a second run does nothing")
    void approvalRefundsOnceAndTellsTheRider() throws Exception {
        Wallet w = newWallet("ACTIVE");
        short typeId = studentTypeId();
        UUID entitlementId = approvedEntitlement(w, typeId);
        UUID ticketId = monthPassNotYetTapped(w, OffsetDateTime.now(ZoneOffset.UTC).minusDays(1));

        Optional<UUID> receiptId = approve(entitlementId, w.userId());

        assertThat(receiptId).isPresent();
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(250_000L);
        List<Map<String, Object>> ledgerLines = ledgerRows(w.transitAccountId());
        assertThat(ledgerLines).hasSize(1);
        assertThat(ledgerLines.get(0)).containsEntry("entrytype", "REFUND").containsEntry("direction", "CR").containsEntry("amountvnd", 250_000L);
        assertThat(paymentRows(w.transitAccountId())).hasSize(1);
        Map<String, Object> ticket = admin().queryForMap("select RefundedVnd, RefundEffectiveFrom from tblPassengerTicket where PassengerTicketId = ?", ticketId);
        assertThat(ticket).containsEntry("refundedvnd", 250_000L);
        assertThat(ticket.get("refundeffectivefrom")).isNull();
        Map<String, Object> receipt = admin().queryForMap("select ReceiptNo, TotalRefundVnd, BalanceAfterVnd from tblConcessionRefundReceipt where ConcessionRefundReceiptId = ?", receiptId.get());
        assertThat(receipt).containsEntry("totalrefundvnd", 250_000L).containsEntry("balanceaftervnd", 250_000L);
        assertThat((String) receipt.get("receiptno")).startsWith("HT-");
        List<Map<String, Object>> notices = admin().queryForList("select Channel, Title, Body, Payload::text as payload from tblNotification where PassengerId = ? "
                + "and Title like 'Hoàn tiền%' or PassengerId = ? and Title like '[UniPass] Hoàn tiền%' order by Channel", w.passengerId(), w.passengerId());
        assertThat(notices).extracting(row -> row.get("channel")).containsExactlyInAnyOrder("IN_APP", "EMAIL");
        assertThat(notices).allSatisfy(row -> {
            assertThat((String) row.get("body")).contains("Học sinh, sinh viên");
            assertThat((String) row.get("payload")).contains(receiptId.get().toString());
        });

        assertThat(approve(entitlementId, w.userId())).isEmpty();
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(250_000L);
    }

    @Test
    @DisplayName("UNI-90 TR-12 the owner opens the bill (200, 250,000), another passenger gets 404 REFUND_RECEIPT_NOT_FOUND")
    void onlyTheOwnerOpensTheBill() throws Exception {
        Wallet owner = newWallet("ACTIVE");
        Wallet other = newWallet("ACTIVE");
        short typeId = studentTypeId();
        UUID entitlementId = approvedEntitlement(owner, typeId);
        monthPassNotYetTapped(owner, OffsetDateTime.now(ZoneOffset.UTC).minusDays(1));
        UUID receiptId = approve(entitlementId, owner.userId()).orElseThrow();
        Cookie ownerSession = loginAs(owner);
        Cookie otherSession = loginAs(other);

        mvc.perform(MockMvcRequestBuilders.get("/api/v1/refund-receipts/" + receiptId).cookie(ownerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalRefundVnd").value(250_000))
                .andExpect(jsonPath("$.data.entitlementName").value("Học sinh, sinh viên"))
                .andExpect(jsonPath("$.data.lines[0].refundVnd").value(250_000));
        mvc.perform(MockMvcRequestBuilders.get("/api/v1/refund-receipts/" + receiptId).cookie(otherSession))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.REFUND_RECEIPT_NOT_FOUND.getMessage()));
    }

    @Test
    @DisplayName("UNI-90 TR-08 a pass bought before the application was filed is not refunded")
    void passBoughtBeforeTheApplicationIsNotRefunded() {
        Wallet w = newWallet("ACTIVE");
        short typeId = studentTypeId();
        UUID entitlementId = approvedEntitlement(w, typeId);
        monthPassNotYetTapped(w, OffsetDateTime.now(ZoneOffset.UTC).minusDays(5));

        assertThat(approve(entitlementId, w.userId())).isEmpty();
        assertThat(storedBalance(w.transitAccountId())).isNull();
    }

    @Test
    @DisplayName("UNI-90 review B1 cancelling a pass after its concession refund gives back only what is still paid: 250,000 more, 500,000 in all, not 750,000")
    void cancelAfterRefundReturnsOnlyTheRemainder() throws Exception {
        Wallet w = newWallet("ACTIVE");
        short typeId = studentTypeId();
        UUID entitlementId = approvedEntitlement(w, typeId);
        UUID ticketId = monthPassNotYetTapped(w, OffsetDateTime.now(ZoneOffset.UTC).minusDays(1));
        approve(entitlementId, w.userId()).orElseThrow();
        Cookie session = loginAs(w);
        String token = UUID.randomUUID().toString();

        mvc.perform(MockMvcRequestBuilders.post("/api/v1/passenger-tickets/" + ticketId + "/cancel")
                        .cookie(session, new Cookie("XSRF-TOKEN", token)).header("X-XSRF-TOKEN", token).header("Idempotency-Key", "cancel-" + ticketId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        assertThat(storedBalance(w.transitAccountId())).isEqualTo(500_000L);
    }
}
