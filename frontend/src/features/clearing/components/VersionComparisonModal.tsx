"use client"

import React, { useEffect, useState } from "react"
import { Modal, Select, Empty, Spin, Button, Tag } from "antd"
import { SwapOutlined } from "@ant-design/icons"
import type { SettlementComparison } from "../../../types/clearing"
import { getSettlementComparisons } from "../../../services/clearingService"
import { VersionComparisonTables } from "./VersionComparisonTables"

interface VersionComparisonModalProps {
  open: boolean
  onClose: () => void
  runId: string
  currentVersion: number
  orgCodeFilter?: string
  runNo?: string
}

export function VersionComparisonModal({
  open,
  onClose,
  runId,
  currentVersion,
  orgCodeFilter,
  runNo,
}: VersionComparisonModalProps) {
  const [fromVersion, setFromVersion] = useState<number>(Math.max(1, currentVersion - 1))
  const [toVersion, setToVersion] = useState<number>(currentVersion)
  const [comparison, setComparison] = useState<SettlementComparison | null>(null)
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    if (!open || !runId || currentVersion < 2) return

    let cancelled = false
    setLoading(true)
    getSettlementComparisons(runId, fromVersion, toVersion)
      .then((res) => {
        if (!cancelled) setComparison(res)
      })
      .catch(() => {
        if (!cancelled) setComparison(null)
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [open, runId, currentVersion, fromVersion, toVersion])

  const versionOptions = Array.from({ length: currentVersion }, (_, i) => ({
    value: i + 1,
    label: `Phiên bản V${i + 1}`,
  }))

  return (
    <Modal
      open={open}
      onCancel={onClose}
      width={900}
      title={
        <div className="flex items-center gap-2">
          <SwapOutlined className="text-primary text-base" />
          <span className="font-bold text-base text-text">
            So sánh phiên bản {runNo ? `• ${runNo}` : ""}
          </span>
          {orgCodeFilter && (
            <Tag color="cyan" className="!font-semibold">
              Đơn vị: {orgCodeFilter}
            </Tag>
          )}
        </div>
      }
      footer={[
        <Button key="close" onClick={onClose}>
          Đóng
        </Button>,
      ]}
      destroyOnHidden
    >
      {currentVersion < 2 ? (
        <div className="py-8 text-center">
          <Empty
            image={Empty.PRESENTED_IMAGE_SIMPLE}
            description="Kỳ đối soát hiện ở phiên bản đầu tiên (V1). Chưa có phiên bản trước để so sánh."
          />
        </div>
      ) : (
        <div className="space-y-4 py-2">
          {/* Version pickers */}
          <div className="p-3 bg-surface-muted/60 border border-border rounded-xl flex items-center justify-between">
            <span className="text-xs font-semibold text-text">Chọn hai phiên bản đối chiếu:</span>
            <div className="flex items-center gap-2">
              <Select
                value={fromVersion}
                onChange={(v) => setFromVersion(v)}
                options={versionOptions}
                className="w-36"
              />
              <span className="text-xs text-text-muted font-bold">sang</span>
              <Select
                value={toVersion}
                onChange={(v) => setToVersion(v)}
                options={versionOptions}
                className="w-36"
              />
            </div>
          </div>

          {loading ? (
            <div className="py-12 text-center">
              <Spin size="large" />
              <div className="text-xs text-text-muted mt-2">Đang tải chênh lệch giữa hai phiên bản...</div>
            </div>
          ) : (
            <VersionComparisonTables
              comparison={comparison}
              fromVersion={fromVersion}
              toVersion={toVersion}
              orgCodeFilter={orgCodeFilter}
            />
          )}
        </div>
      )}
    </Modal>
  )
}

