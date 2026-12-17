/**
 * Estimated position of a vehicle for the journey map (UNI-89 Q9, Q9a, Q9b). There is no live vehicle position in the
 * system: the icon moves in a straight line from stop to stop, one stage per `secondsPerStage`, so a demo ride of 30 seconds
 * can still be shown. It only draws; it never touches a fare.
 */
export type SimStop = { latitude: number; longitude: number }

export type SimPosition = {
  latitude: number
  longitude: number
  /** Index of the stop the vehicle has left last. */
  stageIndex: number
  /** True once the vehicle stands at its last stop. */
  done: boolean
}

/** Seconds for one stage between two neighbouring stops when the setting is missing or not a positive number (UNI-89 Q9b). */
export const DEFAULT_SECONDS_PER_STAGE = 5

/** The seconds per stage from the setting `NEXT_PUBLIC_JOURNEY_SECONDS_PER_STAGE`, or the default when it is not a positive number. */
export function resolveSecondsPerStage(raw: string | number | undefined | null): number {
  const value = typeof raw === "number" ? raw : Number(raw)
  return Number.isFinite(value) && value > 0 ? value : DEFAULT_SECONDS_PER_STAGE
}

/**
 * Where the icon is after `elapsedMs` since boarding. The icon starts at stops[0], moves one stage per `secondsPerStage`
 * and stops at the last stop. With `alightIndex` (the rider tapped out) it stands at that stop at once.
 */
export function simulatedPosition(
  stops: readonly SimStop[],
  elapsedMs: number,
  secondsPerStage: number,
  alightIndex?: number | null,
): SimPosition | null {
  if (stops.length === 0) return null
  const last = stops.length - 1
  if (alightIndex != null && alightIndex >= 0) {
    const at = stops[Math.min(alightIndex, last)]
    return { latitude: at.latitude, longitude: at.longitude, stageIndex: Math.min(alightIndex, last), done: true }
  }
  const seconds = resolveSecondsPerStage(secondsPerStage)
  const progress = Math.max(0, elapsedMs) / (seconds * 1000)
  if (progress >= last) {
    return { latitude: stops[last].latitude, longitude: stops[last].longitude, stageIndex: last, done: true }
  }
  const index = Math.floor(progress)
  const fraction = progress - index
  const from = stops[index]
  const to = stops[index + 1]
  return {
    latitude: from.latitude + (to.latitude - from.latitude) * fraction,
    longitude: from.longitude + (to.longitude - from.longitude) * fraction,
    stageIndex: index,
    done: false,
  }
}
