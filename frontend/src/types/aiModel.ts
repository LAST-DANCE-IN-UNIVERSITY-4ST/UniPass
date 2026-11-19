/** Hit rate of rank 1, mean reciprocal rank and NDCG@3 of one ranker on held-out queries. Not money. */
export type RankerMetrics = { top1: number; mrr: number; ndcg3: number }

/** The four rankers a card compares, in the order they are shown. */
export const RANKER_KEYS = ["alwaysFastest", "alwaysCheapest", "handWeights", "learnedModel"] as const
export type RankerKey = (typeof RANKER_KEYS)[number]

/** The algorithms a model can be trained with (UNI-91 SPECS 1.40). */
export const ALGORITHMS = ["LOGIT", "DECISION_TREE", "RANDOM_FOREST", "GRADIENT_BOOSTING"] as const
export type Algorithm = (typeof ALGORITHMS)[number]

/** The four simulated passenger groups of a simulated dataset (UNI-91 Q44). */
export const GROUPS = ["STUDENT", "OFFICE", "PASS", "SENIOR"] as const
export type PassengerGroup = (typeof GROUPS)[number]

/** Card of one version of the journey-ranking model: algorithm, dataset, weights or importance, held-out numbers (SPECS 1.30, 1.41). */
export type JourneyModelCard = {
  versionId: string
  versionNo: number
  modelCode: string
  modelVersion: string
  algorithm: Algorithm
  datasetId: string
  datasetName: string
  /** Display name set by an administrator, empty when none (SPECS 1.45). */
  label: string
  /** A note set by an administrator, empty when none. */
  description: string
  trainedAt: string
  dataSource: string
  nQueries: number
  nTrain: number
  nTest: number
  groupCounts: Record<string, number>
  enoughData: boolean
  warning?: string | null
  contribAvailable: boolean
  betas: Record<string, number>
  betaMeaning: Record<string, number>
  importance: Record<string, number>
  testMeanLogLikelihood: number
  metrics: Record<RankerKey, RankerMetrics>
  sensitivity: Record<string, Record<RankerKey, RankerMetrics>>
  note: string
  active: boolean
}

export type DatasetSource = "BUILT_IN" | "SIMULATED" | "UPLOADED"

/** Card of a dataset a model can be trained on (SPECS 1.36). */
export type DatasetCard = {
  datasetId: string
  name: string
  source: DatasetSource
  nQueries: number
  nRows: number
  groupCounts: Record<string, number>
  enoughData: boolean
  seed?: number | null
  createdAt: string
  note: string
}

/** One candidate row of a query as a person reads it (SPECS 1.37). */
export type DatasetRow = {
  queryId: string
  group: string
  inVehicleMin: number
  waitMin: number
  walkMin: number
  transfers: number
  fareVnd: number
  chosen: boolean
}

/** One page of the rows of a dataset; `total` is all rows, so the table can page through every one (SPECS 1.37). */
export type DatasetRowsPage = { items: DatasetRow[]; page: number; size: number; total: number }

export type SimulateDatasetRequest = {
  name: string
  nQueries: number
  shares: Record<PassengerGroup, number>
  seed: number
}

export type TrainModelRequest = { datasetId: string; algorithm: Algorithm }

/** The only two things a version lets an administrator edit (SPECS 1.45). */
export type UpdateVersionRequest = { label: string; description: string }
