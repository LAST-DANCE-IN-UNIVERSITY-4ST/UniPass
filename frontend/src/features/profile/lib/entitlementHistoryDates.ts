import type { EntitlementApplicationDto } from "../../../types/entitlement"

/** Earliest evidence upload time for this application (proxy for submit time until API exposes CreatedAt). */
export function entitlementSubmittedAt(row: EntitlementApplicationDto): string | null {
  const files = row.evidenceFiles ?? []
  let earliest: string | null = null
  for (const file of files) {
    if (!file.uploadedAt) continue
    if (!earliest || file.uploadedAt < earliest) earliest = file.uploadedAt
  }
  return earliest
}

/** Sort newest submissions first. */
export function sortEntitlementHistory(rows: EntitlementApplicationDto[]): EntitlementApplicationDto[] {
  return [...rows].sort((a, b) => {
    const at = entitlementSubmittedAt(a) ?? a.reviewedAt ?? a.validFrom ?? ""
    const bt = entitlementSubmittedAt(b) ?? b.reviewedAt ?? b.validFrom ?? ""
    return bt.localeCompare(at)
  })
}