package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.ticket.TicketShelfPrice;
import vn.unipass.entity.Passenger;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.TicketPriceService;

@Tag(name = "TicketProduct", description = "Thu (Collect): today's ticket prices for the signed-in passenger. The screen shows these numbers and does not compute a fare.")
@RestController
@RequestMapping("/ticket-products")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TicketProductController {

    TicketPriceService ticketPriceService;
    CurrentUserService currentUserService;
    PassengerRepository passengerRepository;

    @Operation(summary = "Ticket prices for me",
            description = "Standard price, priority price when the product allows it, and the price this passenger pays today. "
                    + "Requires TICKET:PURCHASE. Source: docs/database/06-ticket-sales.md §6; 04 §4.4, §4.5.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "One row per sellable time pass."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks TICKET:PURCHASE.")})
    @PreAuthorize("hasAuthority('TICKET:PURCHASE')")
    @GetMapping("/shelf")
    public ApiResponse<List<TicketShelfPrice>> shelf() {
        UUID userId = currentUserService.currentUserId();
        UUID passengerId = passengerRepository.findByUserAccountId(userId).map(Passenger::getPassengerId).orElse(null);
        return ApiResponse.success(ResponseMessage.LIST_TICKET_SHELF_SUCCESS, ticketPriceService.listShelf(passengerId));
    }
}
