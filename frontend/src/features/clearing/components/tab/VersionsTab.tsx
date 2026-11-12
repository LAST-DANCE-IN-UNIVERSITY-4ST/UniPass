"use client"

import React, { useEffect, useMemo, useState } from "react"
import Link from "next/link"
import { Table, Select, Empty, Spin, Tag, Tooltip, Button, Alert, Input } from "antd"
import type { TableColumnsType } from "antd"
import {
  SwapOutlined,
  ArrowUpOutlined,
  ArrowDownOutlined,
  HistoryOutlined,
  EyeOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined,
  FileDoneOutlined,
  ClockCircleOutlined,
  FilterOutlined,
  ReloadOutlined,
  SearchOutlined,
} from "@ant-design/icons"
import type {
  ComparisonLineItem,
  ComparisonOrgItem,
  SettlementComparison,
  OperatorStatementSummary,
} from "../../../../types/clearing"
import {
  getSettlementComparisons,
  getSettlementStatements,
} from "../../../../services/clearingService"
import {
  formatMoneyVnd,
  formatRevenueClass,
  resolveRouteDisplayName,
  formatDateTime,
} from "../../lib/clearingFormat"
import { useTranslation } from "../../../../lib/i18n/i18nContext"

interface VersionsTabProps {
  runId: string
  currentVersion: number
}

