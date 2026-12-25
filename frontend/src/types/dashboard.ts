/** DTOs of the staff tap dashboard. */
/** `StaffAnalyticsResponse.java` (UNI-89 SPECS 4.11). Counts and fares are integers; fares are VND. */
export type StaffAnalyticsTotals = {
  tapIn: number
  tapOut: number
  tapDenied: number
  ridesCompleted: number
  /** Older responses may omit the field. Only an explicit null requests a sample on the overview. */
  intermodalRides?: number | null
  ridesInProgress: number
  ridesOverdue: number
  ridesInferred: number
  /** ridesCompleted + ridesOverdue + ridesInferred: the rides that can already be judged. */
  eligibleRides: number
  totalFareVnd: number
}

export type StaffAnalytics = {
  scopeCode: "ALL" | "BUS" | "METRO" | string
  scopeLabel: string
  modeFilterAllowed: boolean
  from: string
  to: string
  previousFrom: string
  previousTo: string
  granularity: "HOUR" | "DAY"
  timeZone: string
  generatedAt: string
  overdueAfterHours: number
  intermodalWindowMinutes: number
  totals: StaffAnalyticsTotals
  previous: StaffAnalyticsTotals
  trend: { bucket: string; tapIn: number; tapOut: number }[]
  /** Recorded fare on completed and inferred rides, per bucket and mode (integer VND). */
  fareTrend: { bucket: string; modeCode: string; modeName: string; fareVnd: number }[]
  /** weekday 1 = Monday .. 7 = Sunday; hour 0..23; only cells with taps. */
  heatmap: { weekday: number; hour: number; taps: number }[]
  topStopsIn: StaffStopCount[]
  topStopsOut: StaffStopCount[]
  byMode: { modeCode: string; modeName: string; rides: number; fareVnd: number }[]
  /** Finished rides by passenger category (entitlement or age); others REGULAR. */
  byPassengerGroup: { groupCode: string; groupName: string; rides: number }[]
  topRoutes: { routeId: number; routeCode: string; routeName: string; modeCode: string; rides: number; fareVnd: number }[]
  topPairs: { originName: string; destinationName: string; rides: number }[]
}

export type StaffStopCount = { stopId: number; stopCode: string; stopName: string; taps: number }

export type StaffRouteShare = { routeId: number; routeCode: string; routeName: string; modeCode: string; rides: number; fareVnd: number }

export type StaffStopTapTrend = {
  stopId: number
  stopCode: string
  stopName: string
  granularity: "HOUR" | "DAY"
  tapInTotal: number
  tapOutTotal: number
  trend: { bucket: string; tapIn: number; tapOut: number }[]
}

export type StaffStopTapFilterOptions = { tapTypes: string[]; businessDates: string[] }

export type JourneyStatus = "COMPLETED" | "IN_PROGRESS" | "OVERDUE" | "INFERRED" | "OTHER"

/** `StaffJourneyResponse.java`: one ride for staff, the passenger masked. */
export type StaffJourney = {
  rideId: number
  businessDate: string
  passengerMask: string | null
  mode: "BUS" | "METRO"
  routeCode: string
  routeName: string
  originStopName: string | null
  destinationStopName: string | null
  boardedAt: string
  alightedAt: string | null
  durationMinutes: number | null
  fareAmountVnd: number | null
  coverageType: string
  journeyStatus: JourneyStatus
}

export type StaffTapRow = {
  /** EVENT = an accepted tap (tblTapEvent); ATTEMPT = a refused tap (tblTapAttempt). The id is unique inside one source. */
  source: "EVENT" | "ATTEMPT"
  tapEventId: number
  tapType: "IN" | "OUT"
  tappedAt: string
  resultCode: string
  denyReason: string | null
  offline: boolean
  stopName: string | null
  deviceSerial: string | null
}

export type StaffJourneyDetail = {
  journey: StaffJourney
  heldAmountVnd: number | null
  releasedAmountVnd: number | null
  distanceM: number | null
  taps: StaffTapRow[]
}

/** `StaffTapEventResponse.java`. */
export type StaffTapEvent = StaffTapRow & { routeCode: string | null }

export type StaffExceptionKind = "TAP_DENIED" | "RIDE_OVERDUE" | "RIDE_EXIT_INFERRED" | "FRAUD_ALERT"

export type StaffException = {
  kind: StaffExceptionKind
  occurredAt: string
  rideId: number | null
  routeCode: string | null
  stopName: string | null
  deviceSerial: string | null
  detail: string | null
}
