"use client"

import { Suspense } from "react"
import { TripsScreen } from "../../../features/trips/components/TripsScreen"

export default function TripsPage() {
  return (
    <Suspense fallback={null}>
      <TripsScreen />
    </Suspense>
  )
}
