/** One seeded route from GET /routes (UNI-59). */
export type RouteDto = {
  routeId: number
  routeCode: string
  routeName: string
  modeId: number
  routeKind: string
  isSubsidized: boolean
  status: string
}

/** One seeded stop from GET /stops (UNI-59). */
export type StopDto = {
  stopId: number
  stopCode: string
  stopName: string
  stopKind: string
  zoneCode: string
  status: string
  /** Degrees, six decimals; the journey screen draws and searches by them (UNI-91). */
  latitude: number
  longitude: number
}

/** One seeded AFC device from GET /afc-devices (UNI-59). */
export type AfcDeviceDto = {
  deviceId: number
  deviceSerial: string
  deviceType: string
  organizationId: number
  stopId: number | null
  /** Set for a reader bolted to a bus (UNI-90 U3); null for a gate at a stop. */
  vehicleId?: number | null
  /** BOARDING or ALIGHTING for a bus door reader. */
  doorRole?: "BOARDING" | "ALIGHTING" | null
  /** Demo label of the vehicle, e.g. "Xe 01-01". */
  vehiclePlate?: string | null
  status: string
}

/** Boarding direction on the gate UI only until tap API exists (UNI-71 Q1 a / Q2 c). */
export type GateDirection = "BOARD" | "ALIGHT"
