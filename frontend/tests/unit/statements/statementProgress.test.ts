import { describe, expect, it } from "vitest"
import type { OperatorStatementSummary, StatementProgress } from "../../../src/types/clearing"
import { progressToRun } from "../../../src/features/statements/lib/statementProgress"

const statement = {
  operatorStatementId: "s1",
  statementNo: "CLR-1-TRANSERCO-V1",
  settlementRunId: "run-1",
  organizationId: 1,
  organizationCode: "TRANSERCO",
  organizationName: "Transerco",
  runVersion: 1,
  status: "SUPERSEDED",
  grossRevenueVnd: 0,
} as OperatorStatementSummary

const progress: StatementProgress = {
  runVersion: 2,
  runStatus: "LEVEL_1_APPROVED",
  hasSubsidy: true,
  calculatedAt: "2026-11-01T00:00:00Z",
  statements: [{ organizationCode: "TRANSERCO", organizationName: "Transerco", status: "CONFIRMED", confirmedAt: "2026-11-02T00:00:00Z" }],
  approvals: [{ stepNo: 1, decision: "APPROVED", decidedAt: "2026-11-03T00:00:00Z" }],
}

describe("progressToRun (UNI-78 U1, U2)", () => {
  it("U1 builds the run from the current progress, not from the statement's own version", () => {
    const run = progressToRun(statement, progress)
    expect(run?.runVersion).toBe(2)
    expect(run?.status).toBe("LEVEL_1_APPROVED")
    expect(run?.hasSubsidy).toBe(true)
    expect(run?.statements?.[0].status).toBe("CONFIRMED")
    expect(run?.statements?.[0].runVersion).toBe(2)
    expect(run?.approvals?.[0].approvalLevel).toBe("LEVEL_1")
    expect(run?.approvals?.[0].runVersion).toBe(2)
  })

  it("U2 returns null when the API sent no progress", () => {
    expect(progressToRun(statement, undefined)).toBeNull()
  })
})

