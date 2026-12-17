import type { GateDirection } from "../../../types/network"

export const GATE_DIRECTIONS: readonly GateDirection[] = ["BOARD", "ALIGHT"] as const

/** i18n key for a direction label (vi: Lên / Xuống). Source: demo §4. */
export function directionLabelKey(direction: GateDirection): "gate.directionBoard" | "gate.directionAlight" {
  return direction === "BOARD" ? "gate.directionBoard" : "gate.directionAlight"
}

/** Select option label: the Vietnamese name only; the long code (BRT_01_BEN_XE_YEN_NGHIA) is left out, and shows only when there is no name. UNI-90. */
export function catalogOptionLabel(code: string, name: string): string {
  return name.trim() === "" ? code : name
}
