package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.request.shift.StartShiftRequest;
import vn.unipass.dto.response.shift.VehicleShiftResponse;
import vn.unipass.entity.AfcDevice;
import vn.unipass.entity.Route;
import vn.unipass.entity.RouteServiceWindow;
import vn.unipass.entity.RouteVariant;
import vn.unipass.entity.TerminalDeparture;
import vn.unipass.entity.Vehicle;
import vn.unipass.entity.VehicleAssignment;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.VehicleShiftMapper;
import vn.unipass.repository.AfcDeviceRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.RouteServiceWindowRepository;
import vn.unipass.repository.RouteVariantRepository;
import vn.unipass.repository.TerminalDepartureRepository;
import vn.unipass.repository.VehicleAssignmentRepository;
import vn.unipass.repository.VehicleRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.VehicleShiftService;
import vn.unipass.service.calculator.TripKeyCalculator;

/** Driver shift login, logout and lookup for the on-vehicle bus readers. Source: UNI-90 U1, U4; docs/database/02 §4.10. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class VehicleShiftServiceImpl implements VehicleShiftService {

    VehicleRepository vehicleRepository;
    VehicleAssignmentRepository vehicleAssignmentRepository;
    RouteVariantRepository routeVariantRepository;
    RouteRepository routeRepository;
    RouteServiceWindowRepository routeServiceWindowRepository;
    TerminalDepartureRepository terminalDepartureRepository;
    AfcDeviceRepository afcDeviceRepository;
    VehicleShiftMapper vehicleShiftMapper;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    Clock clock;

    // Opens the shift of one departure and closes the vehicle's running shift. Source: UNI-90 U1 (one active shift per vehicle, AUTO_ENDED).
    @Override
    @Transactional
    public VehicleShiftResponse startShift(StartShiftRequest request) {
        log.info("[VehicleShift.startShift] vehicle={} variant={} depart={}", request.getVehicleId(), request.getRouteVariantId(),
                request.getDepartTime());
        Vehicle vehicle = vehicleRepository.findById(request.getVehicleId())
                .orElseThrow(() -> new AppException(ErrorCode.VEHICLE_NOT_FOUND));
        if (!"ACTIVE".equals(vehicle.getStatus())) {
            throw new AppException(ErrorCode.VEHICLE_NOT_FOUND);
        }
        RouteVariant variant = routeVariantRepository.findById(request.getRouteVariantId())
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND));
        Route route = routeRepository.findById(variant.getRouteId())
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        LocalTime departTime = request.getDepartTime().truncatedTo(ChronoUnit.MINUTES);
        requirePublishedDeparture(route, variant, departTime);

        OffsetDateTime now = OffsetDateTime.now(clock);
        vehicleAssignmentRepository.lockActiveByVehicleId(vehicle.getVehicleId()).ifPresent(running -> {
            running.setEndAt(now);
            running.setEndReason("AUTO_ENDED");
            vehicleAssignmentRepository.saveAndFlush(running);
            log.info("[VehicleShift.startShift] Closed running shift {} as AUTO_ENDED", running.getVehicleAssignmentId());
        });
        VehicleAssignment shift = vehicleAssignmentRepository.saveAndFlush(VehicleAssignment.builder()
                .vehicleId(vehicle.getVehicleId())
                .routeVariantId(variant.getRouteVariantId())
                .departTime(departTime)
                .startAt(now)
                .source("DRIVER_LOGIN")
                .createdAt(now)
                .build());
        systemLogService.log("VehicleShift", "startShift", "INFO", "shift=" + shift.getVehicleAssignmentId() + " vehicle="
                + vehicle.getPlateNo() + " route=" + route.getRouteCode() + " depart=" + departTime + " by=" + currentUserService.currentUserId());
        return respond(shift, vehicle, route, variant);
    }

    // Closes a shift on logout. Source: UNI-90 U1.
    @Override
    @Transactional
    public VehicleShiftResponse endShift(long shiftId) {
        log.info("[VehicleShift.endShift] shift={}", shiftId);
        VehicleAssignment shift = vehicleAssignmentRepository.findById(shiftId)
                .orElseThrow(() -> new AppException(ErrorCode.VEHICLE_SHIFT_NOT_FOUND));
        if (shift.getEndAt() != null) {
            throw new AppException(ErrorCode.VEHICLE_SHIFT_ALREADY_ENDED);
        }
        shift.setEndAt(OffsetDateTime.now(clock));
        shift.setEndReason("LOGOUT");
        vehicleAssignmentRepository.saveAndFlush(shift);
        systemLogService.log("VehicleShift", "endShift", "INFO", "shift=" + shiftId + " by=" + currentUserService.currentUserId());
        return respond(shift);
    }

    // The running shift of the vehicle a reader belongs to. Source: UNI-90 U4, U5.
    @Override
    @Transactional(readOnly = true)
    public VehicleShiftResponse activeShiftOfDevice(int deviceId) {
        AfcDevice device = afcDeviceRepository.findById(deviceId).orElseThrow(() -> new AppException(ErrorCode.INVALID_KEY));
        if (device.getVehicleId() == null) {
            throw new AppException(ErrorCode.DEVICE_NO_ACTIVE_SHIFT);
        }
        VehicleAssignment shift = vehicleAssignmentRepository.findActiveByVehicleId(device.getVehicleId())
                .orElseThrow(() -> new AppException(ErrorCode.DEVICE_NO_ACTIVE_SHIFT));
        return respond(shift);
    }

    private VehicleShiftResponse respond(VehicleAssignment shift) {
        Vehicle vehicle = vehicleRepository.findById(shift.getVehicleId()).orElseThrow(() -> new AppException(ErrorCode.VEHICLE_NOT_FOUND));
        RouteVariant variant = routeVariantRepository.findById(shift.getRouteVariantId())
                .orElseThrow(() -> new AppException(ErrorCode.ROUTE_VARIANT_STOP_NOT_FOUND));
        Route route = routeRepository.findById(variant.getRouteId()).orElseThrow(() -> new AppException(ErrorCode.ROUTE_NOT_FOUND));
        return respond(shift, vehicle, route, variant);
    }

    private VehicleShiftResponse respond(VehicleAssignment shift, Vehicle vehicle, Route route, RouteVariant variant) {
        return vehicleShiftMapper.toResponse(shift, vehicle, route, variant, TripKeyCalculator.busTripKey(shift.getVehicleAssignmentId()));
    }

    // The driver picks a departure from the published list of the route and direction (terminal A = OUT, terminal B = IN).
    // Source: UNI-90 U1; docs/database/02-organization-network.md tblTerminalDeparture.
    private void requirePublishedDeparture(Route route, RouteVariant variant, LocalTime departTime) {
        String terminal = "OUT".equalsIgnoreCase(variant.getDirectionCode()) ? "A" : "B";
        List<RouteServiceWindow> windows = routeServiceWindowRepository.findByRouteCodeWithNotice(route.getRouteCode());
        for (RouteServiceWindow window : windows) {
            for (TerminalDeparture departure : terminalDepartureRepository.findByWindowId(window.getRouteServiceWindowId())) {
                if (terminal.equals(departure.getDirectionCode())
                        && departure.getDepartTime().truncatedTo(ChronoUnit.MINUTES).equals(departTime)) {
                    return;
                }
            }
        }
        log.warn("[VehicleShift.startShift] Departure {} not published for route {} terminal {}", departTime, route.getRouteCode(), terminal);
        throw new AppException(ErrorCode.DEPARTURE_NOT_FOUND);
    }
}
