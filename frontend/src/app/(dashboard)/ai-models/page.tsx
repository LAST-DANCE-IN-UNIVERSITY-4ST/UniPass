import { AiModelsHub } from "../../../features/aiModels/components/AiModelsHub"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false

export default function AiModelsPage() {
  return <AiModelsHub />
}
