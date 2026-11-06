"use client"

import React, { useEffect, useState, useMemo, useCallback } from "react"
import Link from "next/link"
import { Table, Input, Select, Button, Alert, Tooltip } from "antd"
import type { TableColumnsType } from "antd"
import {
  SearchOutlined,
  ReloadOutlined,
  EyeOutlined,
  ClockCircleOutlined,
  CheckCircleOutlined,
  ExclamationCircleOutlined,
  DollarCircleOutlined,
} from "@ant-design/icons"
import {
  getSettlementRuns,
  getSettlementStatements,
  getSettlementTasks,
} from "../../../services/clearingService"
import { formatMoneyVnd, formatPeriodMonth, formatDateTime } from "../../clearing/lib/clearingFormat"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import type { OperatorStatementSummary, SettlementTaskItem } from "../../../types/clearing"
import { StatementStatusTag } from "./StatementStatusTag"
import { SettlementTaskCardList } from "../../clearing/components/SettlementTaskCardList"
import { useTranslation } from "../../../lib/i18n/i18nContext"

interface StatementRowItem extends OperatorStatementSummary {
  periodMonth?: string
  runNo?: string
}

export function StatementListScreen() {
  const { t } = useTranslation()
  const [statements, setStatements] = useState<StatementRowItem[]>([])
  const [tasks, setTasks] = useState<SettlementTaskItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  // Filters
  const [searchKeyword, setSearchKeyword] = useState("")
  const [statusFilter, setStatusFilter] = useState<string>("ALL")
  const [monthFilter, setMonthFilter] = useState<string>("ALL")

  const loadData = useCallback(() => {
    setLoading(true)
    setError(null)

    Promise.all([
      getSettlementRuns(),
      getSettlementTasks().catch(() => []),
    ])
      .then(async ([runs, tasksData]) => {
        setTasks(tasksData)

        // For each run visible to accountant, load its statements
        const allStatements: StatementRowItem[] = []
        for (const run of runs) {
          try {
            // Every version of the run, newest first, so an operator also reads the earlier statements (UNI-78 Q11)
            for (let version = run.runVersion; version >= 1; version--) {
              const stList = await getSettlementStatements(run.settlementRunId, version)
              for (const st of stList) {
                allStatements.push({
                  ...st,
                  periodMonth: formatPeriodMonth(run.periodStart),
                  runNo: run.runNo,
                  settlementRunId: run.settlementRunId,
                })
              }
            }
          } catch {
            // continue
          }
        }

        setStatements(allStatements)
      })
      .catch((err) => {
        setError(extractErrorMessage(err, "Không thể tải danh sách sao kê"))
      })
      .finally(() => {
        setLoading(false)
      })
  }, [])

  useEffect(() => {
    loadData()
  }, [loadData])

  // KPI Metrics
  const metrics = useMemo(() => {
    // Replaced (SUPERSEDED) statements are history: they do not count in the totals (UNI-78 Q12)
    const current = statements.filter((s) => s.status !== "SUPERSEDED")
    const pending = current.filter(
      (s) => s.status === "DRAFT" && !s.confirmedAt
    ).length
    const confirmed = current.filter(
      (s) =>
        s.status === "CONFIRMED" ||
        s.status === "AUTO_CONFIRMED" ||
        s.status === "FINAL" ||
        Boolean(s.confirmedAt && s.status !== "DISPUTED" && s.status !== "SUPERSEDED")
    ).length
    const disputed = current.filter((s) => s.status === "DISPUTED").length
    const totalRevenue = current.reduce(
      (acc, s) => acc + (s.netPayableVnd ?? s.grossRevenueVnd ?? 0),
      0
    )

    return { pending, confirmed, disputed, totalRevenue }
  }, [statements])

  // Filtered rows
  const filteredRows = useMemo(() => {
    return statements.filter((row) => {
      if (statusFilter !== "ALL" && row.status !== statusFilter) return false
      if (monthFilter !== "ALL" && row.periodMonth !== monthFilter) return false

      if (searchKeyword.trim()) {
        const kw = searchKeyword.trim().toLowerCase()
        const matchesNo = row.statementNo?.toLowerCase().includes(kw)
        const matchesRun = row.runNo?.toLowerCase().includes(kw)
        const matchesOrg = row.organizationName?.toLowerCase().includes(kw)
        if (!matchesNo && !matchesRun && !matchesOrg) return false
      }
      return true
    })
  }, [statements, statusFilter, monthFilter, searchKeyword])

  // Unique months for filter dropdown
  const monthOptions = useMemo(() => {
    const set = new Set<string>()
    statements.forEach((s) => {
      if (s.periodMonth) set.add(s.periodMonth)
    })
    return Array.from(set).map((m) => ({ value: m, label: `Tháng ${m}` }))
  }, [statements])

  const columns: TableColumnsType<StatementRowItem> = [
    {
      title: "Số sao kê",
      dataIndex: "statementNo",
      key: "statementNo",
      render: (val: string, record) => (
        <Link
          href={`/statements/${record.operatorStatementId}`}
          className="font-bold text-primary hover:text-primary-dark hover:underline"
        >
          {val}
        </Link>
      ),
    },
    {
      title: "Kỳ đối soát",
      key: "period",
      render: (_, record) => (
        <div>
          <span className="font-semibold text-text">{record.periodMonth || "—"}</span>
          <div className="text-[11px] text-text-muted">{record.runNo}</div>
        </div>
      ),
    },
    {
      title: "Phiên bản",
      dataIndex: "runVersion",
      key: "runVersion",
      align: "center",
      render: (val: number) => (
        <span className="font-mono text-xs font-bold bg-surface-muted px-2 py-0.5 rounded border border-border/60">
          V{val}
        </span>
      ),
    },
    {
      title: "Đơn vị vận hành",
      dataIndex: "organizationName",
      key: "organizationName",
      render: (val: string, record) => (
        <span className="text-xs font-semibold text-text">{val || record.organizationCode}</span>
      ),
    },
    {
      title: "Doanh thu gốc",
      dataIndex: "grossRevenueVnd",
      key: "grossRevenueVnd",
      align: "right",
      render: (val: number) => <span className="font-medium text-text">{formatMoneyVnd(val)}</span>,
    },
    {
      title: "Thực nhận",
      key: "netPayableVnd",
      align: "right",
      render: (_, record) => (
        <span className="font-bold text-primary">
          {formatMoneyVnd(record.netPayableVnd ?? record.grossRevenueVnd)}
        </span>
      ),
    },
    {
      title: "Trạng thái",
      key: "status",
      render: (_, record) => (
        <StatementStatusTag status={record.status} autoConfirmed={record.autoConfirmed} />
      ),
    },
    {
      title: "Hạn phản hồi",
      dataIndex: "confirmDeadlineAt",
      key: "confirmDeadlineAt",
      render: (val?: string, record?: StatementRowItem) => {
        if (record?.status === "CONFIRMED" || record?.status === "AUTO_CONFIRMED") {
          return <span className="text-xs text-text-muted">{formatDateTime(record.confirmedAt)}</span>
        }
        if (!val) return <span className="text-xs text-text-muted">—</span>
        return <span className="text-xs font-medium text-amber-700">{formatDateTime(val)}</span>
      },
    },
    {
      title: "Thao tác",
      key: "action",
      align: "center",
      width: 70,
      render: (_, record) => (
        <Tooltip title={record.status === "DRAFT" ? "Đối soát & Duyệt" : "Xem chi tiết sao kê"}>
          <Link href={`/statements/${record.operatorStatementId}`}>
            <Button
              type="text"
              shape="circle"
              icon={<EyeOutlined className="text-primary text-base" />}
              aria-label="Xem chi tiết sao kê"
            />
          </Link>
        </Tooltip>
      ),
    },
  ]

  return (
    <div className="w-full space-y-5">
      {/* Hero Banner Header */}
      <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-emerald-800 via-emerald-700 to-teal-800 text-white p-6 shadow-md">
        <div className="relative z-10">
          <div className="text-xs font-semibold text-emerald-200 uppercase tracking-wider mb-1 flex items-center gap-1.5">
            <span>{t("nav.home", { fallback: "Trang chủ" })}</span>
            <span>&gt;</span>
            <span className="text-white">{t("nav.statements", { fallback: "Sao kê đơn vị" })}</span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-black m-0 tracking-tight text-white">
            {t("clearing.statementsTitle", { fallback: "Bảng kê sao kê đơn vị vận hành" })}
          </h1>
          <p className="text-xs sm:text-sm text-emerald-100 mt-1.5 max-w-2xl m-0 leading-relaxed">
            {t("clearing.statementsSubtitle", {
              fallback:
                "Dành cho kế toán nhà vận hành Bus & Metro: đối soát cự ly, số lượt lên, xác nhận phân bổ doanh thu hoặc gửi khiếu nại kèm hồ sơ bằng chứng.",
            })}
          </p>
        </div>

        {/* Decorative background shape */}
        <div className="absolute right-0 bottom-0 top-0 w-1/3 bg-white/5 skew-x-12 pointer-events-none" />
      </div>

      {/* Pending Statement Tasks (M1) */}
      <SettlementTaskCardList
        tasks={tasks}
        loading={loading}
        filterType="CONFIRM_STATEMENT"
        onReload={loadData}
        showTitle={true}
        compact={true}
      />

      {/* 4 KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-surface rounded-xl border border-blue-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-blue-50 text-blue-600 flex items-center justify-center flex-shrink-0">
            <ClockCircleOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted">Chờ xác nhận</div>
            <div className="text-xl font-black text-text leading-tight mt-0.5">
              {metrics.pending} bảng kê
            </div>
            <div className="text-[11px] text-blue-600 mt-0.5">Cần đối soát theo hạn</div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-emerald-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center flex-shrink-0">
            <CheckCircleOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted">Đã xác nhận</div>
            <div className="text-xl font-black text-text leading-tight mt-0.5">
              {metrics.confirmed} bảng kê
            </div>
            <div className="text-[11px] text-emerald-600 mt-0.5">Bao gồm tự xác nhận</div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-amber-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-amber-50 text-amber-600 flex items-center justify-center flex-shrink-0">
            <ExclamationCircleOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted">Khiếu nại / Tranh chấp</div>
            <div className="text-xl font-black text-text leading-tight mt-0.5">
              {metrics.disputed} bảng kê
            </div>
            <div className="text-[11px] text-amber-600 mt-0.5">Đã đính kèm bằng chứng</div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-teal-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-teal-50 text-teal-600 flex items-center justify-center flex-shrink-0">
            <DollarCircleOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted">Tổng doanh thu thực nhận</div>
            <div className="text-xl font-black text-primary leading-tight mt-0.5 truncate">
              {formatMoneyVnd(metrics.totalRevenue)}
            </div>
            <div className="text-[11px] text-text-muted mt-0.5">Tất cả các kỳ đối soát</div>
          </div>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
        <div className="grid grid-cols-1 sm:grid-cols-12 gap-3 items-center">
          <div className="sm:col-span-5">
            <Input
              prefix={<SearchOutlined className="text-text-muted" />}
              placeholder="Tìm theo số sao kê, mã kỳ hoặc tên đơn vị..."
              value={searchKeyword}
              onChange={(e) => setSearchKeyword(e.target.value)}
              allowClear
            />
          </div>

          <div className="sm:col-span-3">
            <Select
              className="w-full"
              value={statusFilter}
              onChange={(val) => setStatusFilter(val)}
              options={[
                { value: "ALL", label: "Tất cả trạng thái" },
                { value: "DRAFT", label: "Chờ xác nhận" },
                { value: "CONFIRMED", label: "Đã xác nhận" },
                { value: "AUTO_CONFIRMED", label: "Hệ thống tự xác nhận" },
                { value: "DISPUTED", label: "Khiếu nại / Tranh chấp" },
                { value: "SUPERSEDED", label: "Đã thay thế" },
              ]}
            />
          </div>

          <div className="sm:col-span-3">
            <Select
              className="w-full"
              value={monthFilter}
              onChange={(val) => setMonthFilter(val)}
              options={[{ value: "ALL", label: "Tất cả các tháng" }, ...monthOptions]}
            />
          </div>

          <div className="sm:col-span-1 flex justify-end">
            <Button
              icon={<ReloadOutlined />}
              onClick={loadData}
              title="Tải lại dữ liệu"
              className="!border-border hover:!border-primary"
            />
          </div>
        </div>
      </div>

      {/* Table Data */}
      <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
        <div className="flex items-center justify-between mb-3">
          <h3 className="text-sm font-bold text-text m-0">Danh sách bảng kê sao kê</h3>
          <span className="text-xs text-text-muted">
            Hiển thị <span className="font-bold text-text">{filteredRows.length}</span> kết quả
          </span>
        </div>

        {error ? (
          <Alert
            title="Không thể tải danh sách sao kê"
            description={error}
            type="error"
            showIcon
            action={
              <Button size="small" onClick={loadData}>
                Thử lại
              </Button>
            }
          />
        ) : (
          <Table<StatementRowItem>
            columns={columns}
            dataSource={filteredRows}
            rowKey={(r) => String(r.operatorStatementId)}
            loading={loading}
            pagination={{
              pageSize: 10,
              showSizeChanger: true,
              pageSizeOptions: ["10", "20", "50"],
            }}
            scroll={{ x: 1000 }}
          />
        )}
      </div>
    </div>
  )
}

