package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.format.annotation.DateTimeFormat;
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
@PreAuthorize("hasAuthority('RIDE:READ')")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StaffDashboardController {

    StaffTapDashboardService staffTapDashboardService;

    @Operation(
            summary = "Staff tap & ride stats",
            description = "Period KPIs, daily series, top routes, hourly taps, mode split. "
                    + "Pass from+to (ISO date) to filter charts; default last 14 days ending today. "
                    + "Requires RIDE:READ. Optional mode=ALL|BUS|METRO (default ALL). Operators are restricted to their own mode.")
    @GetMapping("/tap-stats")
    public ApiResponse<StaffTapDashboardResponse> tapStats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String mode) {
        return ApiResponse.success(
                ResponseMessage.STAFF_TAP_DASHBOARD_SUCCESS,
                staffTapDashboardService.load(from, to, mode));
    }
}
