import React, { Suspense } from "react"
import { Spin } from "antd"
import { ApprovalDetailScreen } from "../../../../features/approvals/components/ApprovalDetailScreen"

export const instant = false

export default function ApprovalDetailPage() {
  return (
    <Suspense
      fallback={
        <div className="flex flex-col items-center justify-center min-h-[50vh]">
          <Spin size="large" />
          <span className="text-xs text-text-muted mt-3">Đang tải hồ sơ thẩm định kỳ đối soát...</span>
        </div>
      }
    >
      <ApprovalDetailScreen />
    </Suspense>
  )
}

