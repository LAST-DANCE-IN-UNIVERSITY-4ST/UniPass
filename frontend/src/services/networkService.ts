import { apiRequest } from "../lib/api/apiClient"
import type {
  CatalogListQuery,
  NetworkAfcDevice,
  NetworkRoute,
  NetworkStop,
  NetworkVariantStop,
  PageResult,
  VariantDirectionCode,
} from "../types/network"

function toQuery(params: CatalogListQuery): string {
  const search = new URLSearchParams()
  if (params.q !== undefined && params.q !== "") search.set("q", params.q)
  search.set("page", String(params.page ?? 1))
  search.set("size", String(params.size ?? 10))
  const text = search.toString()
  return text ? `?${text}` : ""
}

/** Paged routes; optional q on routeCode/routeName (UNI-51 Q1–Q3). */
export async function listRoutes(params: CatalogListQuery = {}): Promise<PageResult<NetworkRoute>> {
  return apiRequest<PageResult<NetworkRoute>>(`/routes${toQuery(params)}`)
}

/** Paged stops; optional q on stopCode/stopName (UNI-51 Q3). */
export async function listStops(params: CatalogListQuery = {}): Promise<PageResult<NetworkStop>> {
  return apiRequest<PageResult<NetworkStop>>(`/stops${toQuery(params)}`)
}

/** Paged AFC devices; optional q on deviceSerial (UNI-51 Q3). */
export async function listAfcDevices(
  params: CatalogListQuery = {},
): Promise<PageResult<NetworkAfcDevice>> {
  return apiRequest<PageResult<NetworkAfcDevice>>(`/afc-devices${toQuery(params)}`)
}

/** One route by code — 404 ROUTE_NOT_FOUND (UNI-50 Q7 a). */
export async function getRoute(routeCode: string): Promise<NetworkRoute> {
  return apiRequest<NetworkRoute>(`/routes/${encodeURIComponent(routeCode)}`)
}

/** One stop by code — 404 STOP_NOT_FOUND (UNI-50 Q7 a). */
export async function getStop(stopCode: string): Promise<NetworkStop> {
  return apiRequest<NetworkStop>(`/stops/${encodeURIComponent(stopCode)}`)
}

/** Paged variant stops; q on stopCode/stopName (UNI-51 Q7 a). */
export async function listVariantStops(
  routeCode: string,
  directionCode: VariantDirectionCode,
  params: CatalogListQuery = {},
): Promise<PageResult<NetworkVariantStop>> {
  return apiRequest<PageResult<NetworkVariantStop>>(
    `/routes/${encodeURIComponent(routeCode)}/variants/${encodeURIComponent(directionCode)}/stops${toQuery(params)}`,
  )
}
