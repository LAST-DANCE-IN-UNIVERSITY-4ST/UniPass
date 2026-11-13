/** `SpendingSummaryResponse.java` (UNI-89 C4). Money is an integer in VND, distance an integer in metres. */
export interface SpendingTotals {
  totalVnd: number
  busVnd: number
  metroVnd: number
  ticketVnd: number
  refundVnd: number
  rideCount: number
  distanceM: number
}

export interface SpendingBucket {
  /** The day, or the first day of the month when the granularity is MONTH. */
  bucketStart: string
  busVnd: number
  metroVnd: number
  ticketVnd: number
}

export interface SpendingRouteLine {
  routeId: number
  routeCode: string
  routeName: string
  mode: "BUS" | "METRO"
  rideCount: number
  amountVnd: number
}

export interface SpendingSummary {
  from: string
  to: string
  granularity: "DAY" | "MONTH"
  ticketExcludedByFilter: boolean
  totals: SpendingTotals
  previousFrom: string
  previousTo: string
  previous: SpendingTotals
  series: SpendingBucket[]
  byRoute: SpendingRouteLine[]
}

/** What `GET /wallets/{id}/spending-summary` accepts. Dates are yyyy-MM-dd. */
export interface SpendingQuery {
  from: string
  to: string
  mode?: "BUS" | "METRO"
  routeId?: number
}
