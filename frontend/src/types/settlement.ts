/** `SettlementRunSummaryResponse.java` (UNI-75 Q5, Q6 — reusing Kiên's existing module API, no change on that side). */
export type SettlementRunStatus =
  | "DRAFT"
  | "CALCULATED"
  | "PENDING_APPROVAL"
  | "LEVEL_1_APPROVED"
  | "APPROVED"
  | "REJECTED"
  | "PAYOUT_IN_PROGRESS"
  | "CLOSED"
  | "VOID"

export interface SettlementRunSummary {
  settlementRunId: string
  runNo: string
  runType: string
  periodType: string
  periodStart: string
  periodEnd: string
  runVersion: number
  status: SettlementRunStatus
  totalGrossRevenueVnd: number
  totalNetPayableVnd: number
  calculatedAt: string | null
}

/** `SettlementTaskResponse.java`. */
export interface SettlementTask {
  taskType: "CONFIRM_STATEMENT" | "CALCULATE" | "RECALCULATE" | "SUBMIT" | "APPROVE_RUN"
  settlementRunId: string
  runNo: string
  periodStart: string
  runVersion: number
  runStatus: SettlementRunStatus
  operatorStatementId: string | null
  statementNo: string | null
  confirmDeadlineAt: string | null
}
