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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.timetable.MetroLineResponse;
import vn.unipass.dto.response.timetable.MetroStationTimetableResponse;
import vn.unipass.service.MetroTimetableService;

/**
 * Published Hanoi Metro station boards. Display and trip suggestion only; the fare formula does not read these rows.
 * Source: docs/database/02-organization-network.md §7, 2026-11-11.
 */
@RestController
@RequestMapping("/metro-timetables")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Tag(name = "MetroTimetable", description = "Đo (Measure): published Hanoi Metro station departure times")
public class MetroTimetableController {

    MetroTimetableService metroTimetableService;

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "List published metro lines",
            description = "Returns the lines and stations copied from metrohanoi.vn. Departures are loaded per station.")
    public ResponseEntity<ApiResponse<List<MetroLineResponse>>> listLines() {
        return ResponseEntity.ok(ApiResponse.<List<MetroLineResponse>>builder()
                .code(200)
                .message(ResponseMessage.LIST_METRO_TIMETABLES_SUCCESS.getMessage())
                .data(metroTimetableService.listLines())
                .build());
    }

    @GetMapping("/{lineCode:.+}/stations/{slug}")
    @SecurityRequirements
    @Operation(summary = "Published trains at one station",
            description = "dayType is weekday or weekend. Direction outbound and inbound are the two ends of the line.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The station board."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "dayType is not weekday or weekend (METRO_DAY_TYPE_INVALID)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No snapshot for this line and station (METRO_TIMETABLE_NOT_FOUND).")
    })
    public ResponseEntity<ApiResponse<MetroStationTimetableResponse>> getStation(
            @PathVariable("lineCode") String lineCode,
            @PathVariable String slug,
            @RequestParam(required = false) String dayType) {
        return ResponseEntity.ok(ApiResponse.<MetroStationTimetableResponse>builder()
                .code(200)
                .message(ResponseMessage.METRO_STATION_TIMETABLE_SUCCESS.getMessage())
                .data(metroTimetableService.getStation(lineCode, slug, dayType))
                .build());
    }
}
