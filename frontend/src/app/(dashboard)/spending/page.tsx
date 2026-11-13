import { SpendingScreen } from "../../../features/spending/components/SpendingScreen"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

export default function SpendingPage() {
  return <SpendingScreen />
}
