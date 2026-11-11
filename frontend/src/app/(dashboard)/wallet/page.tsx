"use client"

import { Suspense } from "react"
import { WalletPanel } from "../../../features/wallet/components/WalletPanel"

export default function WalletPage() {
  return (
    <Suspense fallback={null}>
      <WalletPanel />
    </Suspense>
  )
}
