/** Metro electronic flag fall. Opening a wallet ride needs at least this. Source: V18 METRO_ELECTRONIC_2025. Not a fare calculation. */
export const METRO_FLAG_FALL_VND = 8_000

export type QrPassKind = "free" | "priority" | "standard" | "priorityLocked" | "locked"

export function qrPassKind(input: {
  balanceVnd: number | null
  hasPass: boolean
  passIsPriority: boolean
  freeApproved: boolean
  priorityApproved: boolean
}): QrPassKind {
  if (input.freeApproved) return "free"
  if (input.hasPass) return input.passIsPriority || input.priorityApproved ? "priority" : "standard"
  if ((input.balanceVnd ?? 0) >= METRO_FLAG_FALL_VND) return "standard"
  if (input.priorityApproved) return "priorityLocked"
  return "locked"
}

export function qrPassUnlocked(kind: QrPassKind): boolean {
  return kind === "free" || kind === "priority" || kind === "standard"
}
