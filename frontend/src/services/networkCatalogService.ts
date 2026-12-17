import { apiRequest } from "../lib/api/apiClient"
import type { AfcDeviceDto, RouteDto, StopDto } from "../types/network"
import type { RouteStopSequenceDto } from "../types/routeDiagram"

/** Lists seeded routes for the demo gate. Source: UNI-59 Q3 b. */
export function listRoutes(): Promise<RouteDto[]> {
  return apiRequest<RouteDto[]>("/routes")
}

/** Lists seeded stops with ZoneCode. Source: UNI-59 Q4. */
export function listStops(): Promise<StopDto[]> {
  return apiRequest<StopDto[]>("/stops")
}

/** Lists seeded AFC devices. Source: UNI-59 Q4 / UNI-58 Q11. */
export function listDevices(): Promise<AfcDeviceDto[]> {
  return apiRequest<AfcDeviceDto[]>("/afc-devices")
}

/** Ordered stops with segment/cumulative metres for gate diagram. */
export function fetchRouteStopSequence(routeId: number, direction?: "OUT" | "IN"): Promise<RouteStopSequenceDto> {
  const query = direction ? `?direction=${direction}` : ""
  return apiRequest<RouteStopSequenceDto>(`/routes/${routeId}/stop-sequence${query}`)
}
