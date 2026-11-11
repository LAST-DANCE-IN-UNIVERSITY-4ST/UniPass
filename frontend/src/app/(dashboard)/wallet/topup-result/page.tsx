import { Suspense } from "react"
import { Skeleton } from "antd"
import { TopUpResultPanel } from "../../../../features/wallet/components/TopUpResultPanel"

/** Where ZaloPay sends the browser back to after the payment page (UNI-79 Q11). */
export default function TopUpResultPage() {
  return (
    <Suspense fallback={<Skeleton active paragraph={{ rows: 3 }} />}>
      <TopUpResultPanel />
    </Suspense>
  )
}
