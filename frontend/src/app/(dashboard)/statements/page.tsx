import React, { Suspense } from "react"
import { Spin } from "antd"
import { StatementListScreen } from "../../../features/statements/components/StatementListScreen"

export const instant = false

export default function StatementsPage() {
  return (
    <Suspense
      fallback={
        <div className="flex flex-col items-center justify-center min-h-[50vh]">
          <Spin size="large" />
          <span className="text-xs text-text-muted mt-3">Đang tải bảng kê sao kê...</span>
        </div>
      }
    >
      <StatementListScreen />
    </Suspense>
  )
}
