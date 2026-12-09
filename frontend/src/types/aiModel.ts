/** Hit rate of rank 1, mean reciprocal rank and NDCG@3 of one ranker on held-out queries. Not money. */
export type RankerMetrics = { top1: number; mrr: number; ndcg3: number }

/** The four rankers a card compares, in the order they are shown. */
export const RANKER_KEYS = ["alwaysFastest", "alwaysCheapest", "handWeights", "learnedModel"] as const
export type RankerKey = (typeof RANKER_KEYS)[number]

/** Extra weight of waiting, walking and transfers for one entitlement code (UNI-91 SPECS 1.56). */
export type EntitlementDelta = { wait: number; walk: number; transfer: number }

/** Split and step limit one training run used (UNI-91 SPECS 1.61). */
export type TrainConfig = {
  trainPercent: number
  testPercent: number
  maxIterations: number
  seed: number
  /** Start and pull of the five common weights; empty on versions trained before they could be chosen (SPECS 1.63). */
  initialBetas?: number[] | null
  l2Common?: number | null
  l2Entitlement?: number | null
}

/** One Newton step of the fit: mean log-likelihood on the training and held-out queries, and the largest weight change (SPECS 1.62). */
export type ConvergencePoint = { iteration: number; trainLogLikelihood: number; testLogLikelihood?: number | null; maxStep: number }

/** Card of one version of the journey-ranking model: dataset and range trained on, weights, held-out numbers (SPECS 1.54, 1.55). LOGIT is the only algorithm. */
export type JourneyModelCard = {
  versionId: string
  versionNo: number
  modelCode: string
  modelVersion: string
  algorithm: "LOGIT"
  /** Empty when the dataset was deleted afterwards. */
  datasetId?: string | null
  datasetName?: string | null
  /** First and last day (Vietnam time) of the range trained on; empty when none. */
  fromDate?: string | null
  toDate?: string | null
  /** Display name; an administrator can change it (SPECS 1.47, 1.55). */
  label: string
  /** A note an administrator wrote, empty when none. */
  description?: string | null
  trainedAt?: string | null
  dataSource: string
  nQueries: number
  nTrain: number
  nTest: number
  entitlementCounts: Record<string, number>
  enoughData: boolean
  warning?: string | null
  betas: Record<string, number>
  deltas: Record<string, EntitlementDelta>
  betaMeaning: Record<string, number>
  testMeanLogLikelihood: number
  metrics: Record<RankerKey, RankerMetrics>
  sensitivity: Record<string, Record<RankerKey, RankerMetrics>>
  note: string
  /** Absent for the base version, which was not trained from this screen. */
  config?: TrainConfig | null
  convergence?: ConvergencePoint[] | null
  iterations?: number
  converged?: boolean
  fitMillis?: number
  active: boolean
  /** True for the base version of the AI image: it cannot be edited or deleted (SPECS 1.55). */
  builtIn: boolean
}

export type DatasetSource = "BUILT_IN" | "REAL" | "SIMULATED" | "UPLOADED"

/** Card of a dataset a model can be trained on (SPECS 1.53). */
export type DatasetCard = {
  datasetId: string
  name: string
  source: DatasetSource
  /** True for the base set of the AI image: it cannot be edited or deleted. */
  builtIn: boolean
  nQueries: number
  nRows: number
  entitlementCounts: Record<string, number>
  enoughData: boolean
  seed?: number | null
  createdAt?: string | null
  note?: string | null
}

/** One journey row of a query as a person reads it (SPECS 1.53). */
export type DatasetRow = {
  queryId: string
  searchedAt?: string | null
  entitlements: string[]
  priority: string
  candidateNo: number
  inVehicleMin: number
  waitMin: number
  walkMin: number
  transfers: number
  fareVnd: number
  probability?: number | null
  chosen: boolean
}

/** One page of the rows of a dataset; `total` is all rows in the date range (SPECS 1.53). */
export type DatasetRowsPage = { items: DatasetRow[]; page: number; size: number; total: number }

/** A day range in Vietnam time, both end days included; an empty end is open (SPECS 1.53, 1.54). */
export type DateRange = { fromDate?: string; toDate?: string }

/** Keeps the rows of queries whose id has the text and whose entitlement codes include the code (SPECS 1.53, Q81). */
export type RowFilter = { query?: string; entitlement?: string }


export type TrainModelRequest = {
  datasetId: string
  trainPercent?: number
  maxIterations?: number
  initialBetas?: number[]
  versionName?: string
  l2Common?: number
  l2Entitlement?: number
} & DateRange

/** The steps of a training run in order (SPECS 1.60). */
export type TrainingStepKey = "LOAD_DATA" | "TRAIN" | "SAVE"
export type TrainingStepState = "PENDING" | "RUNNING" | "DONE" | "FAILED"
export type TrainingProgress = {
  status: "IDLE" | "RUNNING" | "DONE" | "FAILED"
  steps: { key: TrainingStepKey; state: TrainingStepState; millis?: number | null }[]
  versionId?: string | null
  message?: string | null
  trainPercent?: number | null
  maxIterations?: number | null
}

/** The only two things a trained version lets an administrator edit (SPECS 1.55). */
export type UpdateVersionRequest = { label: string; description: string }
