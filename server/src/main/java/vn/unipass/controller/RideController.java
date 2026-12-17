package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import java.time.OffsetDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import vn.unipass.domain.ride.RideHistoryFilter;
import vn.unipass.enums.TransportMode;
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
            description = "Returns the logged-in passenger's own rides, newest boarding first, paged, optionally filtered by date range, mode and text (UNI-80 Q8). Any authenticated passenger may "
                    + "read their own history, the same 'mine' convention as GET /passenger-tickets/mine — no extra permission gate. "
                    + "Source: docs/database/07-afc-events-rides.md §4.3; UNI-75 Q7.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "One page of rides, empty when the account has none yet or none match the filter."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "from is after to, the text is shorter than 2 or longer than 100 characters, or mode is unknown (INVALID_KEY).")})
    @GetMapping("/mine")
    public ApiResponse<PageResponse<RideHistoryResponse>> mine(
            @Parameter(description = "Only rides boarded at or after this instant.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @Parameter(description = "Only rides boarded at or before this instant.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @Parameter(description = "METRO keeps metro rides; BUS keeps the other modes.")
            @RequestParam(required = false) TransportMode mode,
            @Parameter(description = "2 to 100 characters, matched without letter case against the route code, route name and both stop names.")
            @RequestParam(required = false) String q,
            @Parameter(description = "Only rides on this route (UNI-89).")
            @RequestParam(required = false) Integer routeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.LIST_RIDE_HISTORY_SUCCESS,
                rideHistoryService.listMine(new RideHistoryFilter(from, to, mode, q, routeId), page, size));
    }
}