export function VersionsTab({ runId, currentVersion }: VersionsTabProps) {
  const { t } = useTranslation()

  // State for Version Statements view
  const [selectedStatementVersion, setSelectedStatementVersion] = useState<number>(
    Math.max(1, currentVersion - 1)
  )
  const [versionStatements, setVersionStatements] = useState<OperatorStatementSummary[]>([])
  const [loadingStatements, setLoadingStatements] = useState(false)

  // State for Version Comparison (Delta)
  const [fromVersion, setFromVersion] = useState<number>(Math.max(1, currentVersion - 1))
  const [toVersion, setToVersion] = useState<number>(currentVersion)
  const [comparison, setComparison] = useState<SettlementComparison | null>(null)
  const [loadingComparison, setLoadingComparison] = useState(false)

  // Filters of the route-level delta table (client side)
  const [lineOrg, setLineOrg] = useState<string>("ALL")
  const [lineKeyword, setLineKeyword] = useState("")
  const [lineRevenueClass, setLineRevenueClass] = useState<string>("ALL")
  const [lineDirection, setLineDirection] = useState<string>("ALL")
  const resetLineFilters = () => {
    setLineOrg("ALL")
    setLineKeyword("")
    setLineRevenueClass("ALL")
    setLineDirection("ALL")
  }
  // A new pair of versions starts with no filter
  useEffect(() => {
    resetLineFilters()
  }, [fromVersion, toVersion])

  const filteredLines = useMemo(() => {
    const kw = lineKeyword.trim().toLowerCase()
    return (comparison?.lines ?? []).filter((line) => {
      if (lineOrg !== "ALL" && line.organizationCode !== lineOrg) return false
      if (lineRevenueClass !== "ALL" && line.revenueClass !== lineRevenueClass) return false
      if (lineDirection === "UP" && line.deltaVnd <= 0) return false
      if (lineDirection === "DOWN" && line.deltaVnd >= 0) return false
      if (lineDirection === "SAME" && line.deltaVnd !== 0) return false
      if (kw) {
        const name = resolveRouteDisplayName({
          routeName: line.routeName,
          routeCode: line.routeCode,
          routeId: line.routeId,
        })
        const hay = `${name.displayName} ${name.routeCode}`.toLowerCase()
        if (!hay.includes(kw)) return false
      }
      return true
    })
  }, [comparison, lineOrg, lineKeyword, lineRevenueClass, lineDirection])

  // Load statements for selected version
  useEffect(() => {
    if (!runId) return

    let cancelled = false
    const loadStatements = async () => {
      try {
        setLoadingStatements(true)
        const res = await getSettlementStatements(runId, selectedStatementVersion)
        if (!cancelled) setVersionStatements(res)
      } catch {
        if (!cancelled) setVersionStatements([])
      } finally {
        if (!cancelled) setLoadingStatements(false)
      }
    }

    loadStatements()
    return () => {
      cancelled = true
    }
  }, [runId, selectedStatementVersion])

  // Load delta comparisons between fromVersion and toVersion
  useEffect(() => {
    if (currentVersion < 2 || !runId) return

    let cancelled = false
    const loadComparison = async () => {
      try {
        setLoadingComparison(true)
        const res = await getSettlementComparisons(runId, fromVersion, toVersion)
        if (!cancelled) setComparison(res)
      } catch {
        if (!cancelled) setComparison(null)
      } finally {
        if (!cancelled) setLoadingComparison(false)
      }
    }

    loadComparison()
    return () => {
      cancelled = true
    }
  }, [runId, currentVersion, fromVersion, toVersion])

  const versionOptions = Array.from({ length: currentVersion }, (_, i) => ({
    value: i + 1,
    label: `Phiên bản V${i + 1}${i + 1 === currentVersion ? " (Hiện tại)" : " (Bản cũ)"}`,
  }))

  // Columns for Statement of previous versions
  const statementColumns: TableColumnsType<OperatorStatementSummary> = [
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
        if (record.autoConfirmed || status === "AUTO_CONFIRMED") {
          return (
            <Tag icon={<FileDoneOutlined />} className="!bg-teal-50 !text-teal-700 !border-teal-200">
              Tự xác nhận
            </Tag>
          )
        }
        if (status === "CONFIRMED") {
          return (
            <Tag icon={<CheckCircleOutlined />} className="!bg-emerald-50 !text-emerald-700 !border-emerald-200">
              Đã xác nhận
            </Tag>
          )
        }
        if (status === "DISPUTED") {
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
        if (status === "SUPERSEDED") {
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
      title: t("clearing.colConfirmDeadline", { fallback: "Thời gian phản hồi" }),
      dataIndex: "confirmedAt",
      key: "confirmedAt",
      render: (val?: string) =>
        val ? (
          <span className="text-xs text-text">{formatDateTime(val)}</span>
        ) : (
          <span className="text-xs text-text-muted">-</span>
        ),
    },
    {
      title: t("clearing.colConfirmedBy", { fallback: "Xác nhận / Phản hồi bởi" }),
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
        <Tooltip title="Xem chi tiết sao kê này">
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

  // Columns for Comparison Organizations
  const orgColumns: TableColumnsType<ComparisonOrgItem> = [
    {
      title: t("clearing.colOperator", { fallback: "Đơn vị vận hành" }),
      dataIndex: "organizationCode",
      key: "organizationCode",
      render: (val: string) => <span className="font-semibold text-text">{val}</span>,
    },
    {
      title: `${t("clearing.colGrossRevenue", { fallback: "Doanh thu" })} V${fromVersion}`,
      dataIndex: "fromTotalVnd",
      key: "fromTotalVnd",
      align: "right",
      render: (val: number) => <span className="font-medium text-text-muted">{formatMoneyVnd(val)}</span>,
    },
    {
      title: `${t("clearing.colGrossRevenue", { fallback: "Doanh thu" })} V${toVersion}`,
      dataIndex: "toTotalVnd",
      key: "toTotalVnd",
      align: "right",
      render: (val: number) => <span className="font-semibold text-text">{formatMoneyVnd(val)}</span>,
    },
    {
      title: t("clearing.colDelta", { fallback: "Chênh lệch (Delta)" }),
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

  // Columns for Comparison Lines
  const lineColumns: TableColumnsType<ComparisonLineItem> = [
    {
      title: t("clearing.colRouteOperating", { fallback: "Tuyến vận hành" }),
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
      title: t("clearing.colRevenueClass", { fallback: "Loại doanh thu" }),
      dataIndex: "revenueClass",
      key: "revenueClass",
      render: (val: string) => {
        const info = formatRevenueClass(val)
        return (
          <div>
            <span className="text-xs font-semibold text-text">{info.title}</span>
            {info.subtitle && (
              <div className="text-[11px] text-text-muted">{info.subtitle}</div>
            )}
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
    <div className="space-y-6">
      {/* Phân đoạn 1: Xem chi tiết sao kê của các version trước */}
      <div className="bg-surface rounded-xl border border-border p-4 shadow-sm space-y-3">
        <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <HistoryOutlined className="text-primary text-base" />
            <div>
              <h3 className="text-sm font-bold text-text m-0">
                Bảng kê sao kê theo phiên bản (Lịch sử sao kê)
              </h3>
              <span className="text-xs text-text-muted">
                Xem lại danh sách bảng kê sao kê của từng phiên bản tính toán
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <span className="text-xs text-text-muted font-medium">Chọn phiên bản:</span>
            <Select
              size="small"
              value={selectedStatementVersion}
              onChange={(v) => setSelectedStatementVersion(v)}
              options={versionOptions}
              className="min-w-[170px] text-xs"
            />
          </div>
        </div>

        {selectedStatementVersion < currentVersion && (
          <Alert
            type="info"
            showIcon
            title={`Đang hiển thị bảng kê sao kê của phiên bản V${selectedStatementVersion}`}
            description="Phiên bản cũ đã bị thay đổi thành phiên bản mới do số liệu không khớp hoặc các bên từ chối"
            className="text-xs"
          />
        )}

        {loadingStatements ? (
          <div className="p-8 text-center">
            <Spin size="small" />
            <span className="text-xs text-text-muted ml-2">
              Đang tải danh sách sao kê phiên bản V{selectedStatementVersion}...
            </span>
          </div>
        ) : (
          <Table<OperatorStatementSummary>
            columns={statementColumns}
            dataSource={versionStatements}
            rowKey="operatorStatementId"
            pagination={false}
            size="middle"
          />
        )}
      </div>

      {/* Phân đoạn 2: So sánh chênh lệch giữa hai phiên bản (Delta Comparison) */}
      {currentVersion >= 2 ? (
        <div className="space-y-4">
          <div className="bg-surface rounded-xl border border-border p-4 shadow-sm flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2">
              <SwapOutlined className="text-primary text-base" />
              <span className="font-bold text-sm text-text">So sánh chênh lệch giữa hai phiên bản (Delta)</span>
            </div>

            <div className="flex items-center gap-2">
              <Select
                size="small"
                value={fromVersion}
                onChange={(v) => setFromVersion(v)}
                options={versionOptions}
                className="w-36 text-xs"
              />
              <span className="text-xs text-text-muted font-bold">sang</span>
              <Select
                size="small"
                value={toVersion}
                onChange={(v) => setToVersion(v)}
                options={versionOptions}
                className="w-36 text-xs"
              />
            </div>
          </div>

          {loadingComparison ? (
            <div className="p-12 text-center">
              <Spin size="large" />
            </div>
          ) : (
            <div className="space-y-4">
              <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
                <h4 className="text-xs font-bold uppercase tracking-wider text-text-muted mb-3">
                  Chênh lệch theo đơn vị vận hành
                </h4>
                <Table<ComparisonOrgItem>
                  columns={orgColumns}
                  dataSource={comparison?.organizations ?? []}
                  rowKey="organizationCode"
                  pagination={false}
                  size="middle"
                />
              </div>

              <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
                <h4 className="text-xs font-bold uppercase tracking-wider text-text-muted mb-3">
                  Chênh lệch theo tuyến chi tiết
                </h4>
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-12 gap-3 mb-3 items-end">
                  <div className="lg:col-span-3">
                    <label className="block text-xs font-semibold text-text-muted mb-1.5">
                      {t("clearing.colOperator", { fallback: "Đơn vị vận hành" })}
                    </label>
                    <Select
                      value={lineOrg}
                      onChange={setLineOrg}
                      className="w-full"
                      options={[
                        { value: "ALL", label: "Tất cả đơn vị" },
                        ...(comparison?.organizations ?? []).map((o) => ({
                          value: o.organizationCode,
                          label: o.organizationName || o.organizationCode,
                        })),
                      ]}
                    />
                  </div>
                  <div className="lg:col-span-3">
                    <label className="block text-xs font-semibold text-text-muted mb-1.5">
                      {t("clearing.colRouteOperating", { fallback: "Tuyến vận hành" })}
                    </label>
                    <Input
                      prefix={<SearchOutlined className="text-text-muted" />}
                      placeholder="Tìm theo tên hoặc mã tuyến..."
                      value={lineKeyword}
                      onChange={(e) => setLineKeyword(e.target.value)}
                      allowClear
                    />
                  </div>
                  <div className="lg:col-span-2">
                    <label className="block text-xs font-semibold text-text-muted mb-1.5">
                      {t("clearing.colRevenueClass", { fallback: "Loại doanh thu" })}
                    </label>
                    <Select
                      value={lineRevenueClass}
                      onChange={setLineRevenueClass}
                      className="w-full"
                      options={[
                        { value: "ALL", label: "Tất cả" },
                        { value: "PASS_PRORATA", label: formatRevenueClass("PASS_PRORATA").title },
                        { value: "SINGLE_RIDE", label: formatRevenueClass("SINGLE_RIDE").title },
                      ]}
                    />
                  </div>
                  <div className="lg:col-span-2">
                    <label className="block text-xs font-semibold text-text-muted mb-1.5">
                      {t("clearing.colDelta", { fallback: "Chênh lệch" })}
                    </label>
                    <Select
                      value={lineDirection}
                      onChange={setLineDirection}
                      className="w-full"
                      options={[
                        { value: "ALL", label: "Tất cả" },
                        { value: "UP", label: "Tăng" },
                        { value: "DOWN", label: "Giảm" },
                        { value: "SAME", label: "Không đổi" },
                      ]}
                    />
                  </div>
                  <div className="lg:col-span-2 flex justify-end gap-2">
                    <Button
                      icon={<ReloadOutlined />}
                      onClick={resetLineFilters}
                      className="!border-border hover:!border-primary !text-text-muted hover:!text-text"
                    >
                      {t("clearing.reset", { fallback: "Đặt lại" })}
                    </Button>
                    <Button
                      type="primary"
                      icon={<FilterOutlined />}
                      className="!bg-primary hover:!bg-primary-dark"
                    >
                      {t("clearing.filter", { fallback: "Lọc" })}
                    </Button>
                  </div>
                </div>
                <Table<ComparisonLineItem>
                  columns={lineColumns}
                  dataSource={filteredLines}
                  rowKey={(r, index) => `${r.routeId}-${r.revenueClass}-${index}`}
                  pagination={{ pageSize: 10 }}
                  size="middle"
                />
              </div>
            </div>
          )}
        </div>
      ) : (
        <div className="bg-surface rounded-xl border border-border p-6 shadow-sm text-center">
          <Empty
            image={Empty.PRESENTED_IMAGE_SIMPLE}
            description="Kỳ đối soát hiện ở phiên bản V1. Khi có phiên bản V2 trở lên, hệ thống sẽ mở thêm tính năng so sánh chênh lệch phân bổ giữa các phiên bản."
          />
        </div>
      )}
    </div>
  )
}
