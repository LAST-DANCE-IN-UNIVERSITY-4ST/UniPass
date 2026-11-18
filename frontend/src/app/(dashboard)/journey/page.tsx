import { Suspense } from "react"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false
import { DirectionsScreen } from "../../../features/journey/components/DirectionsScreen"

export default function JourneyPage() {
  return (
    <Suspense fallback={null}>
      <DirectionsScreen />
    </Suspense>
  )
}
