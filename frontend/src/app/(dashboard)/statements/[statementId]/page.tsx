import React, { Suspense } from "react"
import { Spin } from "antd"
import { StatementDetailScreen } from "../../../../features/statements/components/StatementDetailScreen"

export const instant = false

export default function StatementDetailPage() {
  return (
    <Suspense
      fallback={
        <div className="flex flex-col items-center justify-center min-h-[50vh]">
          <Spin size="large" />
          <span className="text-xs text-text-muted mt-3">Đang tải chi tiết bảng kê sao kê...</span>
        </div>
      }
    >
      <StatementDetailScreen />
    </Suspense>
  )
}

