/** Route catalog row from `RouteResponse.java` (docs/api/do.md; UNI-50 SPECS §3). */
export type NetworkRoute = {
  routeId: number
  routeCode: string
  routeName: string
  modeId: number
  organizationId: number
  organizationCode: string
  isSubsidized: boolean
  status: string
}

/** Stop catalog row from `StopResponse.java`. */
export type NetworkStop = {
  stopId: number
  stopCode: string
  stopName: string
  zoneCode: string
  status: string
}

/** AFC device row from `AfcDeviceResponse.java`. */
export type NetworkAfcDevice = {
  deviceId: number
  deviceSerial: string
  deviceType: string
  organizationId: number
  organizationCode: string
  stopId: number | null
  stopCode: string | null
  status: string
}

/** Ordered stop on a variant from `RouteVariantStopResponse.java`. */
export type NetworkVariantStop = {
  seqNo: number
  stopId: number
  stopCode: string
  stopName: string
  cumulativeDistanceM: number
  zoneCode: string
}

export type VariantDirectionCode = "OUT" | "IN" | "LOOP"

/** Paged envelope from `PageResponse.java` (UNI-51 Q3). */
export type PageResult<T> = {
  page: number
  size: number
  totalElements: number
  totalPages: number
  items: T[]
}

export type CatalogListQuery = {
  q?: string
  page?: number
  size?: number
}
