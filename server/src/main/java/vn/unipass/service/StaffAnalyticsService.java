package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse;
import vn.unipass.dto.response.dashboard.StaffExceptionResponse;
import vn.unipass.dto.response.dashboard.StaffJourneyResponse;
import vn.unipass.dto.response.dashboard.StaffTapEventResponse;

/**
 * Tap analytics for staff of Transeco, Metro and the Fare Management Center (UNI-89 SPECS 4.11). Operator staff are locked to
 * their own mode; FMC staff see the whole network and may filter by mode. Every call takes the same filter: days, mode, routes,
 * one stop. A period is at most 90 days, ends no later than today (Vietnam time), and from after to is 400 INVALID_KEY.
 */
public interface StaffAnalyticsService {

    /** Key figures of the period and of the period before, trend, heat map, busiest stops, mode and route split, origin-destination pairs. */
    StaffAnalyticsResponse overview(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId);

    /** Rides of the period and filter, newest first, paged. {@code status} is COMPLETED, IN_PROGRESS, OVERDUE, INFERRED or OTHER. */
    PageResponse<StaffJourneyResponse> journeys(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId,
            String status, int page, int size);

    /** One ride with its fare in three numbers and its taps. 404 when the ride does not exist or is outside the staff member's mode. */
    StaffJourneyResponse.Detail journey(long rideId);

    /** Taps of the period and filter, newest first, paged. {@code types} are IN/OUT; {@code results} are ALLOW/DENIED. */
    PageResponse<StaffTapEventResponse> taps(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, List<Integer> stopIds,
            List<Integer> deviceIds, List<String> types, List<String> results, int page, int size);

    /** Refused taps, overdue rides, rides closed without tap-out and (whole network only) fraud alerts, newest first, at most 100. */
    List<StaffExceptionResponse> exceptions(LocalDate from, LocalDate to, String mode, List<Integer> routeIds, Integer stopId);
}
