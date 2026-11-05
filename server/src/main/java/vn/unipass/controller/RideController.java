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
import vn.unipass.dto.response.ride.RideHistoryResponse;
import vn.unipass.service.RideHistoryService;

@Tag(name = "Ride", description = "Đo (Measure): the logged-in passenger's own ride history.")
@RestController
@RequestMapping("/rides")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RideController {

    RideHistoryService rideHistoryService;

    @Operation(summary = "List my ride history",
            description = "Returns the logged-in passenger's own rides, newest boarding first, paged. Any authenticated passenger may "
                    + "read their own history, the same 'mine' convention as GET /passenger-tickets/mine — no extra permission gate. "
                    + "Source: docs/database/07-afc-events-rides.md §4.3; UNI-75 Q7.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "One page of rides, empty when the account has none yet."))
    @GetMapping("/mine")
    public ApiResponse<PageResponse<RideHistoryResponse>> mine(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.LIST_RIDE_HISTORY_SUCCESS, rideHistoryService.listMine(page, size));
    }
}
