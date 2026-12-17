import { apiRequest } from "../lib/api/apiClient"
import type { StartShiftBody, VehicleShiftDto } from "../types/vehicleShift"

/** The driver logs a shift in on the bus reader; a shift still running on that vehicle closes as AUTO_ENDED. Source: UNI-90 U1. */
export function startShift(body: StartShiftBody): Promise<VehicleShiftDto> {
  return apiRequest<VehicleShiftDto>("/vehicle-shifts", { method: "POST", body })
}

/** Closes a shift on logout. */
export function endShift(shiftId: number): Promise<VehicleShiftDto> {
  return apiRequest<VehicleShiftDto>(`/vehicle-shifts/${shiftId}/end`, { method: "POST" })
}

/** The running shift of the vehicle a reader belongs to; the server answers 422 when none runs. */
export function fetchActiveShift(deviceId: number): Promise<VehicleShiftDto> {
  return apiRequest<VehicleShiftDto>(`/vehicle-shifts/active?deviceId=${deviceId}`)
}
