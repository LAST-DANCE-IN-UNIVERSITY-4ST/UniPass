import { describe, expect, it } from "vitest"
import type { SettlementRunSummary } from "../../../src/types/clearing"
import { filterApprovalRuns } from "../../../src/features/approvals/lib/filterRuns"

// UNI-98 TEST.md U14, T37: the filters of the approvals list (SPECS section 5d, Q22).

function run(over: Partial<SettlementRunSummary>): SettlementRunSummary {
  return {
    settlementRunId: "r", runNo: "CLR-0", runType: "REGULAR", periodType: "MONTHLY", periodStart: "2026-10-01", periodEnd: "2026-10-31",
    runVersion: 1, status: "PENDING_APPROVAL", ...over,
  }
}

const october = run({ settlementRunId: "oct", runNo: "CLR-20261001-001", periodStart: "2026-10-01", runVersion: 1, status: "APPROVED" })
const january = run({ settlementRunId: "jan", runNo: "CLR-20260101-001", periodStart: "2026-01-01", runVersion: 2, status: "PENDING_APPROVAL", disputedStatementsCount: 1 })
const september = run({ settlementRunId: "sep", runNo: "CLR-20260901-001", periodStart: "2026-09-01", runVersion: 1, status: "LEVEL_1_APPROVED", hasSubsidy: true, totalSubsidyVnd: 5_000 })
const all = [october, january, september]
const none = () => false
const ids = (runs: SettlementRunSummary[]) => runs.map((r) => r.settlementRunId)

describe("filterApprovalRuns (U14, T37)", () => {
  it("U14 no filter keeps every run", () => {
    expect(ids(filterApprovalRuns(all, {}, none))).toEqual(["oct", "jan", "sep"])
  })

  it("U14 the month keeps the runs of that month; a month wins over a year", () => {
    expect(ids(filterApprovalRuns(all, { month: "2026-09" }, none))).toEqual(["sep"])
    expect(ids(filterApprovalRuns(all, { year: "2026", month: "2026-01" }, none))).toEqual(["jan"])
    expect(ids(filterApprovalRuns(all, { year: "2025" }, none))).toEqual([])
    expect(ids(filterApprovalRuns(all, { year: "2026" }, none))).toEqual(["oct", "jan", "sep"])
  })

  it("U14 the version keeps the runs at that version", () => {
    expect(ids(filterApprovalRuns(all, { version: "2" }, none))).toEqual(["jan"])
  })

  it("U14 the subsidy type tells a subsidised run from one without", () => {
    expect(ids(filterApprovalRuns(all, { subsidyType: "SUBSIDIZED" }, none))).toEqual(["sep"])
    expect(ids(filterApprovalRuns(all, { subsidyType: "NON_SUBSIDIZED" }, none))).toEqual(["oct", "jan"])
  })

  it("U14 the dispute filter follows the number of disputed statements", () => {
    expect(ids(filterApprovalRuns(all, { disputeType: "HAS_DISPUTE" }, none))).toEqual(["jan"])
    expect(ids(filterApprovalRuns(all, { disputeType: "NO_DISPUTE" }, none))).toEqual(["oct", "sep"])
  })

  it("U14 the status keeps one status; 'my turn' keeps the runs the caller may decide now", () => {
    expect(ids(filterApprovalRuns(all, { status: "APPROVED" }, none))).toEqual(["oct"])
    expect(ids(filterApprovalRuns(all, { status: "MY_TURN" }, (r) => r.settlementRunId === "sep"))).toEqual(["sep"])
  })

  it("U14 the keyword finds a run number or a month written 09/2026", () => {
    expect(ids(filterApprovalRuns(all, { keyword: "20260101" }, none))).toEqual(["jan"])
    expect(ids(filterApprovalRuns(all, { keyword: "09/2026" }, none))).toEqual(["sep"])
  })

  it("T37 two filters give the runs that match both, and a filter nobody matches gives an empty list", () => {
    expect(ids(filterApprovalRuns(all, { status: "PENDING_APPROVAL", version: "2" }, none))).toEqual(["jan"])
    expect(ids(filterApprovalRuns(all, { status: "APPROVED", version: "2" }, none))).toEqual([])
  })
})
