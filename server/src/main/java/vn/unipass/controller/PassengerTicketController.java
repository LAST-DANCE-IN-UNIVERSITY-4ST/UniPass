package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.ticket.PassengerTicketResponse;
import vn.unipass.service.TicketOrderService;

@Tag(name = "PassengerTicket", description = "Thu (Collect): the logged-in passenger's own purchased tickets.")
@RestController
@RequestMapping("/passenger-tickets")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerTicketController {

    TicketOrderService ticketOrderService;

    @Operation(summary = "List my purchased tickets",
            description = "Returns the logged-in passenger's own tickets, newest purchasedAt first, paged. Any authenticated "
                    + "passenger may read their own history, the same 'mine' convention as GET /ticket-recommendations/mine and "
                    + "GET /transit-accounts/mine — no extra permission gate. Source: docs/database/06-ticket-sales.md §4.4; "
                    + "UNI-72 Q1.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "One page of tickets."))
    @GetMapping("/mine")
    public ApiResponse<PageResponse<PassengerTicketResponse>> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.LIST_PASSENGER_TICKETS_SUCCESS, ticketOrderService.listMyTickets(page, size));
    }

    @Operation(summary = "Cancel my own ticket and refund it",
            description = "Cancels a ticket the logged-in passenger owns and refunds what is still paid (PricePaidVnd minus RefundedVnd, the whole price unless a concession refund was already paid) to the wallet, in one "
                    + "transaction. Needs a non-blank Idempotency-Key header; a repeat with the same key returns the first result and "
                    + "does not refund twice. Only an ISSUED ticket (never activated) may be cancelled, and only one not yet past "
                    + "PENDING in revenue allocation. No permission gate, the same 'mine' convention as GET /passenger-tickets/mine. "
                    + "Source: docs/database/06-ticket-sales.md §4.2, §4.4; UNI-75 Q1, Q2, Q3, Q4.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The cancelled ticket, refunded."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Missing or too-long Idempotency-Key (IDEMPOTENCY_KEY_INVALID)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such ticket, or it is not the caller's own (PASSENGER_TICKET_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The ticket is not ISSUED (TICKET_NOT_CANCELLABLE), its allocation already started (TICKET_ALLOCATION_LOCKED), or the idempotency key clashes (IDEMPOTENCY_CONFLICT).")
    })
    @PostMapping("/{passengerTicketId}/cancel")
    public ApiResponse<PassengerTicketResponse> cancel(
            @Parameter(description = "Ticket to cancel.") @PathVariable UUID passengerTicketId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return ApiResponse.success(ResponseMessage.TICKET_CANCELLED_SUCCESS,
                ticketOrderService.cancelTicket(passengerTicketId, idempotencyKey).body());
    }
}
