import { apiRequest } from "../lib/api/apiClient"
import type { PageResponse } from "../types/page"
import type { RideHistory } from "../types/ride"
import type { RideQuery } from "../features/ride/lib/rideFilter"

/** The caller's own ride history, newest boarding first, paged and optionally filtered. Source: GET /rides/mine (UNI-75 Q7, UNI-80 Q8). */
export function listMyRides(page = 0, size = 10, filter: RideQuery = {}): Promise<PageResponse<RideHistory>> {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  if (filter.from) params.set("from", filter.from)
  if (filter.to) params.set("to", filter.to)
  if (filter.mode) params.set("mode", filter.mode)
  if (filter.q) params.set("q", filter.q)
  if (filter.routeId != null) params.set("routeId", String(filter.routeId))
  return apiRequest<PageResponse<RideHistory>>(`/rides/mine?${params.toString()}`)
}
