import type { SettlementRunSummary } from "../../../types/clearing"
import { formatPeriodMonth } from "../../clearing/lib/clearingFormat"
import type { ApprovalFilterState } from "../components/ApprovalFilterCard"

/**
 * The runs of the approvals list that match every filter that is set. A month wins over a year (picking a month fills its year).
 * Source: .vibe/UNI-98/SPECS.md section 5d, Q22.
 */
export function filterApprovalRuns(
  runs: SettlementRunSummary[],
  filters: ApprovalFilterState,
  awaitingMyApproval: (run: SettlementRunSummary) => boolean
): SettlementRunSummary[] {
  return runs.filter((run) => {
    if (filters.status === "MY_TURN") {
      if (!awaitingMyApproval(run)) return false
    } else if (filters.status && run.status !== filters.status) {
      return false
    }

    if (filters.month) {
      if (!run.periodStart?.startsWith(filters.month)) return false
    } else if (filters.year && !run.periodStart?.startsWith(filters.year)) {
      return false
    }

    if (filters.version && String(run.runVersion) !== filters.version) return false

    const hasSubsidy = Boolean(run.hasSubsidy) || (run.totalSubsidyVnd ?? 0) > 0
    if (filters.subsidyType === "SUBSIDIZED" && !hasSubsidy) return false
    if (filters.subsidyType === "NON_SUBSIDIZED" && hasSubsidy) return false

    const hasDispute = (run.disputedStatementsCount ?? 0) > 0
    if (filters.disputeType === "HAS_DISPUTE" && !hasDispute) return false
    if (filters.disputeType === "NO_DISPUTE" && hasDispute) return false

    if (filters.keyword?.trim()) {
      const keyword = filters.keyword.trim().toLowerCase()
      const matchesRun = run.runNo?.toLowerCase().includes(keyword)
      const matchesMonth = formatPeriodMonth(run.periodStart)?.includes(keyword)
      if (!matchesRun && !matchesMonth) return false
    }
    return true
  })
}
