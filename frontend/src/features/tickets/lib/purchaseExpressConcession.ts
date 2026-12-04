import type { EntitlementApplicationDto } from "../../../types/entitlement"

function hasFaceEvidence(row: EntitlementApplicationDto): boolean {
  return (row.evidenceFiles ?? []).some((f) => f.documentType === "FACE_PHOTO")
}

/** Only PRIORITY (reduced price) buys a ticket; FREE holders ride without one (UNI-97, direction a). */
function isPriority(row: EntitlementApplicationDto): boolean {
  return row.entitlementClass === "PRIORITY"
}

function isActiveApproved(row: EntitlementApplicationDto, nowMs: number): boolean {
  return row.approvalStatus === "APPROVED" && (row.validTo == null || new Date(row.validTo).getTime() > nowMs)
}

/**
 * Active APPROVED concession with face on file — express checkout (no wizard steps).
 */
export function pickExpressConcession(
  rows: EntitlementApplicationDto[],
  nowMs: number = Date.now(),
): EntitlementApplicationDto | null {
  const candidates = rows.filter((row) => isPriority(row) && isActiveApproved(row, nowMs) && hasFaceEvidence(row))
  if (candidates.length === 0) return null
  return candidates.sort((a, b) => (b.validFrom ?? "").localeCompare(a.validFrom ?? ""))[0]
}

/** Had concession approval before but none is active now (typically past ValidTo). */
export function hasExpiredConcession(
  rows: EntitlementApplicationDto[],
  nowMs: number = Date.now(),
): boolean {
  const hadApproved = rows.some((row) => isPriority(row) && row.approvalStatus === "APPROVED")
  return hadApproved && pickExpressConcession(rows, nowMs) === null
}