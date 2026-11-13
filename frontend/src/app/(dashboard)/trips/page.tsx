import { Suspense } from "react"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false
import { TripsScreen } from "../../../features/trips/components/TripsScreen"

export default function TripsPage() {
  return (
    <Suspense fallback={null}>
      <TripsScreen />
    </Suspense>
  )
}
