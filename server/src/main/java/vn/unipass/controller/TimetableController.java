package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.timetable.TimetableDetailResponse;
import vn.unipass.dto.response.timetable.TimetableRouteResponse;
import vn.unipass.service.TimetableService;

/**
 * Published terminal departure boards. Display and trip suggestion only; the fare formula does not read these rows.
 * Source: docs/database/02-organization-network.md §7, 2026-11-11.
 */
@RestController
@RequestMapping("/timetables")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "Timetable", description = "Đo (Measure): published bus terminal departure times for trip suggestion")
public class TimetableController {

    TimetableService timetableService;

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "List published terminal timetables",
            description = "Returns the operating window of each route in the latest stored Transerco notice. "
                    + "Times are departures from the two terminals, not arrivals at intermediate stops.")
    public ResponseEntity<ApiResponse<List<TimetableRouteResponse>>> listPublishedTimetables() {
        return ResponseEntity.ok(ApiResponse.<List<TimetableRouteResponse>>builder()
                .code(200)
                .message(ResponseMessage.LIST_TIMETABLES_SUCCESS.getMessage())
                .data(timetableService.listPublishedTimetables())
                .build());
    }

    @GetMapping("/{routeCode}")
    @SecurityRequirements
    @Operation(summary = "Published departures of one route",
            description = "Returns every terminal departure of the route. Direction A is the first terminal, B the other.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The route timetable."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No published timetable for this route code (TIMETABLE_NOT_FOUND).")
    })
    public ResponseEntity<ApiResponse<TimetableDetailResponse>> getPublishedTimetable(@PathVariable String routeCode) {
        return ResponseEntity.ok(ApiResponse.<TimetableDetailResponse>builder()
                .code(200)
                .message(ResponseMessage.TIMETABLE_DETAIL_SUCCESS.getMessage())
                .data(timetableService.getPublishedTimetable(routeCode))
                .build());
    }
}
