/** Pure helpers for the route map: which coordinates can be drawn and what area to show. No map library here. */

export type GeoPoint = { latitude: number; longitude: number }

/** One metre-level padding when a map has a single point (about 500 m each way), in degrees. */
const SINGLE_POINT_PAD_DEG = 0.005

// A coordinate is drawable only when both numbers are finite and inside the WGS84 ranges (UNI-79 Q15).
export function isValidCoordinate(latitude: number, longitude: number): boolean {
  return (
    Number.isFinite(latitude) &&
    Number.isFinite(longitude) &&
    latitude >= -90 &&
    latitude <= 90 &&
    longitude >= -180 &&
    longitude <= 180
  )
}

// Keeps the points that can be drawn, in their original order.
export function drawablePoints<T extends GeoPoint>(points: readonly T[]): T[] {
  return points.filter((p) => isValidCoordinate(p.latitude, p.longitude))
}

/** South-west and north-east corners as [latitude, longitude], or null when there is nothing to draw. */
export type MapBounds = [[number, number], [number, number]]

// The smallest box that holds every drawable point; one point gets a small box so the map can still zoom to it.
export function boundsOf(points: readonly GeoPoint[]): MapBounds | null {
  const usable = drawablePoints(points)
  if (usable.length === 0) return null
  let south = usable[0].latitude
  let north = usable[0].latitude
  let west = usable[0].longitude
  let east = usable[0].longitude
  for (const p of usable) {
    south = Math.min(south, p.latitude)
    north = Math.max(north, p.latitude)
    west = Math.min(west, p.longitude)
    east = Math.max(east, p.longitude)
  }
  if (south === north && west === east) {
    return [
      [south - SINGLE_POINT_PAD_DEG, west - SINGLE_POINT_PAD_DEG],
      [north + SINGLE_POINT_PAD_DEG, east + SINGLE_POINT_PAD_DEG],
    ]
  }
  return [
    [south, west],
    [north, east],
  ]
}
