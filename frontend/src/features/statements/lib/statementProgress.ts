import type {
  OperatorStatementSummary,
  SettlementApproval,
  SettlementRunDetail,
  StatementProgress,
} from "../../../types/clearing"

// Builds the run shape RunProgressSteps reads from the progress the statement API returns (UNI-78 Q8–Q10). No progress, no bar.
export function progressToRun(
  statement: OperatorStatementSummary,
  progress: StatementProgress | undefined
): SettlementRunDetail | null {
  if (!progress) return null

  const runId = statement.settlementRunId ?? ""
  const statements = progress.statements.map((st) => ({
    ...statement,
    ...st,
    runVersion: progress.runVersion,
  })) as OperatorStatementSummary[]
  const approvals = progress.approvals.map((a) => ({
    ...a,
    settlementRunId: runId,
    runVersion: progress.runVersion,
    approvalLevel: a.stepNo === 2 ? "LEVEL_2" : "LEVEL_1",
  })) as SettlementApproval[]

  return {
    settlementRunId: runId,
    runNo: "",
    runType: "REGULAR",
    periodType: "MONTHLY",
    periodStart: "",
    periodEnd: "",
    runVersion: progress.runVersion,
    status: progress.runStatus,
    hasSubsidy: progress.hasSubsidy,
    createdAt: progress.createdAt,
    calculatedAt: progress.calculatedAt,
    statements,
    approvals,
  }
}
