import { GuardVersionScreen } from "../../../../../features/aiModels/guard/GuardVersionScreen"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

export default function GuardVersionPage() {
  return <GuardVersionScreen />
}
