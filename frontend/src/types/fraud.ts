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

/** One evidence ride of an alert. UNI-97 SPECS Q19, Q26. */
export type FraudEvidenceRide = {
  rideId: number
  rideBusinessDate: string
  roleInAlert: string
}

export type FraudAlertDetailDto = Omit<FraudAlertDto, never> & {
  rides: FraudEvidenceRide[]
}

/** One reason in the explanation JSON written by the AI service (`kind` z or p99). The service sorts by strength and drops it before it answers (api/domain/guard_explain.py), so the screen never receives it. */
export type FraudReason = {
  feature: string
  kind: "z" | "p99"
  value: number
  z?: number
  p99?: number
}

/** The explanation JSON of a model alert, as far as the screen reads it. */
export type FraudExplanation = {
  mode?: string
  rule?: string
  modelVersion?: string
  scoreType?: string
  score?: number
  threshold?: number
  asOf?: string
  reasons?: FraudReason[]
  features?: Record<string, number>
}
