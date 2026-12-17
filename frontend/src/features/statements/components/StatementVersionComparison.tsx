"use client"

import React, { useEffect, useState } from "react"
import { Alert, Empty, Spin } from "antd"
import { SwapOutlined } from "@ant-design/icons"
import type { SettlementComparison } from "../../../types/clearing"
import { getSettlementComparisons } from "../../../services/clearingService"
import { VersionComparisonTables } from "../../clearing/components/VersionComparisonTables"

interface StatementVersionComparisonProps {
  runId: string
  version: number
  orgCode: string
}

// Compares this statement's version with the version right before it, for its own organization (UNI-78 Q13).
export function StatementVersionComparison({ runId, version, orgCode }: StatementVersionComparisonProps) {
  const fromVersion = version - 1
  const [comparison, setComparison] = useState<SettlementComparison | null>(null)
  const [loading, setLoading] = useState(true)
  const [failed, setFailed] = useState(false)

  useEffect(() => {
    let cancelled = false
    getSettlementComparisons(runId, fromVersion, version)
      .then((res) => {
        if (cancelled) return
        setComparison(res)
        setFailed(false)
      })
      .catch(() => {
        if (!cancelled) setFailed(true)
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [runId, fromVersion, version])

  return (
    <div className="bg-surface rounded-xl border border-border p-4 sm:p-5 shadow-sm space-y-3">
      <div className="flex items-center gap-2">
        <SwapOutlined className="text-primary text-base" />
        <h3 className="text-sm font-bold text-text m-0">
          So sánh với phiên bản trước (V{fromVersion} → V{version})
        </h3>
      </div>
      {loading ? (
        <div className="py-8 text-center">
          <Spin />
        </div>
      ) : failed ? (
        <Alert type="warning" showIcon title="Không tải được so sánh giữa hai phiên bản." />
      ) : !comparison || comparison.organizations.length === 0 ? (
        <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Hai phiên bản không có dữ liệu để so sánh." />
      ) : (
        <VersionComparisonTables
          comparison={comparison}
          fromVersion={fromVersion}
          toVersion={version}
          orgCodeFilter={orgCode}
        />
      )}
    </div>
  )
}
