package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import vn.unipass.exception.ErrorCode;

/**
 * UNI-75 TEST.md T1 to T6: cancelling an ISSUED ticket refunds it in full, on a real PostgreSQL. The ticket fixture is
 * inserted directly (same shortcut {@code insertPayment}/{@code setBalance} already take in this file) instead of
 * going through {@code TicketOrderService.createOrder}, which needs module Đo's EntitlementService and hits the
 * pre-existing {@code NoUniqueBeanDefinitionException} in the ticket-sales test context (confirmed pre-UNI-72 with
 * a worktree, UNI-72 SESSION.md) — unrelated to this feature, and this fixture only needs a plausible ISSUED row.
 */
class TicketCancelScenarioTest extends WalletScenarioSupport {

    private static final String API = "/api/v1/passenger-tickets";

    private int ticketProductId(String productCode) {
        return admin().queryForObject("select TicketProductId from tblTicketProduct where ProductCode = ?", Integer.class, productCode);
    }

    // Inserts tblTicketOrder, one line and the passenger ticket directly, PricePaidVnd = priceVnd. Returns the ticket id.
    private UUID issueTicket(Wallet w, String status, String allocationStatus, long priceVnd) {
        UUID orderId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        // OrderNo/TicketNo are varchar(30); a short counter keeps each call unique within one test run.
        String suffix = Long.toString(System.nanoTime(), 36);
        admin().update(
                "insert into tblTicketOrder (TicketOrderId, OrderNo, Channel, BuyerTransitAccountId, HolderPassengerId, Status, "
                        + "CurrencyCode, SubtotalVnd, DiscountVnd, TotalAmountVnd, PaidAmountVnd, PlacedAt, PaidAt, IssuedAt, IdempotencyKey, "
                        + "CreatedBy, UpdatedBy) values (?, ?, 'WEB', ?, ?, 'ISSUED', 'VND', ?, 0, ?, ?, now(), now(), now(), ?, ?, ?)",
                orderId, "TO-" + suffix, w.transitAccountId(), w.passengerId(), priceVnd, priceVnd, priceVnd,
                "seed-" + orderId, w.userId(), w.userId());
        long lineId = admin().queryForObject(
                "insert into tblTicketOrderLine (TicketOrderId, LineNo, TicketProductId, RiderClassApplied, Quantity, UnitPriceVnd, "
                        + "LineAmountVnd, CreatedBy, UpdatedBy) values (?, 1, ?, 'STANDARD', 1, ?, ?, ?, ?) returning TicketOrderLineId",
                Long.class, orderId, ticketProductId("MULTI_DAY"), priceVnd, priceVnd, w.userId(), w.userId());
        admin().update(
                "insert into tblPassengerTicket (PassengerTicketId, TicketNo, TicketOrderLineId, TicketProductId, TransitAccountId, "
                        + "PassengerId, RiderClassApplied, PricePaidVnd, Status, PurchasedAt, AllocationStatus, CreatedBy, UpdatedBy) "
                        + "values (?, ?, ?, ?, ?, ?, 'STANDARD', ?, ?, now(), ?, ?, ?)",
                ticketId, "TK-" + suffix, lineId, ticketProductId("MULTI_DAY"), w.transitAccountId(), w.passengerId(), priceVnd,
                status, allocationStatus, w.userId(), w.userId());
        return ticketId;
    }

    private ResultActions cancel(Cookie session, UUID passengerTicketId, String idempotencyKey) throws Exception {
        String token = UUID.randomUUID().toString();
        var request = MockMvcRequestBuilders.post(API + "/" + passengerTicketId + "/cancel")
                .contentType(MediaType.APPLICATION_JSON)
                .cookie(new Cookie("XSRF-TOKEN", token))
                .header("X-XSRF-TOKEN", token);
        if (idempotencyKey != null) {
            request.header("Idempotency-Key", idempotencyKey);
        }
        return mvc.perform(session == null ? request : request.cookie(session));
    }

    @Test
    @DisplayName("UNI-75 T1 cancelling an ISSUED, unallocated ticket refunds PricePaidVnd in full: CANCELLED, one REFUND ledger line (Q1, Q2)")
    void t1_cancelRefundsInFull() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Cookie session = loginAs(w);
        UUID ticketId = issueTicket(w, "ISSUED", "NOT_REQUIRED", 50000);

        var response = cancel(session, ticketId, "cancel-1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        assertThat(body(response).at("/data/passengerTicketId").asText()).isEqualTo(ticketId.toString());
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(50000L);
        List<Map<String, Object>> lines = ledgerRows(w.transitAccountId());
        assertThat(lines).hasSize(1);
        assertThat(lines.get(0)).containsEntry("entrytype", "REFUND").containsEntry("direction", "CR").containsEntry("amountvnd", 50000L);
        List<Map<String, Object>> payments = paymentRows(w.transitAccountId());
        assertThat(payments).hasSize(1);
        assertThat(payments.get(0)).containsEntry("purpose", "REFUND").containsEntry("direction", "OUT").containsEntry("amountvnd", 50000L);
        assertThat(admin().queryForObject("select Status from tblPassengerTicket where PassengerTicketId = ?", String.class, ticketId))
                .isEqualTo("CANCELLED");
    }

