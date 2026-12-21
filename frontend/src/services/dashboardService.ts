import { applyPassengerGroupDemo } from "../features/dashboard/lib/overviewPassengerGroupDemo"
import { apiRequest } from "../lib/api/apiClient"
import type { PageResponse } from "../types/page"
import type {
  JourneyStatus,
  StaffAnalytics,
  StaffException,
  StaffExceptionKind,
  StaffJourney,
  StaffJourneyDetail,
  StaffRouteShare,
  StaffStopCount,
  StaffStopTapFilterOptions,
  StaffStopTapTrend,
  StaffTapEvent,
} from "../types/dashboard"

export type StaffTapModeFilter = "ALL" | "BUS" | "BRT" | "METRO"


/** The filter every staff analytics call takes (UNI-89 SPECS 4.11). Dates are yyyy-MM-dd. */
export type StaffAnalyticsQuery = {
  from: string
  to: string
  mode?: StaffTapModeFilter
  routeIds?: number[]
  /** Overview / journeys: single stop filter. */
  stopId?: number
  /** Tap list: multi-select stop filter (GET /dashboard/tap-events). */
  stopIds?: number[]
  /** Tap list: multi-select device filter (GET /dashboard/tap-events). */
  deviceIds?: number[]
  /** Same codes as overview byPassengerGroup; finished rides in that category only. */
  passengerGroup?: string
}

/** Spring PageResponse, or a legacy bare array before the server was rebuilt. */
function normalizePageResponse<T>(data: PageResponse<T> | T[]): PageResponse<T> {
  if (Array.isArray(data)) {
    return { page: 0, size: data.length, totalElements: data.length, totalPages: 1, items: data }
  }
  const items = data.items ?? []
  const totalElements = data.totalElements ?? items.length
  return {
    page: data.page ?? 0,
    size: data.size ?? items.length,
    totalElements,
    totalPages: data.totalPages ?? (totalElements === 0 ? 0 : 1),
    items,
  }
}

function filterParams(query: StaffAnalyticsQuery): URLSearchParams {
  const params = new URLSearchParams({ from: query.from, to: query.to })
  if (query.mode && query.mode !== "ALL") params.set("mode", query.mode)
  if (query.routeIds && query.routeIds.length > 0) params.set("routeIds", query.routeIds.join(","))
  if (query.stopIds && query.stopIds.length > 0) params.set("stopIds", query.stopIds.join(","))
  else if (query.stopId != null) params.set("stopId", String(query.stopId))
  if (query.deviceIds && query.deviceIds.length > 0) params.set("deviceIds", query.deviceIds.join(","))
  if (query.passengerGroup) params.set("passengerGroup", query.passengerGroup)
  return params
}

/** Key figures, trend, heat map, busiest stops, mode and route split, pairs. Source: GET /dashboard/overview. */
export function getStaffAnalytics(query: StaffAnalyticsQuery): Promise<StaffAnalytics> {
  return apiRequest<StaffAnalytics>(`/dashboard/overview?${filterParams(query).toString()}`).then(applyPassengerGroupDemo)
}

export type StaffJourneyListOptions = {
  passengerGroup?: string
  routeCodes?: string[]
  coverageTypes?: string[]
}

/** Rides of the filter, newest first, paged. Source: GET /dashboard/journeys. */
export function listStaffJourneys(
  query: StaffAnalyticsQuery,
  status: JourneyStatus | undefined,
  page: number,
  size: number,
  options?: StaffJourneyListOptions,
): Promise<PageResponse<StaffJourney>> {
  const scoped: StaffAnalyticsQuery = { ...query }
  delete scoped.passengerGroup
  const params = filterParams(scoped)
  if (status) params.set("status", status)
  if (options?.passengerGroup) params.set("passengerGroup", options.passengerGroup)
  if (options?.routeCodes?.length) {
    for (const code of options.routeCodes) params.append("routeCode", code)
  }
  if (options?.coverageTypes?.length) {
    for (const type of options.coverageTypes) params.append("coverageType", type)
  }
  params.set("page", String(page))
  params.set("size", String(size))
  return apiRequest<PageResponse<StaffJourney>>(`/dashboard/journeys?${params.toString()}`)
}

/** Distinct route codes for journey drill-down column filter. Source: GET /dashboard/journeys/filter-options. */
export function getStaffJourneyRouteFilterOptions(query: StaffAnalyticsQuery, passengerGroup?: string): Promise<string[]> {
  const params = filterParams(query)
  if (passengerGroup) params.set("passengerGroup", passengerGroup)
  return apiRequest<string[]>(`/dashboard/journeys/filter-options?${params.toString()}`)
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
    for (const tapType of types) params.append("type", tapType)
  }
  if (results) {
    for (const resultCode of results) params.append("result", resultCode)
  }
  params.set("page", String(page))
  params.set("size", String(size))
  return apiRequest<PageResponse<StaffTapEvent>>(`/dashboard/tap-events?${params.toString()}`)
}

