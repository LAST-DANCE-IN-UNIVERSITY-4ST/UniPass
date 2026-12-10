package vn.unipass.dto.response.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import vn.unipass.dto.response.dashboard.StaffAnalyticsResponse.TrendPoint;

@Schema(description = "Tap-in and tap-out trend for one stop in the dashboard period.")
public record StaffStopTapTrendResponse(
        int stopId,
        String stopCode,
        String stopName,
        @Schema(description = "HOUR or DAY.") String granularity,
        long tapInTotal,
        long tapOutTotal,
        List<TrendPoint> trend) {
}