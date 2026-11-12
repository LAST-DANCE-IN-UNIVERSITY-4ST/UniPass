/** One stop on GET /routes/{routeId}/stop-sequence (Network catalog). */
export type RouteStopOnRouteDto = {
  seqNo: number
  stopId: number
  stopCode: string
  stopName: string
  zoneCode: string
  cumulativeDistanceM: number
  segmentDistanceM: number
  latitude: number
  longitude: number
  terminal: boolean
}

export type RouteStopSequenceDto = {
  routeId: number
  routeCode: string
  routeName: string
  routeVariantId: number
  directionCode: string
  stops: RouteStopOnRouteDto[]
}
