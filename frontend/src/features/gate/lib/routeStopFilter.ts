import type { RouteDto, StopDto } from "../../../types/network"

/**
 * Demo catalog (UNI-59): bus routes only use BUS_STOP; metro uses METRO_STATION.
 * Full route-variant list is not exposed on GET /stops; this matches seeded data until a route-scoped API exists.
 */
export function stopsForRoute(route: RouteDto, allStops: StopDto[]): StopDto[] {
  const stopKind = route.modeId === 2 ? "METRO_STATION" : "BUS_STOP"
  return allStops.filter((s) => s.stopKind === stopKind)
}
