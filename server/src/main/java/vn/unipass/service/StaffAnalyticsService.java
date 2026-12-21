package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.RouteShare;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.StopCount;
import vn.unipass.dto.response.dashboard.StaffExceptionFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffExceptionResponse;
import vn.unipass.dto.response.dashboard.StaffJourneyResponse;
import vn.unipass.dto.response.dashboard.StaffRouteFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffStopTapFilterOptionsResponse;
import vn.unipass.dto.response.dashboard.StaffStopTapTrendResponse;
import vn.unipass.dto.response.dashboard.StaffTapEventResponse;

/**
 * Tap analytics for staff (UNI-89 SPECS 4.11, docs/database/01-iam-rbac.md §7). Operator staff are locked to their own mode.
 * Staff with network-wide access can filter by mode. Every call takes the same filter: days, mode, routes,
 * one stop. A period is at most 90 days, ends no later than today (Vietnam time), and from after to is 400 INVALID_KEY.
 */
public interface StaffAnalyticsService {

    /** Key figures of the period and of the period before, trend, heat map, busiest stops, mode and route split, origin-destination pairs. */
    StaffAnalyticsResponse overview(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId);

    /** Rides of the period and filter, newest first, paged. {@code status} is COMPLETED, IN_PROGRESS, OVERDUE, INFERRED or OTHER. */
    PageResponse<StaffJourneyResponse> journeys(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId,
            String status, String passengerGroup, List<String> routeCodes, List<String> coverageTypes, int page, int size);

    /** Distinct route codes for journey list column filters in the same scope as GET /dashboard/journeys. */
    List<String> journeyRouteCodes(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId, String passengerGroup);

    /** One ride with its fare in three numbers and its taps. 404 when the ride does not exist or is outside the staff member's mode. */
    StaffJourneyResponse.Detail journey(long rideId);

    /** Taps of the period and filter, newest first, paged. {@code types} are IN/OUT; {@code results} are ALLOW/DENIED. */
    PageResponse<StaffTapEventResponse> taps(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, List<Integer> stopIds,
            List<Integer> deviceIds, List<String> types, List<String> results, int page, int size);

    /** Refused taps, overdue rides, rides closed without tap-out and (whole network only) fraud alerts; paged with column filters and sort. */
    PageResponse<StaffExceptionResponse> exceptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId,
            List<String> kinds, List<String> routeCodes, List<String> stopNames, List<String> details, List<LocalDate> businessDates,
            LocalDate occurredFrom, LocalDate occurredTo, String sortBy, String sortDir, int page, int size);

    /** Counts for all four chart categories, independent of the table's selected kinds, sort and page. */
    Map<String, Long> exceptionSummary(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId,
            List<String> routeCodes, List<String> stopNames, List<String> details, List<LocalDate> businessDates,
            LocalDate occurredFrom, LocalDate occurredTo);

    /** Distinct values for multi-select column filters on the exceptions table, within the dashboard filter only. */
    StaffExceptionFilterOptionsResponse exceptionFilterOptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId);

    /** Finished rides and fares per route, paged with column filters and sort. */
    PageResponse<RouteShare> routes(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId, List<String> modeCodes,
            List<String> routeCodes, List<String> routeNames, List<LocalDate> businessDates, LocalDate businessDateFrom, LocalDate businessDateTo,
            String sortBy, String sortDir, int page, int size);

    StaffRouteFilterOptionsResponse routeFilterOptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId);

    /** Busiest stops by accepted taps (IN + OUT) in the period. */
    List<StopCount> topBusiestStops(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId, int limit);

    StaffStopTapTrendResponse stopTapTrend(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer dashboardStopId, int stopId,
            List<String> tapTypes, List<LocalDate> businessDates);

    StaffStopTapFilterOptionsResponse stopTapFilterOptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer dashboardStopId,
            int stopId);
}
