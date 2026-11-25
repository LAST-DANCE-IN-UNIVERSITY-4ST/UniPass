import type { OperatorStatementSummary, StatementEvidence } from "../../../types/clearing"
import { getOperatorStatement } from "../../../services/clearingService"

/**
 * The evidence files of each statement of a run, by statement id. The run detail does not carry them; the statement detail does,
 * so the print reads each statement once, at the click. A statement that cannot be read prints no files, never a made-up list.
 * Source: .vibe/UNI-98/SPECS.md B14; UNI-78 SPECS Q16.
 */
export async function loadStatementEvidence(statements: OperatorStatementSummary[]): Promise<Record<string, StatementEvidence[]>> {
  const entries = await Promise.all(
    statements.map(async (statement): Promise<[string, StatementEvidence[]]> => {
      const id = String(statement.operatorStatementId)
      try {
        const detail = await getOperatorStatement(id)
        return [id, detail.evidenceFiles ?? []]
      } catch {
        return [id, []]
      }
    })
  )
  return Object.fromEntries(entries)
}
