import { Suspense } from "react"

/** The shared layout waits for the session, so this page cannot show instantly (Next 16). */
export const instant = false
import { WalletPanel } from "../../../features/wallet/components/WalletPanel"

export default function WalletPage() {
  return (
    <Suspense fallback={null}>
      <WalletPanel />
    </Suspense>
  )
}
