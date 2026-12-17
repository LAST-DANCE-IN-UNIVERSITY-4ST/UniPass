/** Filters of the ride history screen. Dates are calendar days (yyyy-MM-dd) in Vietnam time (UNI-80 Q8). */
export interface RideFilterState {
  /** First day, inclusive, or null. */
  fromDay: string | null
  /** Last day, inclusive, or null. */
  toDay: string | null
  mode: "ALL" | "BUS" | "METRO"
  text: string
}

export const EMPTY_RIDE_FILTER: RideFilterState = { fromDay: null, toDay: null, mode: "ALL", text: "" }

/** What the API accepts; every field is optional (`GET /rides/mine`). */
export interface RideQuery {
  from?: string
  to?: string
  mode?: "BUS" | "METRO"
  q?: string
  /** Only rides on this route (UNI-89). */
  routeId?: number
}

const MIN_TEXT_LENGTH = 2
const MAX_TEXT_LENGTH = 100
const VIETNAM_OFFSET = "+07:00"

/**
 * The query the API reads. A day becomes the whole day in Asia/Ho_Chi_Minh, so a ride at 23:59 stays on its day; a text
 * shorter than 2 characters is left out (the server refuses it), and one over 100 is cut.
 */
export function toRideQuery(filter: RideFilterState): RideQuery {
  const query: RideQuery = {}
  if (filter.fromDay) query.from = `${filter.fromDay}T00:00:00.000${VIETNAM_OFFSET}`
  if (filter.toDay) query.to = `${filter.toDay}T23:59:59.999${VIETNAM_OFFSET}`
  if (filter.mode !== "ALL") query.mode = filter.mode
  const text = filter.text.trim().slice(0, MAX_TEXT_LENGTH)
  if (text.length >= MIN_TEXT_LENGTH) query.q = text
  return query
}

/** True when any filter narrows the list, so the screen can offer "clear filters". */
export function hasRideFilter(filter: RideFilterState): boolean {
  return Boolean(filter.fromDay || filter.toDay || filter.mode !== "ALL" || filter.text.trim().length >= MIN_TEXT_LENGTH)
}
