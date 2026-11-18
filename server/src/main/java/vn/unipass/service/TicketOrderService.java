package vn.unipass.service;

import java.util.UUID;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.ticket.PayTicketOrderResponse;
import vn.unipass.dto.response.ticket.PassengerTicketResponse;
import vn.unipass.dto.response.ticket.TicketOrderResponse;

/**
 * Sells time passes: place an order with the price fixed at that moment, pay it from the wallet, and issue the tickets.
 * Both commands run behind an idempotency key, so a repeat returns the first result and does not charge twice.
 * Source: srs-06 UP-SALE-01, 02, 03, 05; docs/database/06-ticket-sales.md §4.2 to §4.5, §6.
 */
public interface TicketOrderService {

    /**
     * Places an order for the logged-in rider's own transit account at the price of that day, in AWAITING_PAYMENT.
     * Needs a non-blank Idempotency-Key; a repeat with the same key and lines returns the first order, the same key with other
     * lines is IDEMPOTENCY_CONFLICT. Not the owner is UNAUTHORIZED, no account WALLET_NOT_FOUND, an account that is not ACTIVE
     * WALLET_NOT_ACTIVE, an unknown product TICKET_PRODUCT_NOT_FOUND, a product that is not a time pass TICKET_PRODUCT_NOT_SELLABLE.
     * The service accepts any quantity of 1 or more; the limit of one ticket per line sits in the request (UNI-30 Q5).
     */
    IdempotentResult<TicketOrderResponse> createOrder(CreateTicketOrderRequest request, String idempotencyKey);

    /**
     * Pays the order from the wallet, marks it PAID and then ISSUED, and issues one ticket for each unit of each line, all in
     * one transaction (UNI-30 Q8). A short balance is INSUFFICIENT_BALANCE and leaves nothing behind. An order that is not
     * AWAITING_PAYMENT is TICKET_ORDER_NOT_PAYABLE; a method other than WALLET is PAYMENT_METHOD_NOT_SUPPORTED.
     */
    IdempotentResult<PayTicketOrderResponse> payOrder(UUID ticketOrderId, PayTicketOrderRequest request, String idempotencyKey);

    /** The logged-in rider's own purchased tickets, newest first, paged (UNI-72 Q1). */
    PageResponse<PassengerTicketResponse> listMyTickets(int page, int size);

    /**
     * Cancels the logged-in rider's own ticket and refunds what is still paid (PricePaidVnd minus RefundedVnd) to the wallet, in one transaction.
     * Needs a non-blank Idempotency-Key; a repeat with the same key returns the first result and does not refund twice.
     * Only a ticket in ISSUED status (never activated) may be cancelled, PASSENGER_TICKET_NOT_FOUND if it does not exist or
     * is not the caller's own, TICKET_NOT_CANCELLABLE if its status is other than ISSUED, TICKET_ALLOCATION_LOCKED if its
     * AllocationStatus is PROVISIONAL or FINALIZED (UNI-75 Q1, Q2, Q3).
     */
    IdempotentResult<PassengerTicketResponse> cancelTicket(UUID passengerTicketId, String idempotencyKey);
}
