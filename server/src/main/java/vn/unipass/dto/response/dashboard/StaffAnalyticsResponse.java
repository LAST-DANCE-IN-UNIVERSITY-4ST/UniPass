package vn.unipass.dto.response.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * The staff tap analytics page: key figures of the period and of the period before, the traffic trend, a weekday-by-hour
 * heat map, the busiest stops, the split by mode and route, and the most used origin-destination pairs (UNI-89 SPECS 4.11).
 * Counts are integers and fares are integers in VND; the screen only compares and displays them.
 */
@Schema(description = "Staff tap analytics: key figures, trend, heat map, busiest stops, mode and route split, origin-destination pairs.")
public record StaffAnalyticsResponse(
        @Schema(description = "ALL, BUS or METRO: what the staff member may see.") String scopeCode,
        @Schema(description = "Readable scope, e.g. 'Toàn mạng (bus + metro)'.") String scopeLabel,
        @Schema(description = "True for staff with network-wide access. Operator staff are locked to their own mode.") boolean modeFilterAllowed,
        @Schema(description = "First day of the period (Vietnam business date).") LocalDate from,
        @Schema(description = "Last day of the period, included.") LocalDate to,
        @Schema(description = "First day of the previous period of the same length.") LocalDate previousFrom,
        @Schema(description = "Last day of the previous period.") LocalDate previousTo,
        @Schema(description = "HOUR for a one-day period, otherwise DAY.") String granularity,
        @Schema(description = "Time zone of every day and hour in this response.", example = "Asia/Ho_Chi_Minh") String timeZone,
        @Schema(description = "When this answer was computed.") OffsetDateTime generatedAt,
        @Schema(description = "Rides open for longer than this many hours count as overdue (configuration unipass.ride.max-open-hours).") int overdueAfterHours,
        @Schema(description = "Maximum minutes from alighting to the next boarding for a bus–metro transfer, inclusive.") int intermodalWindowMinutes,
        Totals totals,
        Totals previous,
        List<TrendPoint> trend,
        @Schema(description = "Recorded fare per bucket and mode on completed and inferred rides, VND integers.")
        List<FareTrendPoint> fareTrend,
        List<HeatCell> heatmap,
        List<StopCount> topStopsIn,
        List<StopCount> topStopsOut,
        List<ModeShare> byMode,
        @Schema(description = "Finished rides grouped by approved entitlement on the business date, else pay-as-you-go or pass type.")
        List<PassengerGroupShare> byPassengerGroup,
        List<RouteShare> topRoutes,
        List<PairCount> topPairs) {

    /** Figures of one period. Rides are counted by ride, never as taps in minus taps out. */
    public record Totals(
            @Schema(description = "Accepted taps at boarding.") long tapIn,
            @Schema(description = "Accepted taps at alighting.") long tapOut,
            @Schema(description = "Taps the system refused.") long tapDenied,
            @Schema(description = "Rides with a recorded tap-out (COMPLETED).") long ridesCompleted,
            @Schema(description = "Completed rides following a completed ride of the other mode by the same passenger within the transfer window. Filters apply to the second ride. Zero for single-mode operators.") long intermodalRides,
            @Schema(description = "Rides still open and not yet overdue.") long ridesInProgress,
            @Schema(description = "Rides open for longer than the overdue limit.") long ridesOverdue,
            @Schema(description = "Rides closed by the system without a tap-out (EXIT_INFERRED).") long ridesInferred,
            @Schema(description = "ridesCompleted + ridesOverdue + ridesInferred: the rides that can already be judged. In-progress rides are left out.") long eligibleRides,
            @Schema(description = "Fares recorded on the finished rides (COMPLETED and EXIT_INFERRED), in VND. Not net revenue.") long totalFareVnd) {
    }

    /** Accepted taps in one hour (HOUR) or one day (DAY). */
    public record TrendPoint(
            @Schema(description = "yyyy-MM-dd, or yyyy-MM-dd'T'HH when the granularity is HOUR.") String bucket,
            long tapIn,
            long tapOut) {
    }

    /** Recorded fare on finished rides in one bucket for one mode (COMPLETED and EXIT_INFERRED). */
    public record FareTrendPoint(
            @Schema(description = "yyyy-MM-dd, or yyyy-MM-dd'T'HH when the granularity is HOUR.") String bucket,
            String modeCode,
            String modeName,
            long fareVnd) {
    }

    /** Accepted taps on one weekday (1 = Monday to 7 = Sunday) at one hour (0 to 23). Only cells with taps are sent. */
    public record HeatCell(int weekday, int hour, long taps) {
    }

    /** Accepted taps at one stop. */
    public record StopCount(int stopId, String stopCode, String stopName, long taps) {
    }

    /** Rides and fares of one mode. */
    public record ModeShare(String modeCode, String modeName, long rides, long fareVnd) {
    }

    /** Finished rides per passenger category ({@code EntitlementCode} or age-derived FREE_ELDERLY, else REGULAR). */
    public record PassengerGroupShare(
            @Schema(description = "EntitlementCode from tblEntitlementType, FREE_ELDERLY from DateOfBirth, or REGULAR.")
            String groupCode,
            @Schema(description = "Vietnamese label from seed or computed fallback.") String groupName,
            long rides) {
    }

    /** Rides and fares of one route. */
    public record RouteShare(int routeId, String routeCode, String routeName, String modeCode, long rides, long fareVnd) {
    }

    /** Completed rides between one origin and one destination stop. */
    public record PairCount(String originName, String destinationName, long rides) {
    }
}
