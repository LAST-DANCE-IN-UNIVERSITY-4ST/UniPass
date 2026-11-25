import type { GateDirection } from "./network"

export type TapResponseDto = {
  allowed: boolean
  resultCode: string
  denyReason: string | null
  tapEventId: number | null
  rideId: number | null
  rideStatus: string | null
  /** BOARD: bus wallet held amount, 0 for pass/free, or null for metro PAYG wallet. ALIGHT: actual trip fare. */
  fareAmountVnd: number | null
  /** Balance after this tap (after hold / after release). */
  balanceVnd: number | null
  /** ALIGHT wallet: surplus returned when not riding to terminal. */
  releasedAmountVnd: number | null
  /** BOARD: previous OPEN ride on this medium was closed as EXIT_INFERRED; clear that route's pending alight UI. */
  closedMissedRouteId?: number | null
  /** Name of the route closed as a missed tap-out. */
  closedMissedRouteName?: string | null
  /** Fare kept on that closed ride (bus hold, or metro charge through the terminal). */
  closedMissedFareVnd?: number | null
  /** BUS or METRO when a previous open ride was closed on this tap-in. */
  closedMissedMode?: "BUS" | "METRO" | string | null
  /** ISO timestamp recorded by the server for this tap. */
  tappedAt?: string | null
  /** STORED_VALUE, TIME_PASS, SINGLE_TICKET or FREE_ENTITLEMENT. */
  coverageType?: string | null
  /** MULTI_DAY, MULTI_WEEK, MULTI_MONTH when coverageType is TIME_PASS. */
  ticketProductCode?: string | null
  /** Boarding stop / entry station name. */
  originStopName?: string | null
  /** Alighting stop / exit station name when completed. */
  destinationStopName?: string | null
  /** Travelled distance in metres when completed. */
  distanceM?: number | null
  /** Resolved variant name / travel direction (e.g. 'Metro 2A chiều về'). */
  routeVariantName?: string | null
  /** Name of the route of the ride, for the AFC screen (UNI-90 Q1). */
  routeName?: string | null
  /** Trip key: bus SHIFT:id, metro line:direction:HH:mm, null when no schedule applies. */
  tripKey?: string | null
  /** Scheduled departure of the trip, HH:mm: "chuyến này bắt đầu lúc mấy giờ" (UNI-90 Q1). */
  tripDepartTime?: string | null
  /** Demo label of the bus, null at a gate. */
  vehiclePlate?: string | null
  /** True when the same trip was tapped in again: same ride, nothing held or charged (UNI-90 Q4). */
  repeatTap?: boolean
  /** Application of the approved concession whose face photo the gate staff see (UNI-90 job 2). */
  portraitEntitlementId?: string | null
  /** Evidence id of that face photo. */
  portraitEvidenceId?: number | null
}

export type TapRequestDto = {
  deviceId: number
  deviceSeq: number
  qrCode: string
  /** Gate at a stop: required. A bus reader leaves it out; the route comes from the vehicle's shift (UNI-90 U4). */
  routeId?: number
  /** Gate at a stop: required. A bus reader leaves it out; the stop comes from the GPS fix (UNI-90 U2). */
  stopId?: number
  /** GPS fix of a bus reader, in degrees. */
  lat?: number
  lng?: number
  direction: GateDirection
  /** Optional vehicle direction ('OUT' | 'IN') for bus validators; omitted for bidirectional station gates. */
  routeDirection?: "OUT" | "IN"
}
