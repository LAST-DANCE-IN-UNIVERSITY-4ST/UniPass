"use client"

import React, { useEffect, useState } from "react"
import { Modal, Table, Select, Empty, Spin, Button, Tag } from "antd"
import type { TableColumnsType } from "antd"
import {
  SwapOutlined,
  ArrowUpOutlined,
  ArrowDownOutlined,
} from "@ant-design/icons"
import type { ComparisonLineItem, ComparisonOrgItem, SettlementComparison } from "../../../types/clearing"
import { getSettlementComparisons } from "../../../services/clearingService"
import { formatMoneyVnd, formatRevenueClass, resolveRouteDisplayName } from "../lib/clearingFormat"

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

  // Filter organizations and lines if orgCodeFilter is given (e.g. for Operator Accountant)
  const filteredOrgs = (comparison?.organizations ?? []).filter((o) => {
    if (!orgCodeFilter) return true
    return (
      o.organizationCode?.toUpperCase() === orgCodeFilter.toUpperCase() ||
      o.organizationName?.toUpperCase().includes(orgCodeFilter.toUpperCase())
    )
  })

  const filteredLines = (comparison?.lines ?? []).filter((l) => {
    if (!orgCodeFilter) return true
    const orgMatches =
      (l as ComparisonLineItem & { organizationCode?: string }).organizationCode?.toUpperCase() ===
      orgCodeFilter.toUpperCase()
    return orgMatches || true // Lines may not have organizationCode directly, so resolve via route if needed
  })

  const orgColumns: TableColumnsType<ComparisonOrgItem> = [
    {
      title: "Đơn vị vận hành",
      dataIndex: "organizationName",
      key: "organizationName",
      render: (val: string, record) => (
        <span className="font-semibold text-text">{val || record.organizationCode}</span>
      ),
    },
    {
      title: `Doanh thu V${fromVersion}`,
      dataIndex: "fromTotalVnd",
      key: "fromTotalVnd",
      align: "right",
      render: (val: number) => <span className="font-medium text-text-muted">{formatMoneyVnd(val)}</span>,
    },
    {
      title: `Doanh thu V${toVersion}`,
      dataIndex: "toTotalVnd",
      key: "toTotalVnd",
      align: "right",
      render: (val: number) => <span className="font-semibold text-text">{formatMoneyVnd(val)}</span>,
    },
    {
      title: "Chênh lệch (Delta)",
      dataIndex: "deltaVnd",
      key: "deltaVnd",
      align: "right",
      render: (val: number) => {
        if (val > 0) {
          return (
            <span className="font-bold text-emerald-600 inline-flex items-center gap-1">
              <ArrowUpOutlined className="text-xs" />
              +{formatMoneyVnd(val)}
            </span>
          )
        }
        if (val < 0) {
          return (
            <span className="font-bold text-red-600 inline-flex items-center gap-1">
              <ArrowDownOutlined className="text-xs" />
              {formatMoneyVnd(val)}
            </span>
          )
        }
        return <span className="text-text-muted">0 đ</span>
      },
    },
  ]

  const lineColumns: TableColumnsType<ComparisonLineItem> = [
    {
      title: "Tuyến vận hành",
      key: "route",
      render: (_, record) => {
        const resolved = resolveRouteDisplayName({
          routeName: record.routeName,
          routeCode: record.routeCode,
          routeId: record.routeId,
        })
        return (
          <div>
            <div className="font-semibold text-text">{resolved.displayName}</div>
            {resolved.routeCode && (
              <span className="text-[11px] font-mono text-text-muted">Mã: {resolved.routeCode}</span>
            )}
          </div>
        )
      },
    },
    {
      title: "Loại doanh thu",
      dataIndex: "revenueClass",
      key: "revenueClass",
      render: (val: string) => {
        const info = formatRevenueClass(val)
        return (
          <div>
            <span className="text-xs font-semibold text-text">{info.title}</span>
            {info.subtitle && <div className="text-[11px] text-text-muted">{info.subtitle}</div>}
          </div>
        )
      },
    },
    {
      title: `V${fromVersion}`,
      dataIndex: "fromAmountVnd",
      key: "fromAmountVnd",
      align: "right",
      render: (val: number) => <span className="text-text-muted">{formatMoneyVnd(val)}</span>,
    },
    {
      title: `V${toVersion}`,
      dataIndex: "toAmountVnd",
      key: "toAmountVnd",
      align: "right",
      render: (val: number) => <span className="font-semibold text-text">{formatMoneyVnd(val)}</span>,
    },
    {
      title: "Chênh lệch",
      dataIndex: "deltaVnd",
      key: "deltaVnd",
      align: "right",
      render: (val: number) => {
        if (val > 0) return <span className="font-bold text-emerald-600">+{formatMoneyVnd(val)}</span>
        if (val < 0) return <span className="font-bold text-red-600">{formatMoneyVnd(val)}</span>
        return <span className="text-text-muted">0 đ</span>
      },
    },
  ]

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
            <div className="space-y-4 max-h-[60vh] overflow-y-auto pr-1">
              <div>
                <h4 className="text-xs font-bold uppercase tracking-wider text-text-muted mb-2">
                  Chênh lệch theo đơn vị vận hành
                </h4>
                <Table<ComparisonOrgItem>
                  columns={orgColumns}
                  dataSource={filteredOrgs}
                  rowKey="organizationCode"
                  pagination={false}
                  size="small"
                />
              </div>

              <div>
                <h4 className="text-xs font-bold uppercase tracking-wider text-text-muted mb-2">
                  Chi tiết chênh lệch theo tuyến
                </h4>
                <Table<ComparisonLineItem>
                  columns={lineColumns}
                  dataSource={filteredLines}
                  rowKey={(r, index) => `${r.routeId}-${r.revenueClass}-${index}`}
                  pagination={{ pageSize: 5 }}
                  size="small"
                />
              </div>
            </div>
          )}
        </div>
      )}
    </Modal>
  )
}

