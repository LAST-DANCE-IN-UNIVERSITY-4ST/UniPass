import { apiRequest } from "../lib/api/apiClient"
import type { PageResponse } from "../types/page"
import type {
  JourneyStatus,
  StaffAnalytics,
  StaffException,
  StaffJourney,
  StaffJourneyDetail,
  StaffTapEvent,
} from "../types/dashboard"

export type StaffTapModeFilter = "ALL" | "BUS" | "METRO"


/** The filter every staff analytics call takes (UNI-89 SPECS 4.11). Dates are yyyy-MM-dd. */
export type StaffAnalyticsQuery = {
  from: string
  to: string
  mode?: StaffTapModeFilter
  routeIds?: number[]
  stopId?: number
  /** Tap list: one or many stops. Overrides stopId when set. */
  stopIds?: number[]
  /** Tap list only: filter by AFC devices. */
  deviceIds?: number[]
}

function filterParams(query: StaffAnalyticsQuery): URLSearchParams {
  const params = new URLSearchParams({ from: query.from, to: query.to })
  if (query.mode && query.mode !== "ALL") params.set("mode", query.mode)
  if (query.routeIds && query.routeIds.length > 0) {
    for (const id of query.routeIds) params.append("routeIds", String(id))
  }
  if (query.stopIds && query.stopIds.length > 0) {
    for (const id of query.stopIds) params.append("stopIds", String(id))
  } else if (query.stopId != null) {
    params.set("stopId", String(query.stopId))
  }
  if (query.deviceIds && query.deviceIds.length > 0) {
    for (const id of query.deviceIds) params.append("deviceIds", String(id))
  }
  return params
}

/** Key figures, trend, heat map, busiest stops, mode and route split, pairs. Source: GET /dashboard/overview. */
export function getStaffAnalytics(query: StaffAnalyticsQuery): Promise<StaffAnalytics> {
  return apiRequest<StaffAnalytics>(`/dashboard/overview?${filterParams(query).toString()}`)
}

/** Rides of the filter, newest first, paged. Source: GET /dashboard/journeys. */
export function listStaffJourneys(query: StaffAnalyticsQuery, status: JourneyStatus | undefined, page: number, size: number): Promise<PageResponse<StaffJourney>> {
  const params = filterParams(query)
  if (status) params.set("status", status)
  params.set("page", String(page))
  params.set("size", String(size))
  return apiRequest<PageResponse<StaffJourney>>(`/dashboard/journeys?${params.toString()}`)
}

/** One ride with its fare and taps. Source: GET /dashboard/journeys/{rideId}. */
export function getStaffJourney(rideId: number): Promise<StaffJourneyDetail> {
  return apiRequest<StaffJourneyDetail>(`/dashboard/journeys/${rideId}`)
}

/** Taps of the filter, newest first, paged. Source: GET /dashboard/tap-events. */
export function listStaffTapEvents(
  query: StaffAnalyticsQuery,
  types: Array<"IN" | "OUT"> | undefined,
  results: Array<"ALLOW" | "DENIED"> | undefined,
  page: number,
  size: number,
): Promise<PageResponse<StaffTapEvent>> {
  const params = filterParams(query)
  if (types) {
    for (const type of types) params.append("type", type)
  }
  if (results) {
    for (const result of results) params.append("result", result)
  }
  params.set("page", String(page))
  params.set("size", String(size))
  return apiRequest<PageResponse<StaffTapEvent>>(`/dashboard/tap-events?${params.toString()}`)
}

/** Items for staff to check. Source: GET /dashboard/exceptions. */
export function listStaffExceptions(query: StaffAnalyticsQuery): Promise<StaffException[]> {
  return apiRequest<StaffException[]>(`/dashboard/exceptions?${filterParams(query).toString()}`)
}
