package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.dashboard.StaffTapDashboardResponse;
import vn.unipass.service.StaffTapDashboardService;

@Tag(name = "Dashboard", description = "Đo (Measure): staff tap-in / tap-out overview for /dashboard.")
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffDashboardController {

    StaffTapDashboardService staffTapDashboardService;

    @Operation(
            summary = "Staff tap & ride stats",
            description = "Today KPIs, daily series, top routes, hourly taps, mode split. "
                    + "Requires RIDE:READ or GATE:TAP.")
    @PreAuthorize("hasAnyAuthority('RIDE:READ', 'GATE:TAP')")
    @GetMapping("/tap-stats")
    public ApiResponse<StaffTapDashboardResponse> tapStats(
            @RequestParam(defaultValue = "14") int days) {
        return ApiResponse.success(
                ResponseMessage.STAFF_TAP_DASHBOARD_SUCCESS,
                staffTapDashboardService.load(days));
    }
}
