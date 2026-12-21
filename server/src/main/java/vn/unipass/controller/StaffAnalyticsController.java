package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.RouteShare;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.StopCount;
import vn.unipass.dto.response.dashboard.StaffExceptionFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffExceptionResponse;
import vn.unipass.dto.response.dashboard.StaffRouteFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffStopTapFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffStopTapTrendResponse;
import vn.unipass.dto.response.dashboard.StaffJourneyResponse;
import vn.unipass.dto.response.dashboard.StaffTapEventResponse;
import vn.unipass.service.StaffAnalyticsService;

@Tag(name = "Dashboard", description = "Đo (Measure): staff tap analytics for /dashboard (UNI-89).")
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffAnalyticsController {

    private static final String SCOPE_NOTE = " Operator staff see only their own mode. Staff with network-wide access, including system administrators, may "
            + "filter by mode. A period is at most 90 days and ends no later than today in Vietnam time. Requires RIDE:READ or GATE:TAP.";

    StaffAnalyticsService staffAnalyticsService;

    @Operation(summary = "Staff tap analytics overview",
            description = "Key figures of the period and of the period before, traffic trend, weekday-by-hour heat map, busiest stops, mode and route split, "
                    + "and the most used origin-destination pairs. Rides are counted by ride, not as taps in minus taps out." + SCOPE_NOTE)
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The analytics of the period."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "from is after to (INVALID_KEY).")})
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/overview")
    public ApiResponse<StaffAnalyticsResponse> overview(
            @Parameter(description = "First day, default today.") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day, default today.") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "ALL, BUS or METRO; ignored for operator staff.") @RequestParam(required = false) String mode,
            @Parameter(description = "Only these routes.") @RequestParam(required = false) List<Integer> routeIds,
            @Parameter(description = "Only taps and rides at this stop.") @RequestParam(required = false) Integer stopId) {
        return ApiResponse.success(ResponseMessage.STAFF_ANALYTICS_OVERVIEW_SUCCESS, staffAnalyticsService.overview(from, to, mode, routeIds, stopId));
    }

    @Operation(summary = "Staff journey list",
            description = "Rides of the period and filter, newest first, paged. The passenger is shown masked. status is COMPLETED, IN_PROGRESS, OVERDUE, INFERRED or OTHER." + SCOPE_NOTE)
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "from is after to (INVALID_KEY)."))
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/journeys")
    public ApiResponse<PageResponse<StaffJourneyResponse>> journeys(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer stopId,
            @Parameter(description = "COMPLETED, IN_PROGRESS, OVERDUE, INFERRED or OTHER; omit for all.") @RequestParam(required = false) String status,
            @Parameter(description = "Entitlement or age bucket code (same as overview byPassengerGroup); limits to finished rides in that group.")
            @RequestParam(required = false) String passengerGroup,
            @Parameter(description = "Route code column filter; repeat for many.") @RequestParam(required = false) List<String> routeCode,
            @Parameter(description = "CoverageType column filter; repeat for many.") @RequestParam(required = false) List<String> coverageType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.STAFF_JOURNEYS_SUCCESS,
                staffAnalyticsService.journeys(from, to, mode, routeIds, stopId, status, passengerGroup, routeCode, coverageType, page, size));
    }

    @Operation(summary = "Staff journey route filter values",
            description = "Distinct route codes for the journey list column filter in the same scope as GET /dashboard/journeys." + SCOPE_NOTE)
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/journeys/filter-options")
    public ApiResponse<List<String>> journeyFilterOptions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer stopId,
            @RequestParam(required = false) String passengerGroup) {
        return ApiResponse.success(ResponseMessage.STAFF_JOURNEYS_SUCCESS,
                staffAnalyticsService.journeyRouteCodes(from, to, mode, routeIds, stopId, passengerGroup));
    }

    @Operation(summary = "Staff journey detail",
            description = "One ride with its fare in three numbers (held, released, recorded) and the taps that made it. The passenger is shown masked." + SCOPE_NOTE)
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "The ride does not exist or is outside the staff member's mode (RIDE_NOT_FOUND)."))
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/journeys/{rideId}")
    public ApiResponse<StaffJourneyResponse.Detail> journey(@PathVariable long rideId) {
        return ApiResponse.success(ResponseMessage.STAFF_JOURNEY_DETAIL_SUCCESS, staffAnalyticsService.journey(rideId));
    }

    @Operation(summary = "Staff tap list",
            description = "Taps of the period and filter, newest first, paged. types are IN/OUT; results are ALLOW/DENIED; optional stopIds and deviceIds."
                    + SCOPE_NOTE)
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "from is after to (INVALID_KEY)."))
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/tap-events")
    public ApiResponse<PageResponse<StaffTapEventResponse>> tapEvents(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @Parameter(description = "Only taps at these stops.") @RequestParam(required = false) List<Integer> stopIds,
            @Parameter(description = "Only taps on these AFC devices.") @RequestParam(required = false) List<Integer> deviceIds,
            @Parameter(description = "IN and/or OUT; omit for both.") @RequestParam(required = false) List<String> type,
            @Parameter(description = "ALLOW and/or DENIED; omit for both.") @RequestParam(required = false) List<String> result,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.STAFF_TAP_EVENTS_SUCCESS,
                staffAnalyticsService.taps(from, to, mode, routeIds, stopIds, deviceIds, type, result, page, size));
    }

    @Operation(summary = "Staff items to check",
            description = "Refused taps, rides open longer than the overdue limit, rides closed without a tap-out and, for the whole network only, fraud alerts. "
                    + "Paged with multi-select column filters (kind, routeCode, stopName, detail), optional occurredFrom/occurredTo (Vietnam date "
                    + "range within the dashboard period), legacy businessDate list, and sort. Read only." + SCOPE_NOTE)
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "from is after to (INVALID_KEY)."))
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/exceptions")
    public ApiResponse<PageResponse<StaffExceptionResponse>> exceptions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer stopId,
            @Parameter(description = "TAP_DENIED, RIDE_OVERDUE, RIDE_EXIT_INFERRED, FRAUD_ALERT; repeat for many.") @RequestParam(required = false) List<String> kind,
            @Parameter(description = "Route code; use __EMPTY__ for null.") @RequestParam(required = false) List<String> routeCode,
            @Parameter(description = "Stop name; use __EMPTY__ for null.") @RequestParam(required = false) List<String> stopName,
            @Parameter(description = "Detail text; use __EMPTY__ for null.") @RequestParam(required = false) List<String> detail,
            @Parameter(description = "Occurred date yyyy-MM-dd (Vietnam); repeat for many. Prefer occurredFrom/occurredTo.") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) List<LocalDate> businessDate,
            @Parameter(description = "Narrow exceptions to occurredAt dates on or after this day (Vietnam), within the dashboard from/to.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate occurredFrom,
            @Parameter(description = "Narrow exceptions to occurredAt dates on or before this day (Vietnam), within the dashboard from/to.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate occurredTo,
            @Parameter(description = "kind, occurredAt, routeCode, stopName or detail.") @RequestParam(required = false) String sortBy,
            @Parameter(description = "asc or desc; default desc.") @RequestParam(required = false) String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.STAFF_EXCEPTIONS_SUCCESS,
                staffAnalyticsService.exceptions(from, to, mode, routeIds, stopId, kind, routeCode, stopName, detail, businessDate, occurredFrom, occurredTo,
                        sortBy, sortDir, page, size));
    }

    @Operation(summary = "Staff exception counts by kind",
            description = "Counts for TAP_DENIED, RIDE_OVERDUE, RIDE_EXIT_INFERRED and FRAUD_ALERT, including zeros. "
                    + "Uses the exception table filters except kind, sorting and pagination." + SCOPE_NOTE)
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/exceptions/summary")
    public ApiResponse<Map<String, Long>> exceptionSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer stopId,
            @RequestParam(required = false) List<String> routeCode,
            @RequestParam(required = false) List<String> stopName,
            @RequestParam(required = false) List<String> detail,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) List<LocalDate> businessDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate occurredFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate occurredTo) {
        return ApiResponse.success(ResponseMessage.STAFF_EXCEPTIONS_SUCCESS,
                staffAnalyticsService.exceptionSummary(from, to, mode, routeIds, stopId, routeCode, stopName, detail, businessDate, occurredFrom, occurredTo));
    }

    @Operation(summary = "Staff exception column filter values",
            description = "Distinct route codes, stop names, details and business dates for multi-select column filters on GET /dashboard/exceptions." + SCOPE_NOTE)
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/exceptions/filter-options")
    public ApiResponse<StaffExceptionFilterOptionsResponse> exceptionFilterOptions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer stopId) {
        return ApiResponse.success(ResponseMessage.STAFF_EXCEPTIONS_SUCCESS, staffAnalyticsService.exceptionFilterOptions(from, to, mode, routeIds, stopId));
    }

    @Operation(summary = "Staff route statistics",
            description = "Completed and inferred rides and fares per route, paged with column filters and sort." + SCOPE_NOTE)
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/routes")
    public ApiResponse<PageResponse<RouteShare>> routes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer stopId,
            @RequestParam(required = false) List<String> modeCode,
            @RequestParam(required = false) List<String> routeCode,
            @RequestParam(required = false) List<String> routeName,
            @Parameter(description = "tblRide.BusinessDate yyyy-MM-dd; repeat for many (column filter).")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) List<LocalDate> businessDate,
            @Parameter(description = "Narrow rides to BusinessDate on or after this day, within the dashboard from/to.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate businessDateFrom,
            @Parameter(description = "Narrow rides to BusinessDate on or before this day, within the dashboard from/to.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate businessDateTo,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.STAFF_ROUTES_SUCCESS,
                staffAnalyticsService.routes(from, to, mode, routeIds, stopId, modeCode, routeCode, routeName, businessDate, businessDateFrom,
                        businessDateTo, sortBy, sortDir, page, size));
    }

    @Operation(summary = "Staff route column filter values", description = "Distinct mode, route code and route name for GET /dashboard/routes." + SCOPE_NOTE)
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/routes/filter-options")
    public ApiResponse<StaffRouteFilterOptionsResponse> routeFilterOptions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer stopId) {
        return ApiResponse.success(ResponseMessage.STAFF_ROUTES_SUCCESS, staffAnalyticsService.routeFilterOptions(from, to, mode, routeIds, stopId));
    }

    @Operation(summary = "Top busiest stops",
            description = "Accepted taps IN and OUT combined, busiest first." + SCOPE_NOTE)
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/stops/top")
    public ApiResponse<List<StopCount>> topStops(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer stopId,
            @RequestParam(defaultValue = "10") int limit) {
        return ApiResponse.success(ResponseMessage.STAFF_STOPS_SUCCESS, staffAnalyticsService.topBusiestStops(from, to, mode, routeIds, stopId, limit));
    }

    @Operation(summary = "Tap trend at one stop", description = "Tap-in and tap-out over time for the stop detail modal." + SCOPE_NOTE)
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/stops/{stopId}/tap-trend")
    public ApiResponse<StaffStopTapTrendResponse> stopTapTrend(
            @PathVariable int stopId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer dashboardStopId,
            @RequestParam(required = false) List<String> type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) List<LocalDate> businessDate) {
        return ApiResponse.success(ResponseMessage.STAFF_STOP_TAP_TREND_SUCCESS,
                staffAnalyticsService.stopTapTrend(from, to, mode, routeIds, dashboardStopId, stopId, type, businessDate));
    }

    @Operation(summary = "Stop tap trend filter values", description = "Tap types and business dates for the stop detail modal." + SCOPE_NOTE)
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/stops/{stopId}/tap-trend/filter-options")
    public ApiResponse<StaffStopTapFilterOptionsResponse> stopTapFilterOptions(
            @PathVariable int stopId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode,
            @RequestParam(required = false) List<Integer> routeIds,
            @RequestParam(required = false) Integer dashboardStopId) {
        return ApiResponse.success(ResponseMessage.STAFF_STOP_TAP_TREND_SUCCESS,
                staffAnalyticsService.stopTapFilterOptions(from, to, mode, routeIds, dashboardStopId, stopId));
    }
}
