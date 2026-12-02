import { apiRequest } from "../lib/api/apiClient"
import type {
  AiGuardModel,
  GuardDataSummary,
  GuardGateCheck,
  GuardRandomSample,
  GuardRetrainSuggestion,
  GuardScoringRun,
  GuardSimulation,
} from "../types/aiGuard"

const BASE = "/ai-guard"

/** Every version of the Guard model, newest first. Needs AI:READ. */
export function listGuardModels(): Promise<AiGuardModel[]> {
  return apiRequest<AiGuardModel[]>(`${BASE}/models`)
}

/** One version of the Guard model with its model card. Needs AI:READ. */
export function getGuardModel(modelId: number): Promise<AiGuardModel> {
  return apiRequest<AiGuardModel>(`${BASE}/models/${modelId}`)
}

/** Trains a new SHADOW version with the chosen algorithm. Needs AI:MODEL_TRAIN. */
export function trainGuardModel(algorithm: AiGuardModel["algorithm"]): Promise<AiGuardModel> {
  return apiRequest<AiGuardModel>(`${BASE}/models/train`, { method: "POST", body: { algorithm } })
}

/** Learns again from the labels that exist now, keeping the algorithm of the parent. Needs AI:MODEL_TRAIN. */
export function retrainGuardModel(modelId: number): Promise<AiGuardModel> {
  return apiRequest<AiGuardModel>(`${BASE}/models/${modelId}/retrain`, { method: "POST" })
}

/** Puts a SHADOW version in service after the quality gates; a different person than the trainer. Needs AI:MODEL_PROMOTE. */
export function promoteGuardModel(modelId: number): Promise<AiGuardModel> {
  return apiRequest<AiGuardModel>(`${BASE}/models/${modelId}/promote`, { method: "POST" })
}

/** Goes back to a RETIRED version. Needs AI:MODEL_PROMOTE. */
export function rollbackGuardModel(modelId: number): Promise<AiGuardModel> {
  return apiRequest<AiGuardModel>(`${BASE}/models/${modelId}/rollback`, { method: "POST" })
}

/** Scores every card now with the ACTIVE model (and the SHADOW ones). Needs AI:MODEL_TRAIN. */
export function runGuardScoring(): Promise<GuardScoringRun> {
  return apiRequest<GuardScoringRun>(`${BASE}/scoring-runs`, { method: "POST" })
}

/** Creates the simulated cards (once). Needs AI:MODEL_TRAIN. */
export function runGuardSimulation(): Promise<GuardSimulation> {
  return apiRequest<GuardSimulation>(`${BASE}/simulation`, { method: "POST" })
}

/** Newest suggestion whether enough new staff labels exist to Retrain. Needs AI:READ. */
export function getRetrainSuggestion(): Promise<GuardRetrainSuggestion> {
  return apiRequest<GuardRetrainSuggestion>(`${BASE}/retrain-suggestion`)
}

/** Random cards below the threshold waiting for a label. Needs AI:FRAUD_REVIEW. */
export function listRandomSamples(): Promise<GuardRandomSample[]> {
  return apiRequest<GuardRandomSample[]>(`${BASE}/random-samples`)
}

/** Staff label of one random card: 1 fraud, 0 normal. Needs AI:FRAUD_REVIEW. */
export function labelRandomSample(labelId: number, label: 0 | 1): Promise<void> {
  return apiRequest<void>(`${BASE}/random-samples/${labelId}`, { method: "PUT", body: { label } })
}

/** The six quality gates of a version as the caller would face them now (a preview). Needs AI:READ. */
export function getGuardGates(modelId: number): Promise<GuardGateCheck[]> {
  return apiRequest<GuardGateCheck[]>(`${BASE}/models/${modelId}/gates`)
}

/** How many labelled cards exist. Needs AI:READ. */
export function getGuardDataSummary(): Promise<GuardDataSummary> {
  return apiRequest<GuardDataSummary>(`${BASE}/data-summary`)
}

/** Stage code and percent of the Train or Retrain running now; stage IDLE when none. Needs AI:READ. */
export function getTrainProgress(): Promise<{ stage: string; percent: number; running: boolean }> {
  return apiRequest<{ stage: string; percent: number; running: boolean }>(`${BASE}/models/train-progress`)
}
