import type { EntitlementApplicationDto } from "../../../types/entitlement"

export type PurchaseEntitlementGate =
  | { action: "free" }
  | { action: "confirm" }
  | { action: "face"; passengerEntitlementId: string }
  | { action: "benefit" }

function isActive(row: EntitlementApplicationDto, nowMs: number): boolean {
  return row.approvalStatus === "APPROVED" && (row.validTo == null || new Date(row.validTo).getTime() > nowMs)
}

function rowHasFace(row: EntitlementApplicationDto): boolean {
  return (row.evidenceFiles ?? []).some((file) => file.documentType === "FACE_PHOTO")
}

/** A face already stored on another live application of this account is not asked for again. */
function pendingNeedsFace(row: EntitlementApplicationDto, rows: EntitlementApplicationDto[]): boolean {
  if (row.approvalStatus !== "PENDING" || rowHasFace(row)) return false
  return !rows.some((other) => other.approvalStatus !== "REJECTED" && rowHasFace(other))
}

/** The FREE entitlement in force, for the "you ride free" screen; null when there is none. */
export function activeFreeRow(rows: EntitlementApplicationDto[], nowMs: number = Date.now()): EntitlementApplicationDto | null {
  return rows.find((row) => row.entitlementClass === "FREE" && isActive(row, nowMs)) ?? null
}

/**
 * After identity is OK: skip benefit when APPROVED or PENDING with face already on file;
 * face step only when PENDING and missing FACE_PHOTO (UNI-90 purchase path).
 */
export function purchaseEntitlementGate(
  rows: EntitlementApplicationDto[],
  nowMs: number = Date.now(),
): PurchaseEntitlementGate {
  // FREE holders need no ticket, not even a 0-VND one: they just tap (UNI-97, direction a).
  if (rows.some((row) => row.entitlementClass === "FREE" && isActive(row, nowMs))) {
    return { action: "free" }
  }
  if (rows.some((row) => isActive(row, nowMs))) {
    return { action: "confirm" }
  }
  const pending = rows.filter((row) => row.approvalStatus === "PENDING")
  const needFace = pending.find((row) => pendingNeedsFace(row, rows))
  if (needFace) {
    return { action: "face", passengerEntitlementId: needFace.passengerEntitlementId }
  }
  if (pending.length > 0) {
    return { action: "confirm" }
  }
  return { action: "benefit" }
}

/** After the benefit step (submit or Tiếp tục): face when PENDING still lacks FACE_PHOTO. */
export function resolvePurchaseStepAfterBenefit(
  rows: EntitlementApplicationDto[],
  nowMs: number = Date.now(),
): { next: "face"; passengerEntitlementId: string } | { next: "confirm" } | { next: "free" } {
  const gate = purchaseEntitlementGate(rows, nowMs)
  if (gate.action === "face") {
    return { next: "face", passengerEntitlementId: gate.passengerEntitlementId }
  }
  if (gate.action === "free") return { next: "free" }
  return { next: "confirm" }
}