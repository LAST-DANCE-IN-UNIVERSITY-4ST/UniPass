/** Types of the journey recommendation API (POST /journeys/recommend, UNI-91). Every fare is an integer in VND. */

export type JourneyPriority = "FASTEST" | "BALANCED" | "SAVER"

export type JourneyPointRequest =
  | { type: "STOP"; stopId: number }
  | { type: "COORDINATE"; latitude: number; longitude: number }

export type JourneyRecommendRequest = {
  origin: JourneyPointRequest
  destination: JourneyPointRequest
  priority: JourneyPriority
  departAt?: string
}

export type JourneyLegMode = "WALK" | "BUS" | "METRO"

export type JourneyLeg = {
  mode: JourneyLegMode
  routeCode?: string
  routeName?: string
  fromName: string
  toName: string
  fromLatitude: number
  fromLongitude: number
  toLatitude: number
  toLongitude: number
  distanceM: number
  minutes: number
  waitMinutes: number
  stopCount: number
  /** What the rider pays for a ride. Absent for a walk. */
  fareVnd?: number
  /** The fare formula's amount before a waiver or a pass. Absent for a walk. */
  standardFareVnd?: number
  waivedRing1: boolean
  coveredByPass: boolean
  farWalk: boolean
  /** Stops a ride passes from boarding to alighting, in order. Empty for a walk. */
  stops: LegStop[]
  /** Name of the last stop of the route direction, which tells the rider which vehicle to board. Empty for a walk. */
  towards: string
}

export type LegStop = { name: string; latitude: number; longitude: number }

export type GuideStepCode =
  | "WALK_TO_STOP"
  | "RIDE_BUS"
  | "RIDE_METRO"
  | "TAP_OUT_REMINDER"
  | "TRANSFER_WALK"
  | "WALK_TO_DESTINATION"

export type GuideStep = {
  code: GuideStepCode
  distanceM: number
  minutes: number
  stopCount: number
  routeCode: string
  fromName: string
  toName: string
}

export type JourneyComparison = {
  minutesFaster: number
  fareDifferenceVnd: number
  transfersDifference: number
}

export type Journey = {
  rank: number
  recommended: boolean
  totalMinutes: number
  transfers: number
  totalFareVnd: number
  standardFareVnd: number
  /** Metres of the whole journey, walking and riding. */
  totalDistanceM: number
  walkMetres: number
  farWalk: boolean
  insufficientBalance: boolean
  legs: JourneyLeg[]
  guide: GuideStep[]
  comparison?: JourneyComparison
  /** Share of each factor in the AI score (not positive, not money). Empty when the rule ranked. */
  contrib?: Record<string, number>
  /** Probability the AI model gives this journey among the suggested ones (0 to 1); absent when the rule ranked. Not money. */
  choiceProbability?: number
}

export type JourneyEmptyReason = "NONE" | "NO_NEARBY_ORIGIN_STOP" | "NO_NEARBY_DESTINATION_STOP" | "NOT_CONNECTED"

export type JourneyEndpoint = { label: string; latitude: number; longitude: number }

export type JourneyRecommendResponse = {
  departAt: string
  origin: JourneyEndpoint
  destination: JourneyEndpoint
  priority: JourneyPriority
  hasPass: boolean
  lowWallet: boolean
  emptyReason: JourneyEmptyReason
  journeys: Journey[]
  /** The AI model code that ordered the journeys, or FALLBACK_RULE when the fixed rule did. */
  rankingModel: string
  rankingModelVersion: string
  /** Id and signed proof of this search; present only for a logged-in passenger when journeys were found (SPECS 1.49, 1.52). */
  queryId?: string | null
  resultToken?: string | null
}

/**
 * A chosen start or end on the screen: a seeded stop, or a coordinate (typed address, map click, or "my location") that is
 * used once and never stored. A coordinate carries the label shown to the passenger (UNI-91 Q8, Q26).
 */
export type PointValue =
  | { kind: "stop"; stopId: number }
  | {
      kind: "coords"
      latitude: number
      longitude: number
      label: string
      /** True for the device's own position ("my location"): it is never kept in the recent points (UNI-91 Q8, Q31). */
      fromDevice?: boolean
      /** A warning about a position that may not suit a search: only approximate, or outside Hà Nội. */
      note?: "approximate" | "outsideHanoi"
    }
