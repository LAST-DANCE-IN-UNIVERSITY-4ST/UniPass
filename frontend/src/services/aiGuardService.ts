import { apiRequest } from "../lib/api/apiClient"
import type {
  AiGuardModel,
  GuardDataSummary,
  GuardGateCheck,
  GuardMode,
  GuardRandomSample,
  GuardRetrainSuggestion,
  GuardScoringRun,
  GuardSimulation,
} from "../types/aiGuard"

const BASE = "/ai-guard"

/** Every version of the Guard model of one mode, newest first. Needs AI:READ. */
export function listGuardModels(mode: GuardMode): Promise<AiGuardModel[]> {
  return apiRequest<AiGuardModel[]>(`${BASE}/models?mode=${mode}`)
}

/** One version of the Guard model with its model card. Needs AI:READ. */
export function getGuardModel(modelId: number): Promise<AiGuardModel> {
  return apiRequest<AiGuardModel>(`${BASE}/models/${modelId}`)
}

/** Trains a new SHADOW version of one mode with the chosen algorithm. Needs AI:MODEL_TRAIN. */
export function trainGuardModel(mode: GuardMode, algorithm: AiGuardModel["algorithm"]): Promise<AiGuardModel> {
  return apiRequest<AiGuardModel>(`${BASE}/models/train`, { method: "POST", body: { mode, algorithm } })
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

/** Scores every card now with the ACTIVE model of each mode (and the SHADOW ones), then runs the two rules; one result per part. Needs AI:MODEL_TRAIN. */
export function runGuardScoring(): Promise<GuardScoringRun[]> {
  return apiRequest<GuardScoringRun[]>(`${BASE}/scoring-runs`, { method: "POST" })
}

/** Creates the simulated cards of each mode (once per mode). Needs AI:MODEL_TRAIN. */
export function runGuardSimulation(): Promise<GuardSimulation[]> {
  return apiRequest<GuardSimulation[]>(`${BASE}/simulation`, { method: "POST" })
}

/** Newest suggestion whether enough new staff labels exist to Retrain. Needs AI:READ. */
export function getRetrainSuggestion(mode: GuardMode): Promise<GuardRetrainSuggestion> {
  return apiRequest<GuardRetrainSuggestion>(`${BASE}/retrain-suggestion?mode=${mode}`)
}

/** Random cards below the threshold waiting for a label, of one mode or of both. Needs AI:FRAUD_REVIEW. */
export function listRandomSamples(mode?: GuardMode): Promise<GuardRandomSample[]> {
  return apiRequest<GuardRandomSample[]>(mode ? `${BASE}/random-samples?mode=${mode}` : `${BASE}/random-samples`)
}

/** Staff label of one random card: 1 fraud, 0 normal. Needs AI:FRAUD_REVIEW. */
export function labelRandomSample(labelId: number, label: 0 | 1): Promise<void> {
  return apiRequest<void>(`${BASE}/random-samples/${labelId}`, { method: "PUT", body: { label } })
}

/** The six quality gates of a version as the caller would face them now (a preview). Needs AI:READ. */
export function getGuardGates(modelId: number): Promise<GuardGateCheck[]> {
  return apiRequest<GuardGateCheck[]>(`${BASE}/models/${modelId}/gates`)
}

/** How many labelled cards of one mode exist. Needs AI:READ. */
export function getGuardDataSummary(mode: GuardMode): Promise<GuardDataSummary> {
  return apiRequest<GuardDataSummary>(`${BASE}/data-summary?mode=${mode}`)
}

/** Stage code and percent of the Train or Retrain running now; stage IDLE when none. Needs AI:READ. */
export function getTrainProgress(): Promise<{ stage: string; percent: number; running: boolean }> {
  return apiRequest<{ stage: string; percent: number; running: boolean }>(`${BASE}/models/train-progress`)
}
