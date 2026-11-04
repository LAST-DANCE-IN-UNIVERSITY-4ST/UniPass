package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.ticket.TicketRecommendationResponse;
import vn.unipass.service.TicketRecommendationService;

@Tag(name = "TicketRecommendation", description = "Thu (Collect): the logged-in passenger's ticket-saving suggestion (UNI-37, UNI-38).")
@RestController
@RequestMapping("/ticket-recommendations")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TicketRecommendationController {

    TicketRecommendationService ticketRecommendationService;

    @Operation(summary = "Get my ticket recommendation",
            description = "Returns the newest ACTIVE, not-yet-expired recommendation of the logged-in passenger's account, or null "
                    + "when there is none. Read only; never writes a balance, ledger, price or recommendation row. Source: "
                    + "docs/database/10-ai.md §4.2, UNI-37 SPECS.md, UNI-38 Q2.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "The recommendation, or null data when there is none."))
    @GetMapping("/mine")
    public ApiResponse<TicketRecommendationResponse> mine() {
        return ApiResponse.success(ResponseMessage.GET_TICKET_RECOMMENDATION_SUCCESS,
                ticketRecommendationService.findActiveForMyAccount().orElse(null));
    }
}
