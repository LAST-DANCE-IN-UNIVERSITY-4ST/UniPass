import { VersionEvaluationScreen } from "../../../../../features/aiModels/components/VersionEvaluationScreen"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

export default function VersionEvaluationPage() {
  return <VersionEvaluationScreen />
}
