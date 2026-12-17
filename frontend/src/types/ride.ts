/** `RideHistoryResponse.java` (UNI-75 Q7). */
export interface RideHistory {
  rideId: number
  routeCode: string | null
  routeName: string | null
  mode: "BUS" | "METRO" | "BRT"
  originStopName: string | null
  /** Code and WGS84 coordinates of the boarding stop, null when the stop is not known (UNI-79 Q20). */
  originStopCode: string | null
  originLatitude: number | null
  originLongitude: number | null
  destinationStopName: string | null
  destinationStopCode: string | null
  destinationLatitude: number | null
  destinationLongitude: number | null
  boardedAt: string
  alightedAt: string | null
  distanceM: number | null
  fareAmountVnd: number | null
  /** Amount held from the wallet on boarding, in VND; null when nothing was held (pass, free ride). UNI-89 Q10 a. */
  heldAmountVnd: number | null
  paymentClass: "ELECTRONIC" | "CASH" | null
  coverageType: "STORED_VALUE" | "TIME_PASS" | "SINGLE_TICKET" | "FREE_ENTITLEMENT" | "UNPAID"
  status: "OPEN" | "COMPLETED" | "EXIT_INFERRED" | "CANCELLED" | "DISPUTED" | "FARE_FAILED"
}
