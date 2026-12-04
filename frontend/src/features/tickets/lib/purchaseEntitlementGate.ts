import type { EntitlementApplicationDto } from "../../../types/entitlement"

export type PurchaseEntitlementGate =
  | { action: "confirm" }
  | { action: "face"; passengerEntitlementId: string }
  | { action: "benefit" }

function isActive(row: EntitlementApplicationDto, nowMs: number): boolean {
  return row.approvalStatus === "APPROVED" && (row.validTo == null || new Date(row.validTo).getTime() > nowMs)
}

function pendingNeedsFace(row: EntitlementApplicationDto): boolean {
  if (row.approvalStatus !== "PENDING") return false
  return !(row.evidenceFiles ?? []).some((f) => f.documentType === "FACE_PHOTO")
}

/**
 * After identity is OK: skip benefit when APPROVED or PENDING with face already on file;
 * face step only when PENDING and missing FACE_PHOTO (UNI-90 purchase path).
 */
export function purchaseEntitlementGate(
  rows: EntitlementApplicationDto[],
  nowMs: number = Date.now(),
): PurchaseEntitlementGate {
  if (rows.some((row) => isActive(row, nowMs))) {
    return { action: "confirm" }
  }
  const pending = rows.filter((row) => row.approvalStatus === "PENDING")
  const needFace = pending.find(pendingNeedsFace)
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
): { next: "face"; passengerEntitlementId: string } | { next: "confirm" } {
  const gate = purchaseEntitlementGate(rows, nowMs)
  if (gate.action === "face") {
    return { next: "face", passengerEntitlementId: gate.passengerEntitlementId }
  }
  return { next: "confirm" }
}