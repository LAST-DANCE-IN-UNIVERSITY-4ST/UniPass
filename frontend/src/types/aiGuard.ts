/** Transport mode of a Guard model: one model and one team per mode. UNI-97 SPECS Q57, Q70. */
export type GuardMode = "BUS" | "METRO"

/** One version of the AI Guard model in the registry. UNI-97 SPECS Q13, Q33, Q39, Q70. */
export type AiGuardModel = {
  modelId: number
  modelCode: string
  /** BUS or METRO; null for the old single FRAUD_GUARD. */
  mode?: GuardMode | null
  modelVersion: string
  algorithm: "ISOLATION_FOREST" | "RANDOM_FOREST"
  status: "SHADOW" | "ACTIVE" | "RETIRED"
  trainType: "TRAIN" | "RETRAIN"
  parentModelId: number | null
  trainedBy: string | null
  approvedBy: string | null
  approvedAt: string | null
  activatedAt: string | null
  retiredAt: string | null
  scoreType: "PERCENTILE" | "PROBABILITY"
  threshold: number | null
  artifactSha256: string | null
  metrics: string | null
  createdAt: string
}

/** One part of a scoring run: the BUS model, the METRO model, or one of the two rules (cross-mode, card). UNI-97 SPECS Q55, Q57, Q60. */
export type GuardScoringRun = {
  part: string
  modelVersion: string
  scoredCards: number
  threshold: number
  alertsRaised: number
  randomSamples: number
  shadowScored: boolean
}

export type GuardSimulation = {
  mode: GuardMode
  normalCards: number
  fraudCards: number
  seed: number
  alreadyExisted: boolean
}

export type GuardRetrainSuggestion = {
  newLabels: number
  minNewLabels: number
  suggested: boolean
}

/** One quality gate of a promotion (preview for the viewer). */
export type GuardGateCheck = {
  code: string
  title: string
  passed: boolean
  actual: string
  required: string
}

export type GuardDataSummary = {
  simulatedNormal: number
  simulatedFraud: number
  staffLabels: number
}

export type GuardRandomSample = {
  labelId: number
  fareMediumId: string
  sampledAt: string
  features: Record<string, number>
}

/** The numbers of a version's model card the screen shows (test part). */
export type GuardMetricsCard = {
  baselines?: Record<string, { precision?: number; recall?: number; f2?: number }>
  metricsVsParent?: { precision?: number; recall?: number; f2?: number; precisionAtK?: number } | null
  metrics?: {
    tp?: number
    fp?: number
    fn?: number
    tn?: number
    cost?: number
    precision?: number
    recall?: number
    f1?: number
    f2?: number
    prAuc?: number
    precisionAtK?: number
    k?: number
    tauStar?: number
    thresholdSource?: string
    groupRatio?: number | null
  }
  counts?: { nTrain?: number; nValidation?: number; nTest?: number; nFraudTrain?: number; nFraudValidation?: number; nFraudTest?: number; nReference?: number }
  importance?: Record<string, number>
  seed?: number
  trainedAt?: string
  featureOrder?: string[]
  hyperparameters?: Record<string, string | number>
  crossValidationAveragePrecision?: number[]
}
