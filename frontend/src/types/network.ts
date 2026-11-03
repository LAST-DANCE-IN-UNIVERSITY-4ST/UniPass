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
}

/** One seeded AFC device from GET /afc-devices (UNI-59). */
export type AfcDeviceDto = {
  deviceId: number
  deviceSerial: string
  deviceType: string
  organizationId: number
  stopId: number | null
  status: string
}

/** Boarding direction on the gate UI only until tap API exists (UNI-71 Q1 a / Q2 c). */
export type GateDirection = "BOARD" | "ALIGHT"
