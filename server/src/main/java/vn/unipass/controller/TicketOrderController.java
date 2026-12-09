package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.ticket.PayTicketOrderResponse;
import vn.unipass.dto.response.ticket.TicketOrderResponse;
import vn.unipass.service.TicketOrderService;

@Tag(name = "TicketOrder", description = "Thu (Collect): place a ticket order, pay it from the wallet, and receive the tickets.")
@RestController
@RequestMapping("/ticket-orders")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TicketOrderController {

    TicketOrderService ticketOrderService;

    @Operation(summary = "Place a ticket order",
            description = "Needs the TICKET:PURCHASE permission and an Idempotency-Key header of 1 to 70 characters. Fixes the price of every line at "
                    + "today's price and the caller's price class (PRIORITY for a rider with an approved priority entitlement, else STANDARD), "
                    + "and creates the order in AWAITING_PAYMENT. Send the same key again with the same lines to get the first order back; "
                    + "the same key with other lines is a conflict. 1 to 3 lines, one ticket each, each product at most once. "
                    + "Source: srs-06 UP-SALE-01, 02, 03, 05; docs/database/06-ticket-sales.md §4.2, §4.3, §6.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "The order, with the price of each line."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, or the Idempotency-Key is missing or longer than 70 characters (IDEMPOTENCY_KEY_INVALID)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks the TICKET:PURCHASE permission or does not own this transit account (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such transit account (WALLET_NOT_FOUND), product (TICKET_PRODUCT_NOT_FOUND) or price (TICKET_PRICE_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The key was used with other lines, or the first call is still running (IDEMPOTENCY_CONFLICT); the rider holds a FREE entitlement (ACTIVE_FREE_ENTITLEMENT_EXISTS); or the order has a month pass while a concession application is pending (ENTITLEMENT_REVIEW_PENDING)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The transit account is not ACTIVE (WALLET_NOT_ACTIVE), or the product is not sold yet (TICKET_PRODUCT_NOT_SELLABLE).")
    })
    @PreAuthorize("hasAuthority('TICKET:PURCHASE')")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ApiResponse<TicketOrderResponse> createOrder(
            @Parameter(in = ParameterIn.HEADER, name = "Idempotency-Key", required = true,
                    description = "A key you make up for this order, 1 to 70 characters. Send the same key to retry safely.")
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateTicketOrderRequest request) {
        IdempotentResult<TicketOrderResponse> result = ticketOrderService.createOrder(request, idempotencyKey);
        return ApiResponse.<TicketOrderResponse>builder()
                .code(result.responseCode())
                .message(ResponseMessage.CREATE_TICKET_ORDER_SUCCESS.getMessage())
                .data(result.body())
                .build();
    }

    @Operation(summary = "Pay an order from the wallet",
            description = "Needs the TICKET:PURCHASE permission and an Idempotency-Key header of 1 to 70 characters. Takes the order total from the wallet, "
                    + "marks the order PAID and then ISSUED, and issues the tickets, all in one transaction. Only WALLET is supported. "
                    + "Send the same key again to get the first result back without a second charge. A failed payment leaves nothing "
                    + "behind, so the same key may be sent again after topping up. Source: srs-06 UP-SALE-05; "
                    + "docs/database/06-ticket-sales.md §3, §4.5.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The order (ISSUED), the payment and the tickets."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "The method is not WALLET (PAYMENT_METHOD_NOT_SUPPORTED), or the Idempotency-Key is missing or too long (IDEMPOTENCY_KEY_INVALID)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks the TICKET:PURCHASE permission or is not the buyer of this order (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such order (TICKET_ORDER_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The order is not AWAITING_PAYMENT (TICKET_ORDER_NOT_PAYABLE), the key was used for another command or is still running (IDEMPOTENCY_CONFLICT), or the order has a month pass while a concession application is pending (ENTITLEMENT_REVIEW_PENDING)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The wallet balance is too low (INSUFFICIENT_BALANCE), or the account is not ACTIVE (WALLET_NOT_ACTIVE).")
    })
    @PreAuthorize("hasAuthority('TICKET:PURCHASE')")
    @PostMapping("/{ticketOrderId}/payments")
    public ApiResponse<PayTicketOrderResponse> payOrder(
            @Parameter(description = "Order to pay.") @PathVariable UUID ticketOrderId,
            @Parameter(in = ParameterIn.HEADER, name = "Idempotency-Key", required = true,
                    description = "A key you make up for this payment, 1 to 70 characters. Send the same key to retry safely.")
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody PayTicketOrderRequest request) {
        IdempotentResult<PayTicketOrderResponse> result = ticketOrderService.payOrder(ticketOrderId, request, idempotencyKey);
        return ApiResponse.success(ResponseMessage.PAY_TICKET_ORDER_SUCCESS, result.body());
    }
}
