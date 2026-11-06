import { apiRequest } from "../lib/api/apiClient"
import type { PageResponse } from "../types/page"
import type { RideHistory } from "../types/ride"

/** The caller's own ride history, newest boarding first, paged. Source: GET /rides/mine (UNI-75 Q7). */
export function listMyRides(page = 0, size = 10): Promise<PageResponse<RideHistory>> {
  return apiRequest<PageResponse<RideHistory>>(`/rides/mine?page=${page}&size=${size}`)
}