export type StaffExceptionSortField = "kind" | "occurredAt" | "routeCode" | "stopName" | "detail"

/** Column filters and sort for GET /dashboard/exceptions. */
export type StaffExceptionTableParams = {
  kinds?: Array<StaffException["kind"]>
  routeCodes?: string[]
  stopNames?: string[]
  details?: string[]
  /** Vietnam calendar dates (yyyy-MM-dd) for occurredAt column filter. */
  businessDates?: string[]
  sortBy?: StaffExceptionSortField
  sortDir?: "asc" | "desc"
}

export type StaffExceptionFilterOptions = {
  kinds: StaffExceptionKind[]
  routeCodes: string[]
  stopNames: string[]
  details: string[]
  businessDates: string[]
}

/** Sentinel for null/empty values in column filters; matches backend StaffExceptionColumnFilter.EMPTY_VALUE. */
export const STAFF_EXCEPTION_EMPTY_FILTER = "__EMPTY__"

/** Filters shared by the table and the breakdown across all exception kinds. */
function exceptionFilterParams(query: StaffAnalyticsQuery, table: StaffExceptionTableParams): URLSearchParams {
  const params = filterParams(query)
  if (table.routeCodes) {
    for (const code of table.routeCodes) params.append("routeCode", code)
  }
  if (table.stopNames) {
    for (const name of table.stopNames) params.append("stopName", name)
  }
  if (table.details) {
    for (const detail of table.details) params.append("detail", detail)
  }
  if (table.businessDates) {
    for (const day of table.businessDates) params.append("businessDate", day)
  }
  return params
}

export function getStaffExceptionSummary(
  query: StaffAnalyticsQuery,
  table: StaffExceptionTableParams,
): Promise<Record<StaffExceptionKind, number>> {
  const params = exceptionFilterParams(query, table)
  return apiRequest<Record<StaffExceptionKind, number>>(`/dashboard/exceptions/summary?${params.toString()}`)
}

/** Items for staff to check, paged with column filters and sort. Source: GET /dashboard/exceptions. */
export function listStaffExceptions(
  query: StaffAnalyticsQuery,
  table: StaffExceptionTableParams,
  page: number,
  size: number,
): Promise<PageResponse<StaffException>> {
  const params = exceptionFilterParams(query, table)
  if (table.kinds) {
    for (const kind of table.kinds) params.append("kind", kind)
  }
  if (table.sortBy) params.set("sortBy", table.sortBy)
  if (table.sortDir) params.set("sortDir", table.sortDir)
  params.set("page", String(page))
  params.set("size", String(size))
  return apiRequest<PageResponse<StaffException> | StaffException[]>(`/dashboard/exceptions?${params.toString()}`).then(normalizePageResponse)
}

/** Distinct column filter values for the exceptions table. Source: GET /dashboard/exceptions/filter-options. */
export function getStaffExceptionFilterOptions(query: StaffAnalyticsQuery): Promise<StaffExceptionFilterOptions> {
  return apiRequest<StaffExceptionFilterOptions>(`/dashboard/exceptions/filter-options?${filterParams(query).toString()}`).then((data) => ({
    kinds: (data.kinds ?? []) as StaffExceptionKind[],
    routeCodes: data.routeCodes ?? [],
    stopNames: data.stopNames ?? [],
    details: data.details ?? [],
    businessDates: data.businessDates ?? [],
  }))
}

const EXCEPTION_EXPORT_PAGE_SIZE = 100
const EXCEPTION_EXPORT_MAX_PAGES = 50

/** All exception rows matching the dashboard and table filters (for CSV export). */
export async function fetchAllStaffExceptions(
  query: StaffAnalyticsQuery,
  table: StaffExceptionTableParams,
): Promise<StaffException[]> {
  const all: StaffException[] = []
  for (let page = 0; page < EXCEPTION_EXPORT_MAX_PAGES; page += 1) {
    const batch = await listStaffExceptions(query, table, page, EXCEPTION_EXPORT_PAGE_SIZE)
    all.push(...batch.items)
    if (all.length >= batch.totalElements || batch.items.length === 0) break
  }
  return all
}

export type StaffRouteSortField = "routeCode" | "routeName" | "modeCode" | "rides" | "fareVnd"

/** Column filters and sort for GET /dashboard/routes. */
export type StaffRouteTableParams = {
  modeCodes?: string[]
  routeCodes?: string[]
  routeNames?: string[]
  /** tblRide.BusinessDate values for the business-date column filter. */
  businessDates?: string[]
  sortBy?: StaffRouteSortField
  sortDir?: "asc" | "desc"
}

