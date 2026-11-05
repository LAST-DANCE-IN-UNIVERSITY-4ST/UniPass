"use client"

import React, { useState, useEffect } from "react"
import Link from "next/link"
import { Table, Tag, Tooltip, Button, Select, Spin, Alert } from "antd"
import type { TableColumnsType } from "antd"
import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  FileDoneOutlined,
  EyeOutlined,
  HistoryOutlined,
  CloseCircleOutlined,
} from "@ant-design/icons"
import type { OperatorStatementSummary } from "../../../../types/clearing"
import { formatMoneyVnd, formatDateTime } from "../../lib/clearingFormat"
import { getSettlementStatements } from "../../../../services/clearingService"
import { useTranslation } from "../../../../lib/i18n/i18nContext"

interface StatementsTabProps {
  statements?: OperatorStatementSummary[]
  runId?: string
  currentVersion?: number
}

export function StatementsTab({
  statements = [],
  runId,
  currentVersion = 1,
}: StatementsTabProps) {
  const { t } = useTranslation()
  const [selectedVersion, setSelectedVersion] = useState<number>(currentVersion)
  const [versionStatements, setVersionStatements] = useState<OperatorStatementSummary[]>(statements)
  const [loading, setLoading] = useState(false)

  // Sync when currentVersion or statements prop change
  useEffect(() => {
    setSelectedVersion(currentVersion)
    setVersionStatements(statements)
  }, [currentVersion, statements])

  // Handle version change
  const handleVersionChange = async (ver: number) => {
    setSelectedVersion(ver)
    if (ver === currentVersion) {
      setVersionStatements(statements)
      return
    }
    if (!runId) return

    try {
      setLoading(true)
      const res = await getSettlementStatements(runId, ver)
      setVersionStatements(res)
    } catch {
      setVersionStatements([])
    } finally {
      setLoading(false)
    }
  }

  const isOldVersion = selectedVersion < currentVersion

  const columns: TableColumnsType<OperatorStatementSummary> = [
    {
      title: t("clearing.colStatementNo", { fallback: "Số sao kê" }),
      dataIndex: "statementNo",
      key: "statementNo",
      render: (val: string, record) => (
        <Link
          href={`/statements/${record.operatorStatementId}`}
          className="font-semibold text-primary hover:text-primary-dark hover:underline"
        >
          {val}
        </Link>
      ),
    },
    {
      title: t("clearing.colOperator", { fallback: "Đơn vị vận hành" }),
      dataIndex: "organizationName",
      key: "organizationName",
      render: (val: string, record) => (
        <div>
          <div className="font-semibold text-text">{val || record.organizationCode}</div>
          <div className="text-[11px] text-text-muted">Mã: {record.organizationCode}</div>
        </div>
      ),
    },
    {
      title: t("clearing.colStatus", { fallback: "Trạng thái" }),
      dataIndex: "status",
      key: "status",
      render: (status: string, record) => {
        const s = String(status || record.status || "").toUpperCase().trim()

        if (record.autoConfirmed || s === "AUTO_CONFIRMED") {
          return (
            <Tag icon={<FileDoneOutlined />} className="!bg-teal-50 !text-teal-700 !border-teal-200">
              Tự xác nhận
            </Tag>
          )
        }

        const isConfirmed =
          s === "CONFIRMED" ||
          s === "FINAL" ||
          s === "PAYOUT_SCHEDULED" ||
          s === "PAID" ||
          s === "PARTIALLY_PAID" ||
          Boolean(record.confirmedAt && s !== "DISPUTED" && s !== "SUPERSEDED")

        if (isConfirmed) {
          return (
            <Tag icon={<CheckCircleOutlined />} className="!bg-emerald-50 !text-emerald-700 !border-emerald-200">
              Đã xác nhận
            </Tag>
          )
        }

        if (s === "DISPUTED") {
          return (
            <div>
              <Tag icon={<CloseCircleOutlined />} className="!bg-red-50 !text-red-700 !border-red-200">
                Từ chối / Khiếu nại
              </Tag>
              {record.confirmComment && (
                <div
                  className="text-[11px] text-red-800 mt-1 italic max-w-xs truncate"
                  title={record.confirmComment}
                >
                  Lý do: {record.confirmComment}
                </div>
              )}
            </div>
          )
        }

        if (s === "SUPERSEDED") {
          return (
            <div>
              <Tag className="!bg-gray-100 !text-gray-600 !border-gray-200">
                Đã thay thế (bản cũ)
              </Tag>
              {record.confirmComment && (
                <div
                  className="text-[11px] text-amber-800 mt-1 italic max-w-xs truncate"
                  title={record.confirmComment}
                >
                  Ý kiến / Lý do: {record.confirmComment}
                </div>
              )}
            </div>
          )
        }

        return (
          <Tag icon={<ClockCircleOutlined />} className="!bg-blue-50 !text-blue-700 !border-blue-200">
            Chờ xác nhận
          </Tag>
        )
      },
    },
    {
      title: t("clearing.colGrossRevenue", { fallback: "Doanh thu gốc" }),
      dataIndex: "grossRevenueVnd",
      key: "grossRevenueVnd",
      align: "right",
      render: (val: number) => <span className="font-medium">{formatMoneyVnd(val)}</span>,
    },
    {
      title: t("clearing.colNetRevenue", { fallback: "Thực nhận" }),
      dataIndex: "netPayableVnd",
      key: "netPayableVnd",
      align: "right",
      render: (val?: number, record?: OperatorStatementSummary) => (
        <span className="font-bold text-primary">{formatMoneyVnd(val ?? record?.grossRevenueVnd)}</span>
      ),
    },
    {
      title: t("clearing.colConfirmDeadline", { fallback: "Hạn xác nhận / Thời gian" }),
      dataIndex: "confirmDeadlineAt",
      key: "confirmDeadlineAt",
      render: (val?: string, record?: OperatorStatementSummary) => {
        if (record?.confirmedAt) {
          return (
            <div>
              <span className="text-xs text-text">{formatDateTime(record.confirmedAt)}</span>
              <div className="text-[10px] text-text-muted">Đã phản hồi</div>
            </div>
          )
        }
        return val ? (
          <span className="text-xs text-amber-700 font-medium">{formatDateTime(val)}</span>
        ) : (
          <span className="text-xs text-text-muted">-</span>
        )
      },
    },
    {
      title: t("clearing.colConfirmedBy", { fallback: "Thực hiện bởi" }),
      key: "confirmedBy",
      render: (_, record) => {
        if (record.autoConfirmed || record.status === "AUTO_CONFIRMED") {
          return <span className="text-xs text-teal-600 font-medium">Hệ thống tự động</span>
        }
        if (record.confirmedByName && !/^[0-9a-f-]{36}$/i.test(record.confirmedByName)) {
          return <span className="text-xs text-text font-medium">{record.confirmedByName}</span>
        }
        if (
          record.status === "CONFIRMED" ||
          record.status === "DISPUTED" ||
          record.status === "SUPERSEDED" ||
          record.confirmedAt ||
          record.confirmedBy
        ) {
          const orgLabel = record.organizationName || record.organizationCode || "đơn vị"
          return <span className="text-xs text-text font-medium">Kế toán {orgLabel}</span>
        }
        return <span className="text-xs text-text-muted">-</span>
      },
    },
    {
      title: t("clearing.actionCol", { fallback: "Thao tác" }),
      key: "action",
      align: "center",
      render: (_, record) => (
        <Tooltip title="Xem chi tiết sao kê">
          <Link href={`/statements/${record.operatorStatementId}`}>
            <Button
              type="text"
              icon={<EyeOutlined className="text-primary text-base" />}
              className="hover:!bg-emerald-50 !p-1.5"
            />
          </Link>
        </Tooltip>
      ),
    },
  ]

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm space-y-3">
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
        <div>
          <h3 className="text-sm font-bold text-text m-0">
            Danh sách bảng kê đơn vị {currentVersion >= 2 ? `(Phiên bản V${selectedVersion})` : ""}
          </h3>
          <span className="text-xs text-text-muted">
            {versionStatements.length} bảng kê sao kê của các đơn vị vận hành
          </span>
        </div>

        {/* Version switcher if run has multiple versions */}
        {currentVersion >= 2 && (
          <div className="flex items-center gap-2">
            <HistoryOutlined className="text-text-muted text-xs" />
            <span className="text-xs text-text-muted font-medium">Phiên bản:</span>
            <Select
              size="small"
              value={selectedVersion}
              onChange={handleVersionChange}
              className="min-w-[170px] text-xs"
              options={Array.from({ length: currentVersion }, (_, i) => ({
                value: i + 1,
                label: `Phiên bản V${i + 1}${i + 1 === currentVersion ? " (Hiện tại)" : " (Bản cũ)"}`,
              }))}
            />
          </div>
        )}
      </div>

      {isOldVersion && (
        <Alert
          type="warning"
          showIcon
          message={`Bạn đang xem dữ liệu sao kê của phiên bản cũ V${selectedVersion}`}
          description={`Các bảng kê này đã được thay thế (SUPERSEDED) khi hệ thống tính toán lại kỳ đối soát. Bạn có thể chọn phiên bản V${currentVersion} để xem dữ liệu hiện hành.`}
          className="text-xs"
        />
      )}

      {loading ? (
        <div className="p-8 text-center">
          <Spin size="small" />
          <span className="text-xs text-text-muted ml-2">Đang tải sao kê phiên bản V{selectedVersion}...</span>
        </div>
      ) : (
        <Table<OperatorStatementSummary>
          columns={columns}
          dataSource={versionStatements}
          rowKey="operatorStatementId"
          pagination={false}
          size="middle"
        />
      )}
    </div>
  )
}
