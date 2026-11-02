import type { GateDirection } from "../../../types/network"

export const GATE_DIRECTIONS: readonly GateDirection[] = ["BOARD", "ALIGHT"] as const

/** i18n key for a direction label (vi: Lên / Xuống). Source: demo §4. */
export function directionLabelKey(direction: GateDirection): "gate.directionBoard" | "gate.directionAlight" {
  return direction === "BOARD" ? "gate.directionBoard" : "gate.directionAlight"
}

/** Select option label: `CODE — name`. Source: UNI-71 U1. */
export function catalogOptionLabel(code: string, name: string): string {
  return `${code} — ${name}`
}
