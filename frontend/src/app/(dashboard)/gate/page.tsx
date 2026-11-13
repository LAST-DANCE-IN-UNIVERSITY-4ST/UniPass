import { GateKiosk } from "../../../features/gate/components/GateKiosk"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

/** Staff gate: the simulated AFC gate as a gate screen, entry or exit switch set by staff (UNI-89 Q18 to Q20). */
export default function GatePage() {
  return <GateKiosk />
}
