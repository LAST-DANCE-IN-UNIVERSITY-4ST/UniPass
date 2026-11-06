"use client"

import React from "react"
import { Table } from "antd"
import type { TableColumnsType } from "antd"
import { ArrowUpOutlined, ArrowDownOutlined } from "@ant-design/icons"
import type { ComparisonLineItem, ComparisonOrgItem, SettlementComparison } from "../../../types/clearing"
import { formatMoneyVnd, formatRevenueClass, resolveRouteDisplayName } from "../lib/clearingFormat"

interface VersionComparisonTablesProps {
  comparison: SettlementComparison | null
  fromVersion: number
  toVersion: number
  orgCodeFilter?: string
}

// The two difference tables (per operator, per route) shared by the comparison window and the statement page (UNI-78 Q13).
export function VersionComparisonTables({
  comparison,
  fromVersion,
  toVersion,
  orgCodeFilter,
}: VersionComparisonTablesProps) {
  const filteredOrgs = (comparison?.organizations ?? []).filter((o) => {
    if (!orgCodeFilter) return true
    return (
      o.organizationCode?.toUpperCase() === orgCodeFilter.toUpperCase() ||
      o.organizationName?.toUpperCase().includes(orgCodeFilter.toUpperCase())
    )
  })

  const filteredLines = (comparison?.lines ?? []).filter((l) => {
    if (!orgCodeFilter) return true
    return l.organizationCode?.toUpperCase() === orgCodeFilter.toUpperCase()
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
          orgCode: record.organizationCode,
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
    <div className="space-y-4">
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
  )
}
