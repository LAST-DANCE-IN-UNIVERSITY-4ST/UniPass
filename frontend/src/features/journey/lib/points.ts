import type { StopDto } from "../../../types/network"
import type { JourneyPointRequest, PointValue } from "../types"

/** A point with a label and coordinates, for the map and the summary line. */
export type LabelledPoint = { latitude: number; longitude: number; label: string }

/** The label and coordinates of a chosen point, or null when none is chosen or the stop is unknown. */
export function labelledPointOf(value: PointValue | null, stops: readonly StopDto[]): LabelledPoint | null {
  if (!value) return null
  if (value.kind === "coords") return { latitude: value.latitude, longitude: value.longitude, label: value.label }
  const stop = stops.find((s) => s.stopId === value.stopId)
  return stop ? { latitude: stop.latitude, longitude: stop.longitude, label: stop.stopName } : null
}

/** The request body of a chosen point (UNI-91: a stop id, or a coordinate used once). */
export function toRequestPoint(value: PointValue): JourneyPointRequest {
  return value.kind === "stop"
    ? { type: "STOP", stopId: value.stopId }
    : { type: "COORDINATE", latitude: value.latitude, longitude: value.longitude }
}
