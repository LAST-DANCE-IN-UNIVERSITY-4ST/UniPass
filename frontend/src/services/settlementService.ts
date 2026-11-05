import { apiRequest } from "../lib/api/apiClient"
import type { PageResponse } from "../types/page"
import type { SettlementRunSummary, SettlementTask } from "../types/settlement"

/**
 * Reuses Kiên's existing settlement-run API as-is (no backend change here); this file only adds the frontend calls
 * for the job-scheduling screen UNI-75 asked for. Source: SettlementRunController, SettlementTaskController.
 */
export function listSettlementRuns(page = 0, size = 20): Promise<PageResponse<SettlementRunSummary>> {
  return apiRequest<PageResponse<SettlementRunSummary>>(`/settlement-runs?page=${page}&size=${size}`)
}

/** Opens a new DRAFT run for the given month (yyyy-MM). */
export function createSettlementRun(periodMonth: string): Promise<SettlementRunSummary> {
  return apiRequest<SettlementRunSummary>("/settlement-runs", { method: "POST", body: { periodMonth } })
}

/** Takes a DRAFT run to CALCULATED. Only the run's maker may call this. */
export function calculateSettlementRun(settlementRunId: string): Promise<SettlementRunSummary> {
  return apiRequest<SettlementRunSummary>(`/settlement-runs/${settlementRunId}/calculations`, { method: "POST" })
}

/** Recalculates a CALCULATED or REJECTED run. Only the run's maker may call this. */
export function recalculateSettlementRun(settlementRunId: string): Promise<SettlementRunSummary> {
  return apiRequest<SettlementRunSummary>(`/settlement-runs/${settlementRunId}/recalculations`, { method: "POST" })
}

/** The caller's own pending work (by whichever of CONFIRM_STATEMENT / CALCULATE / RECALCULATE / SUBMIT / APPROVE_RUN permission they hold). */
export function listSettlementTasks(): Promise<SettlementTask[]> {
  return apiRequest<SettlementTask[]>("/settlement-tasks")
}
