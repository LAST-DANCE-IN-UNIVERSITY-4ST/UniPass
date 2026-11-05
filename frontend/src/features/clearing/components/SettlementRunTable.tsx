"use client"

import React from "react"
import Link from "next/link"
import { Table, Button, Tag, Tooltip } from "antd"
import type { TableColumnsType } from "antd"
import {
  EyeOutlined,
  DownloadOutlined,
  PlusOutlined,
} from "@ant-design/icons"
import type { SettlementRunSummary } from "../../../types/clearing"
import { formatMoneyVnd, formatPeriodMonth, formatDateTime } from "../lib/clearingFormat"
import { RunStatusTag } from "./RunStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"

interface SettlementRunTableProps {
  runs: SettlementRunSummary[]
  loading?: boolean
  canCreate?: boolean
  onCreateClick?: () => void
  onExportClick?: () => void
}

export function SettlementRunTable({
  runs,
  loading = false,
  canCreate = true,
  onCreateClick,
  onExportClick,
}: SettlementRunTableProps) {
  const { t } = useTranslation()

  const columns: TableColumnsType<SettlementRunSummary> = [
    {
      title: t("clearing.colRunNo", { fallback: "Mã kỳ" }),
      dataIndex: "runNo",
      key: "runNo",
      render: (runNo: string, record) => (
        <Link
          href={`/settlement/${record.settlementRunId}`}
          className="font-semibold text-primary hover:underline"
        >
          {runNo}
        </Link>
      ),
    },
    {
      title: t("clearing.colPeriod", { fallback: "Kỳ đối soát" }),
      dataIndex: "periodStart",
      key: "periodStart",
      render: (val: string) => <span className="font-medium">{formatPeriodMonth(val)}</span>,
    },
    {
      title: t("clearing.colVersion", { fallback: "Phiên bản" }),
      dataIndex: "runVersion",
      key: "runVersion",
      render: (version: number) => (
        <span className="inline-block px-2 py-0.5 rounded bg-surface-muted text-xs font-bold text-text-muted">
          V{version}
        </span>
      ),
    },
    {
      title: t("clearing.colRunType", { fallback: "Loại kỳ" }),
      key: "subsidy",
      render: (_, record) => {
        const isSubsidized = (record.totalSubsidyVnd ?? 0) > 0 || record.hasSubsidy
        return isSubsidized ? (
          <Tag className="!bg-emerald-50 !text-emerald-700 !border-emerald-200 !text-xs !font-medium">
            {t("clearing.hasSubsidy", { fallback: "Có trợ giá" })}
          </Tag>
        ) : (
          <Tag className="!bg-gray-100 !text-gray-600 !border-gray-200 !text-xs !font-medium">
            {t("clearing.noSubsidy", { fallback: "Không trợ giá" })}
          </Tag>
        )
      },
    },
    {
      title: t("clearing.colGrossRevenue", { fallback: "Tổng doanh thu" }),
      dataIndex: "totalGrossRevenueVnd",
      key: "totalGrossRevenueVnd",
      align: "right",
      render: (val?: number) => <span className="font-semibold text-text">{formatMoneyVnd(val)}</span>,
    },
    {
      title: t("clearing.colNetRevenue", { fallback: "Tổng phân bổ" }),
      dataIndex: "totalNetPayableVnd",
      key: "totalNetPayableVnd",
      align: "right",
      render: (val?: number, record?: SettlementRunSummary) => {
        const displayVal = val ?? record?.totalGrossRevenueVnd
        return <span className="font-semibold text-text">{formatMoneyVnd(displayVal)}</span>
      },
    },
    {
      title: t("clearing.colStatements", { fallback: "Sao kê" }),
      key: "statements",
      align: "center",
      render: (_, record) => {
        const confirmed = record.confirmedStatementsCount ?? 0
        const total = record.totalStatementsCount ?? 0
        if (total > 0) {
          const allDone = confirmed === total
          return (
            <span
              className={`inline-flex items-center gap-1 text-xs font-semibold px-2 py-0.5 rounded-full ${
                allDone
                  ? "bg-emerald-50 text-emerald-700 border border-emerald-200"
                  : "bg-surface-muted text-text"
              }`}
            >
              {confirmed}/{total}
            </span>
          )
        }
        if (record.status === "DRAFT" || record.status === "CALCULATING") {
          return <span className="text-xs text-text-muted">-</span>
        }
        return <span className="text-xs font-semibold">0/0</span>
      },
    },
    {
      title: t("clearing.colDisputes", { fallback: "Tranh chấp" }),
      dataIndex: "disputedStatementsCount",
      key: "disputedStatementsCount",
      align: "center",
      render: (val?: number) => {
        const count = val ?? 0
        return count > 0 ? (
          <span className="font-bold text-red-600 bg-red-50 px-2 py-0.5 rounded-full text-xs">
            {count}
          </span>
        ) : (
          <span className="text-xs text-text-muted">0</span>
        )
      },
    },
    {
      title: t("clearing.colStatus", { fallback: "Trạng thái" }),
      dataIndex: "status",
      key: "status",
      render: (_, record) => (
        <RunStatusTag status={record.status} disputedCount={record.disputedStatementsCount} />
      ),
    },
    {
      title: t("clearing.colLastUpdated", { fallback: "Cập nhật gần nhất" }),
      key: "updatedAt",
      render: (_, record) => {
        const timeVal = record.updatedAt || record.calculatedAt || record.createdAt
        return <span className="text-xs text-text-muted">{formatDateTime(timeVal)}</span>
      },
    },
    {
      title: t("clearing.actionCol", { fallback: "Thao tác" }),
      key: "action",
      align: "center",
      width: 70,
      render: (_, record) => (
        <Tooltip title="Xem chi tiết kỳ">
          <Link href={`/settlement/${record.settlementRunId}`}>
            <Button
              type="text"
              shape="circle"
              icon={<EyeOutlined className="text-primary text-base" />}
              aria-label="Xem chi tiết kỳ"
            />
          </Link>
        </Tooltip>
      ),
    },
  ]

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 mb-4">
        <div className="flex items-center gap-2">
          {canCreate && (
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={onCreateClick}
              className="!bg-primary hover:!bg-primary-dark !font-semibold"
            >
              Tạo kỳ mới
            </Button>
          )}
        </div>

        <div className="flex items-center gap-2">
          <Button
            icon={<DownloadOutlined />}
            onClick={onExportClick}
            className="!border-border hover:!border-primary text-xs"
          >
            Xuất danh sách
          </Button>
        </div>
      </div>

      <Table<SettlementRunSummary>
        columns={columns}
        dataSource={runs}
        rowKey="settlementRunId"
        loading={loading}
        pagination={{
          pageSize: 10,
          showSizeChanger: true,
          showTotal: (total, range) =>
            t("clearing.paginationDisplay", {
              from: range[0],
              to: range[1],
              total,
              fallback: `Hiển thị ${range[0]}–${range[1]} / ${total} kết quả`,
            }),
          pageSizeOptions: ["5", "10", "20", "50"],
        }}
        scroll={{ x: 1100 }}
      />
    </div>
  )
}

