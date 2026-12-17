import React, { Suspense } from "react"
import { Spin } from "antd"
import { ApprovalsListScreen } from "../../../features/approvals/components/ApprovalsListScreen"

export const instant = false

export default function ApprovalsPage() {
  return (
    <Suspense
      fallback={
        <div className="flex flex-col items-center justify-center min-h-[50vh]">
          <Spin size="large" />
          <span className="text-xs text-text-muted mt-3">Đang tải danh sách kỳ chờ duyệt...</span>
        </div>
      }
    >
      <ApprovalsListScreen />
    </Suspense>
  )
}
