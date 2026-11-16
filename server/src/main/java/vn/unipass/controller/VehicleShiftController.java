package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.shift.StartShiftRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.shift.VehicleShiftResponse;
import vn.unipass.service.VehicleShiftService;

@Tag(name = "Tap", description = "Module Đo: gate tap-in and tap-out, and the driver shift of an on-vehicle bus reader (UNI-90).")
@RestController
@RequestMapping("/vehicle-shifts")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class VehicleShiftController {

    VehicleShiftService vehicleShiftService;

    @Operation(summary = "Driver logs in a shift",
            description = "Opens the shift of one scheduled departure of a vehicle on a route variant. A shift the vehicle still runs closes as AUTO_ENDED. Requires GATE:TAP.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Shift opened."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Vehicle or route variant not found."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The departure is not in the published timetable of this route and direction.")
    })
    @PreAuthorize("hasAuthority('GATE:TAP')")
    @PostMapping
    public ApiResponse<VehicleShiftResponse> startShift(@Valid @RequestBody StartShiftRequest request) {
        return ApiResponse.success(ResponseMessage.VEHICLE_SHIFT_STARTED, vehicleShiftService.startShift(request));
    }

    @Operation(summary = "Driver logs out of a shift", description = "Closes the shift as LOGOUT. Requires GATE:TAP.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Shift closed."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Shift not found."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Shift already ended.")
    })
    @PreAuthorize("hasAuthority('GATE:TAP')")
    @PostMapping("/{shiftId}/end")
    public ApiResponse<VehicleShiftResponse> endShift(@PathVariable long shiftId) {
        return ApiResponse.success(ResponseMessage.VEHICLE_SHIFT_ENDED, vehicleShiftService.endShift(shiftId));
    }

    @Operation(summary = "Running shift of a bus reader", description = "The shift of the vehicle the reader belongs to. Requires GATE:TAP.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Shift found."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The vehicle has no running shift.")
    })
    @PreAuthorize("hasAuthority('GATE:TAP')")
    @GetMapping("/active")
    public ApiResponse<VehicleShiftResponse> activeShift(@RequestParam int deviceId) {
        return ApiResponse.success(ResponseMessage.VEHICLE_SHIFT_LOADED, vehicleShiftService.activeShiftOfDevice(deviceId));
    }
}