export type StaffRouteFilterOptions = {
  modeCodes: string[]
  routeCodes: string[]
  routeNames: string[]
  businessDates: string[]
}

function routeTableParams(table: StaffRouteTableParams): URLSearchParams {
  const params = new URLSearchParams()
  if (table.modeCodes) {
    for (const code of table.modeCodes) params.append("modeCode", code)
  }
  if (table.routeCodes) {
    for (const code of table.routeCodes) params.append("routeCode", code)
  }
  if (table.routeNames) {
    for (const name of table.routeNames) params.append("routeName", name)
  }
  if (table.businessDates) {
    for (const day of table.businessDates) params.append("businessDate", day)
  }
  if (table.sortBy) params.set("sortBy", table.sortBy)
  if (table.sortDir) params.set("sortDir", table.sortDir)
  return params
}

/** Route ride and fare stats, paged. Source: GET /dashboard/routes. */
export function listStaffRoutes(
  query: StaffAnalyticsQuery,
  table: StaffRouteTableParams,
  page: number,
  size: number,
): Promise<PageResponse<StaffRouteShare>> {
  const params = filterParams(query)
  for (const [key, value] of routeTableParams(table)) {
    params.append(key, value)
  }
  params.set("page", String(page))
  params.set("size", String(size))
  return apiRequest<PageResponse<StaffRouteShare> | StaffRouteShare[]>(`/dashboard/routes?${params.toString()}`).then(normalizePageResponse)
}

export function getStaffRouteFilterOptions(query: StaffAnalyticsQuery): Promise<StaffRouteFilterOptions> {
  return apiRequest<StaffRouteFilterOptions>(`/dashboard/routes/filter-options?${filterParams(query).toString()}`).then((data) => ({
    modeCodes: data.modeCodes ?? [],
    routeCodes: data.routeCodes ?? [],
    routeNames: data.routeNames ?? [],
    businessDates: data.businessDates ?? [],
  }))
}

const ROUTE_EXPORT_PAGE_SIZE = 100
const ROUTE_EXPORT_MAX_PAGES = 50

export async function fetchAllStaffRoutes(query: StaffAnalyticsQuery, table: StaffRouteTableParams): Promise<StaffRouteShare[]> {
  const all: StaffRouteShare[] = []
  for (let page = 0; page < ROUTE_EXPORT_MAX_PAGES; page += 1) {
    const batch = await listStaffRoutes(query, table, page, ROUTE_EXPORT_PAGE_SIZE)
    all.push(...batch.items)
    if (all.length >= batch.totalElements || batch.items.length === 0) break
  }
  return all
}

/** Top busiest stops by total taps. Source: GET /dashboard/stops/top. */
export function getTopBusiestStops(query: StaffAnalyticsQuery, limit = 10): Promise<StaffStopCount[]> {
  const params = filterParams(query)
  params.set("limit", String(limit))
  return apiRequest<StaffStopCount[]>(`/dashboard/stops/top?${params.toString()}`)
}

export type StaffStopTapModalParams = {
  tapTypes?: Array<"IN" | "OUT">
  businessDates?: string[]
}

function stopTapModalParams(modal: StaffStopTapModalParams): URLSearchParams {
  const params = new URLSearchParams()
  if (modal.tapTypes) {
    for (const type of modal.tapTypes) params.append("type", type)
  }
  if (modal.businessDates) {
    for (const day of modal.businessDates) params.append("businessDate", day)
  }
  return params
}

/** Tap trend for one stop (modal). Source: GET /dashboard/stops/{stopId}/tap-trend. */
export function getStopTapTrend(query: StaffAnalyticsQuery, stopId: number, modal: StaffStopTapModalParams): Promise<StaffStopTapTrend> {
  const params = filterParams(query)
  if (query.stopId != null) {
    params.set("dashboardStopId", String(query.stopId))
  }
  for (const [key, value] of stopTapModalParams(modal)) {
    params.append(key, value)
  }
  return apiRequest<StaffStopTapTrend>(`/dashboard/stops/${stopId}/tap-trend?${params.toString()}`)
}

export function getStopTapFilterOptions(query: StaffAnalyticsQuery, stopId: number): Promise<StaffStopTapFilterOptions> {
  const params = filterParams(query)
  if (query.stopId != null) {
    params.set("dashboardStopId", String(query.stopId))
  }
  return apiRequest<StaffStopTapFilterOptions>(`/dashboard/stops/${stopId}/tap-trend/filter-options?${params.toString()}`).then((data) => ({
    tapTypes: data.tapTypes ?? [],
    businessDates: data.businessDates ?? [],
  }))
}