    @Test
    @DisplayName("UNI-75 T2 an ACTIVE (already used) ticket cannot be cancelled: 409 TICKET_NOT_CANCELLABLE, nothing refunded (Q2)")
    void t2_activeTicketNotCancellable() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Cookie session = loginAs(w);
        UUID ticketId = issueTicket(w, "ACTIVE", "NOT_REQUIRED", 50000);

        cancel(session, ticketId, "cancel-2")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.TICKET_NOT_CANCELLABLE.getMessage()));

        assertThat(storedBalance(w.transitAccountId())).isNull();
        assertThat(admin().queryForObject("select Status from tblPassengerTicket where PassengerTicketId = ?", String.class, ticketId))
                .isEqualTo("ACTIVE");
    }

    @Test
    @DisplayName("UNI-75 T3 a ticket already FINALIZED in allocation cannot be cancelled: 409 TICKET_ALLOCATION_LOCKED (Q3)")
    void t3_allocationLockedTicketNotCancellable() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Cookie session = loginAs(w);
        UUID ticketId = issueTicket(w, "ISSUED", "FINALIZED", 50000);

        cancel(session, ticketId, "cancel-3")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.TICKET_ALLOCATION_LOCKED.getMessage()));

        assertThat(storedBalance(w.transitAccountId())).isNull();
    }

    @Test
    @DisplayName("UNI-75 T4 a ticket that is not the caller's own: 404 PASSENGER_TICKET_NOT_FOUND, not leaked as someone else's (Q4)")
    void t4_notOwnTicketNotFound() throws Exception {
        Wallet owner = newWallet("ACTIVE");
        Wallet other = newWallet("ACTIVE");
        UUID ticketId = issueTicket(owner, "ISSUED", "NOT_REQUIRED", 50000);

        cancel(loginAs(other), ticketId, "cancel-4")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(ErrorCode.PASSENGER_TICKET_NOT_FOUND.getMessage()));

        assertThat(admin().queryForObject("select Status from tblPassengerTicket where PassengerTicketId = ?", String.class, ticketId))
                .isEqualTo("ISSUED");
    }

    @Test
    @DisplayName("UNI-75 T5 cancelling twice with the same Idempotency-Key replays the first result, refunding once, not twice (Q1)")
    void t5_sameKeyReplaysInsteadOfDoubleRefunding() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Cookie session = loginAs(w);
        UUID ticketId = issueTicket(w, "ISSUED", "NOT_REQUIRED", 50000);

        var first = cancel(session, ticketId, "same-cancel-key").andExpect(status().isOk());
        var second = cancel(session, ticketId, "same-cancel-key").andExpect(status().isOk());

        assertThat(body(first)).isEqualTo(body(second));
        assertThat(ledgerRows(w.transitAccountId())).hasSize(1);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(50000L);
    }

    @Test
    @DisplayName("UNI-75 T6 cancelling again with a different key after the ticket is already CANCELLED: 409, no second refund (Q1, Q2)")
    void t6_secondCancelWithDifferentKeyRefused() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Cookie session = loginAs(w);
        UUID ticketId = issueTicket(w, "ISSUED", "NOT_REQUIRED", 50000);

        cancel(session, ticketId, "first-key").andExpect(status().isOk());
        cancel(session, ticketId, "second-key")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ErrorCode.TICKET_NOT_CANCELLABLE.getMessage()));

        assertThat(ledgerRows(w.transitAccountId())).hasSize(1);
        assertThat(storedBalance(w.transitAccountId())).isEqualTo(50000L);
    }

    @Test
    @DisplayName("UNI-80 T29 my tickets list returns the 3 tickets of the wallet with their statuses, and none of another wallet's")
    void t29_myTicketsListsOwnTicketsWithStatuses() throws Exception {
        Wallet w = newWallet("ACTIVE");
        Wallet other = newWallet("ACTIVE");
        Cookie session = loginAs(w);
        issueTicket(w, "ISSUED", "NOT_REQUIRED", 50000);
        issueTicket(w, "ACTIVE", "NOT_REQUIRED", 50000);
        issueTicket(w, "EXPIRED", "NOT_REQUIRED", 50000);
        issueTicket(other, "ISSUED", "NOT_REQUIRED", 50000);

        mvc.perform(MockMvcRequestBuilders.get(API + "/mine?page=0&size=100").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.items.length()").value(3))
                .andExpect(jsonPath("$.data.items[?(@.status == 'ISSUED')]").value(org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.data.items[?(@.status == 'ACTIVE')]").value(org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.data.items[?(@.status == 'EXPIRED')]").value(org.hamcrest.Matchers.hasSize(1)));
    }

    @Test
    @DisplayName("UNI-80 T29 a wallet with no ticket answers an empty page, not null")
    void t29_noTicketsIsAnEmptyPage() throws Exception {
        Wallet w = newWallet("ACTIVE");

        mvc.perform(MockMvcRequestBuilders.get(API + "/mine").cookie(loginAs(w)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }
}
