package vn.unipass.dto.response.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

/** Staff tap/ride overview for /dashboard. Source: docs/database/07-afc-events-rides.md. */
@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffTapDashboardResponse {

    @Schema(description = "Business date used for 'today' KPIs (Asia/Ho_Chi_Minh).")
    LocalDate asOfDate;

    @Schema(description = "Number of trailing days in the daily series.")
    int days;

    @Schema(description = "ALL = whole network; BUS / METRO = scoped to the staff organization mode.")
    String scopeCode;

    @Schema(description = "Human label for the scope, e.g. Xe buýt (TRANSERCO).")
    String scopeLabel;

    @Schema(description = "Staff organization code when scoped, else null.")
    String organizationCode;

    TodayKpi today;
    List<DailyPoint> daily;
    List<RoutePoint> topRoutes;
    List<HourPoint> hourly;
    List<ModePoint> byMode;
    Highlights highlights;

    @Getter
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
    public static class TodayKpi {
        long tapIn;
        long tapOut;
        long tapDenied;
        long ridesOpen;
        long ridesCompleted;
        long ridesTotal;
    }

    @Getter
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
    public static class DailyPoint {
        LocalDate date;
        long tapIn;
        long tapOut;
        long rides;
    }

    @Getter
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
    public static class RoutePoint {
        int routeId;
        String routeCode;
        String routeName;
        long rideCount;
    }

    @Getter
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
    public static class HourPoint {
        int hour;
        long tapCount;
    }

    @Getter
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
    public static class ModePoint {
        String modeCode;
        String modeName;
        long rideCount;
    }

    @Getter
    @Builder
    @FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
    public static class Highlights {
        LocalDate busiestDay;
        long busiestDayRides;
        String busiestRouteCode;
        String busiestRouteName;
        long busiestRouteRides;
        Integer peakHour;
        long peakHourTaps;
    }
}
