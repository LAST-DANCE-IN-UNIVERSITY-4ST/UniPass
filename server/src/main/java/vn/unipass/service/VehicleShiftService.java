package vn.unipass.service;

import vn.unipass.dto.request.shift.StartShiftRequest;
import vn.unipass.dto.response.shift.VehicleShiftResponse;

/**
 * The driver's shift on a bus: one shift is one scheduled departure of one vehicle on one route variant, and its id is the trip
 * key of every ride boarded on it. Source: docs/database/02-organization-network.md §4.10; .vibe/UNI-90/SPECS.md U1.
 */
public interface VehicleShiftService {

    /** Opens a shift after closing the vehicle's running shift as AUTO_ENDED. DEPARTURE_NOT_FOUND for an unpublished departure. */
    VehicleShiftResponse startShift(StartShiftRequest request);

    /** Closes a shift as LOGOUT. VEHICLE_SHIFT_NOT_FOUND, VEHICLE_SHIFT_ALREADY_ENDED. */
    VehicleShiftResponse endShift(long shiftId);

    /** The running shift of the vehicle a reader is bolted to. DEVICE_NO_ACTIVE_SHIFT when none runs. */
    VehicleShiftResponse activeShiftOfDevice(int deviceId);
}
