export type FraudAlertStatus = "NEW" | "UNDER_REVIEW" | "CONFIRMED" | "FALSE_POSITIVE" | "DISMISSED"

export type FraudAlertDto = {
  fraudAlertId: string
  modelId: number
  alertType: string
  severity: string
  riskScore: number
  fareMediumId: string | null
  transitAccountId: string | null
  passengerId: string | null
  explanation: string
  status: string
  reviewedBy: string | null
  reviewedAt: string | null
  resolutionAction: string | null
  createdAt: string
  /** 1 BUS, 2 METRO; null for an old alert or a card-rule alert with no mode. UNI-97 SPECS Q53, Q60. */
  modeId: number | null
  /** Operator organization that handles the alert; null means only the REGULATOR sees it. */
  organizationId: number | null
}

/** One evidence ride of an alert, with the two stops for the map. UNI-97 SPECS Q22; de-xuat §8. */
export type FraudEvidenceRide = {
  rideId: number
  rideBusinessDate: string
  roleInAlert: string
  routeCode: string | null
  routeName: string | null
  modeId: number | null
  boardedAt: string | null
  alightedAt: string | null
  distanceM: number | null
  originStopCode: string | null
  originStopName: string | null
  originLatitude: number | null
  originLongitude: number | null
  destinationStopCode: string | null
  destinationStopName: string | null
  destinationLatitude: number | null
  destinationLongitude: number | null
}

/** One tap on the staff timeline. kind is ALLOW or REFUSED. */
export type FraudEvidenceTap = {
  at: string
  kind: string
  tapType: string
  resultCode: string
  deviceId: number | null
  stopCode: string | null
  stopName: string | null
  latitude: number | null
  longitude: number | null
  routeCode: string | null
  modeId: number | null
}

export type FraudAlertDetailDto = Omit<FraudAlertDto, never> & {
  organizationName: string | null
  mediumType: string | null
  rides: FraudEvidenceRide[]
  taps: FraudEvidenceTap[]
}

/** One reason in the explanation JSON written by the AI service (`kind` z or p99). The service sorts by strength and drops it before it answers (api/domain/guard_explain.py), so the screen never receives it. */
export type FraudReason = {
  feature: string
  kind: "z" | "p99"
  value: number
  z?: number
  p99?: number
}

/** The explanation JSON of a model or rule alert, as far as the screen reads it. */
export type FraudExplanation = {
  mode?: string
  rule?: string
  ruleVersion?: string
  modelVersion?: string
  scoreType?: string
  score?: number
  rawScore?: number
  threshold?: number
  asOf?: string
  reasons?: FraudReason[]
  features?: Record<string, number>
  firstTapAt?: string
  secondTapAt?: string
  firstMode?: string
  secondMode?: string
  speedKmh?: number
  ceilingKmh?: number
  refusedTaps?: number
  windowMinutes?: number
  firstAt?: string
  lastAt?: string
}
