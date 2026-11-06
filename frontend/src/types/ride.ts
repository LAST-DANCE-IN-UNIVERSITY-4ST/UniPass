/** `RideHistoryResponse.java` (UNI-75 Q7). */
export interface RideHistory {
  rideId: number
  routeCode: string | null
  routeName: string | null
  mode: "BUS" | "METRO" | "BRT"
  originStopName: string | null
  destinationStopName: string | null
  boardedAt: string
  alightedAt: string | null
  distanceM: number | null
  fareAmountVnd: number | null
  paymentClass: "ELECTRONIC" | "CASH" | null
  coverageType: "STORED_VALUE" | "TIME_PASS" | "SINGLE_TICKET" | "FREE_ENTITLEMENT" | "UNPAID"
  status: "OPEN" | "COMPLETED" | "EXIT_INFERRED" | "CANCELLED" | "DISPUTED" | "FARE_FAILED"
}
