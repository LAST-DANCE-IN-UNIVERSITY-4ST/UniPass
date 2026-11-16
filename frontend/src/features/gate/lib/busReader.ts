import type { AfcDeviceDto, RouteDto } from "../../../types/network"
import type { TerminalDeparture } from "../../../types/timetable"
import type { GateDirection } from "../../../types/network"

/** A bus and its two door readers, built from GET /afc-devices. Source: UNI-90 U3. */
export type BusVehicle = {
  vehicleId: number
  plate: string
  boardingDeviceId: number | null
  alightingDeviceId: number | null
}

/** City buses carry their readers on the vehicle; metro and BRT keep gates at the stop (UNI-90 S7). */
export function isVehicleRoute(route: RouteDto): boolean {
  return route.modeId === 1 && route.routeKind === "BUS_CITY"
}

/** The vehicles of a route: ACTIVE readers on a bus whose label starts with "Xe <route code>-". */
export function vehiclesOfRoute(devices: AfcDeviceDto[], routeCode: string): BusVehicle[] {
  const prefix = `Xe ${routeCode}-`
  const byVehicle = new Map<number, BusVehicle>()
  for (const device of devices) {
    if (device.vehicleId == null || device.status !== "ACTIVE" || !device.vehiclePlate?.startsWith(prefix)) continue
    const current = byVehicle.get(device.vehicleId) ?? {
      vehicleId: device.vehicleId,
      plate: device.vehiclePlate,
      boardingDeviceId: null,
      alightingDeviceId: null,
    }
    if (device.doorRole === "BOARDING") current.boardingDeviceId = device.deviceId
    if (device.doorRole === "ALIGHTING") current.alightingDeviceId = device.deviceId
    byVehicle.set(device.vehicleId, current)
  }
  return [...byVehicle.values()].sort((a, b) => a.plate.localeCompare(b.plate))
}

/** The reader at the door that matches the tap: boarding door to get on, alighting door to get off. */
export function doorDeviceId(vehicle: BusVehicle | undefined, direction: GateDirection): number | null {
  if (!vehicle) return null
  return direction === "BOARD" ? vehicle.boardingDeviceId : vehicle.alightingDeviceId
}

/** Published departures of one direction as sorted unique HH:mm (terminal A = OUT, terminal B = IN). */
export function departureOptions(departures: TerminalDeparture[], direction: "OUT" | "IN"): string[] {
  const terminal = direction === "OUT" ? "A" : "B"
  const times = new Set(departures.filter((d) => d.directionCode === terminal).map((d) => d.departTime.slice(0, 5)))
  return [...times].sort()
}

/** The latest departure not later than the clock, else the first one: a sensible default for the driver. */
export function pickDepartureNear(times: string[], now: Date): string | undefined {
  if (times.length === 0) return undefined
  const clock = `${String(now.getHours()).padStart(2, "0")}:${String(now.getMinutes()).padStart(2, "0")}`
  const earlier = times.filter((time) => time <= clock)
  return earlier.length > 0 ? earlier[earlier.length - 1] : times[0]
}
