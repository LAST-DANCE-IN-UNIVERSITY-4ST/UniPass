package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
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
}
