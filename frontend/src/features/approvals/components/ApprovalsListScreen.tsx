"use client"

import React, { useEffect, useState, useMemo, useCallback } from "react"
import Link from "next/link"
import { Table, Input, Select, Button, Tag, Alert, Tooltip } from "antd"
import type { TableColumnsType } from "antd"
import {
  CheckCircleOutlined,
  SearchOutlined,
  ReloadOutlined,
  EyeOutlined,
  SafetyCertificateOutlined,
  ClockCircleOutlined,
  StopOutlined,
} from "@ant-design/icons"
import { getSettlementRuns, getSettlementTasks } from "../../../services/clearingService"
import { formatMoneyVnd, formatPeriodMonth, formatDateTime } from "../../clearing/lib/clearingFormat"
import { extractErrorMessage } from "../../clearing/lib/clearingErrorMessage"
import type { SettlementRunSummary, SettlementTaskItem } from "../../../types/clearing"
import { RunStatusTag } from "../../clearing/components/RunStatusTag"
import { SettlementTaskCardList } from "../../clearing/components/SettlementTaskCardList"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export function ApprovalsListScreen() {
  const { t } = useTranslation()
  const [runs, setRuns] = useState<SettlementRunSummary[]>([])
  const [tasks, setTasks] = useState<SettlementTaskItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const [searchKeyword, setSearchKeyword] = useState("")
  const [statusFilter, setStatusFilter] = useState<string>("ALL")

  const user = useAuthStore((s) => s.user)
  const isClearingApprover = user?.roles?.includes("CLEARING_APPROVER")
  const isRegulatorApprover = user?.roles?.includes("REGULATOR_APPROVER")
  const isFinanceApprover = user?.roles?.includes("FINANCE_APPROVER")

  const loadData = useCallback(() => {
    setLoading(true)
    setError(null)
    Promise.all([
      getSettlementRuns(),
      getSettlementTasks().catch(() => []),
    ])
      .then(([runsData, tasksData]) => {
        setRuns(runsData)
        setTasks(tasksData)
      })
      .catch((err) => {
        setError(extractErrorMessage(err, "Không thể tải danh sách kỳ chờ duyệt"))
      })
      .finally(() => {
        setLoading(false)
      })
  }, [])

  useEffect(() => {
    loadData()
  }, [loadData])

  // Helper: does this run wait for current user's approval?
  const isAwaitingMyApproval = useCallback(
    (run: SettlementRunSummary) => {
      // Maker cannot approve rule
      if (user?.userAccountId && run.calculatedBy && String(user.userAccountId) === String(run.calculatedBy)) {
        return false
      }
      if (isClearingApprover && run.status === "PENDING_APPROVAL") return true
      if ((isRegulatorApprover || isFinanceApprover) && run.status === "LEVEL_1_APPROVED") return true
      return false
    },
    [user, isClearingApprover, isRegulatorApprover, isFinanceApprover]
  )

  // Metrics
  const metrics = useMemo(() => {
    const myPending = runs.filter(isAwaitingMyApproval).length
    const level1Done = runs.filter(
      (r) => r.status === "LEVEL_1_APPROVED" || r.status === "APPROVED"
    ).length
    const fullyApproved = runs.filter((r) => r.status === "APPROVED").length
    const rejected = runs.filter((r) => r.status === "REJECTED").length

    return { myPending, level1Done, fullyApproved, rejected }
  }, [runs, isAwaitingMyApproval])

  // Filtered runs
  const filteredRuns = useMemo(() => {
    return runs.filter((run) => {
      if (statusFilter === "MY_TURN") {
        if (!isAwaitingMyApproval(run)) return false
      } else if (statusFilter !== "ALL" && run.status !== statusFilter) {
        return false
      }

      if (searchKeyword.trim()) {
        const kw = searchKeyword.trim().toLowerCase()
        const matchesRun = run.runNo?.toLowerCase().includes(kw)
        const matchesMonth = formatPeriodMonth(run.periodStart)?.includes(kw)
        if (!matchesRun && !matchesMonth) return false
      }
      return true
    })
  }, [runs, statusFilter, searchKeyword, isAwaitingMyApproval])

  const columns: TableColumnsType<SettlementRunSummary> = [
    {
      title: "Mã kỳ",
      dataIndex: "runNo",
      key: "runNo",
      render: (runNo: string, record) => (
        <Link
          href={`/approvals/${record.settlementRunId}`}
          className="font-bold text-primary hover:underline flex items-center gap-1.5"
        >
          <span>{runNo}</span>
          {isAwaitingMyApproval(record) && (
            <span className="w-2 h-2 rounded-full bg-red-500 inline-block animate-pulse" title="Cần duyệt ngay" />
          )}
        </Link>
      ),
    },
    {
      title: "Tháng đối soát",
      dataIndex: "periodStart",
      key: "periodStart",
      render: (val: string) => <span className="font-semibold text-text">{formatPeriodMonth(val)}</span>,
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
      title: "Loại kỳ",
      key: "subsidy",
      render: (_, record) => {
        const hasSubsidy = record.hasSubsidy || (record.totalSubsidyVnd ?? 0) > 0
        return (
          <span className="text-xs font-medium">
            {hasSubsidy ? (
              <span className="text-amber-800 bg-amber-50 px-2 py-0.5 rounded border border-amber-200">
                Có trợ giá
              </span>
            ) : (
              <span className="text-text-muted">Không trợ giá</span>
            )}
          </span>
        )
      },
    },
    {
      title: "Tổng phân bổ",
      dataIndex: "totalNetPayableVnd",
      key: "totalNetPayableVnd",
      align: "right",
      render: (val?: number, record?: SettlementRunSummary) => (
        <span className="font-bold text-primary">
          {formatMoneyVnd(val ?? record?.totalGrossRevenueVnd)}
        </span>
      ),
    },
    {
      title: "Trạng thái",
      key: "status",
      render: (_, record) => (
        <RunStatusTag status={record.status} disputedCount={record.disputedStatementsCount} />
      ),
    },
    {
      title: "Cấp thẩm định",
      key: "approvalRole",
      render: (_, record) => {
        if (record.status === "PENDING_APPROVAL") {
          return (
            <Tag color="blue" className="!text-xs !font-semibold">
              Cấp 1 — Trung tâm QL&amp;ĐH
            </Tag>
          )
        }
        if (record.status === "LEVEL_1_APPROVED") {
          return (
            <Tag color="purple" className="!text-xs !font-semibold">
              Cấp 2 — Sở GTVT &amp; STC
            </Tag>
          )
        }
        if (record.status === "APPROVED") {
          return (
            <Tag color="green" className="!text-xs !font-semibold">
              Đã chốt &amp; Hoàn tất
            </Tag>
          )
        }
        if (record.status === "REJECTED") {
          return (
            <Tag color="red" className="!text-xs !font-semibold">
              Bị từ chối
            </Tag>
          )
        }
        return <span className="text-xs text-text-muted">Chưa trình duyệt</span>
      },
    },
    {
      title: "Cập nhật gần nhất",
      dataIndex: "updatedAt",
      key: "updatedAt",
      render: (val?: string) => <span className="text-xs text-text-muted">{formatDateTime(val)}</span>,
    },
    {
      title: "Thao tác",
      key: "action",
      align: "center",
      width: 70,
      render: (_, record) => {
        const needsMyApproval = isAwaitingMyApproval(record)
        return (
          <Tooltip title={needsMyApproval ? "Thẩm định & Duyệt" : "Xem chi tiết hồ sơ"}>
            <Link href={`/approvals/${record.settlementRunId}`}>
              <Button
                type="text"
                shape="circle"
                icon={<EyeOutlined className="text-primary text-base" />}
                aria-label={needsMyApproval ? "Thẩm định & Duyệt" : "Xem chi tiết hồ sơ"}
              />
            </Link>
          </Tooltip>
        )
      },
    },
  ]

  return (
    <div className="w-full space-y-5">
      {/* Hero Banner Header */}
      <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-emerald-900 via-teal-800 to-cyan-900 text-white p-6 shadow-md">
        <div className="relative z-10">
          <div className="text-xs font-semibold text-emerald-200 uppercase tracking-wider mb-1 flex items-center gap-1.5">
            <span>{t("nav.home", { fallback: "Trang chủ" })}</span>
            <span>&gt;</span>
            <span className="text-white">{t("nav.approvals", { fallback: "Duyệt bù trừ" })}</span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-black m-0 tracking-tight text-white">
            {t("clearing.approvalsTitle", { fallback: "Phê duyệt kỳ bù trừ doanh thu" })}
          </h1>
          <p className="text-xs sm:text-sm text-emerald-100 mt-1.5 max-w-2xl m-0 leading-relaxed">
            {t("clearing.approvalsSubtitle", {
              fallback:
                "Dành cho Thẩm định Cấp 1 (Trung tâm QL&ĐH), Thẩm định Cấp 2 (Sở Giao thông Vận tải) và Sở Tài chính: kiểm tra tính toàn vẹn số liệu hash, đối soát phân bổ và phê duyệt hoặc từ chối kỳ.",
            })}
          </p>
        </div>
        <div className="absolute right-0 bottom-0 top-0 w-1/3 bg-white/5 skew-x-12 pointer-events-none" />
      </div>

      {/* Task items waiting for approval (M1) */}
      <SettlementTaskCardList
        tasks={tasks}
        loading={loading}
        filterType="APPROVE_RUN"
        onReload={loadData}
        showTitle={true}
        compact={true}
      />

      {/* 4 KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-surface rounded-xl border border-red-200 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-red-50 text-red-600 flex items-center justify-center flex-shrink-0">
            <ClockCircleOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted">Kỳ chờ bạn duyệt</div>
            <div className="text-xl font-black text-red-600 leading-tight mt-0.5">
              {metrics.myPending} kỳ
            </div>
            <div className="text-[11px] text-text-muted mt-0.5">Theo đúng thẩm quyền cấp duyệt</div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-blue-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-blue-50 text-blue-600 flex items-center justify-center flex-shrink-0">
            <SafetyCertificateOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted">Đã duyệt Cấp 1</div>
            <div className="text-xl font-black text-text leading-tight mt-0.5">
              {metrics.level1Done} kỳ
            </div>
            <div className="text-[11px] text-blue-600 mt-0.5">Trung tâm QL&amp;ĐH hoàn tất</div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-emerald-100 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center flex-shrink-0">
            <CheckCircleOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted">Đã phê duyệt chính thức</div>
            <div className="text-xl font-black text-emerald-700 leading-tight mt-0.5">
              {metrics.fullyApproved} kỳ
            </div>
            <div className="text-[11px] text-emerald-600 mt-0.5">Đã khóa số liệu &amp; chốt kỳ</div>
          </div>
        </div>

        <div className="bg-surface rounded-xl border border-gray-200 p-4 shadow-sm flex items-center gap-3.5">
          <div className="w-11 h-11 rounded-lg bg-gray-50 text-gray-600 flex items-center justify-center flex-shrink-0">
            <StopOutlined className="text-xl" />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted">Kỳ bị từ chối</div>
            <div className="text-xl font-black text-gray-700 leading-tight mt-0.5">
              {metrics.rejected} kỳ
            </div>
            <div className="text-[11px] text-text-muted mt-0.5">Yêu cầu tính toán lại</div>
          </div>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="bg-surface rounded-xl border border-border p-4 shadow-sm">
        <div className="grid grid-cols-1 sm:grid-cols-12 gap-3 items-center">
          <div className="sm:col-span-6">
            <Input
              prefix={<SearchOutlined className="text-text-muted" />}
              placeholder="Tìm theo mã kỳ hoặc tháng đối soát..."
              value={searchKeyword}
              onChange={(e) => setSearchKeyword(e.target.value)}
              allowClear
            />
          </div>

          <div className="sm:col-span-5">
            <Select
              className="w-full"
              value={statusFilter}
              onChange={(val) => setStatusFilter(val)}
              options={[
                { value: "ALL", label: "Tất cả kỳ" },
                { value: "MY_TURN", label: "★ Kỳ đang chờ bạn duyệt" },
                { value: "PENDING_APPROVAL", label: "Chờ duyệt Cấp 1" },
                { value: "LEVEL_1_APPROVED", label: "Chờ duyệt Cấp 2" },
                { value: "APPROVED", label: "Đã phê duyệt hoàn tất" },
                { value: "REJECTED", label: "Bị từ chối" },
              ]}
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
          <h3 className="text-sm font-bold text-text m-0">Danh sách các kỳ bù trừ cần thẩm định</h3>
          <span className="text-xs text-text-muted">
            Hiển thị <span className="font-bold text-text">{filteredRuns.length}</span> kỳ
          </span>
        </div>

        {error ? (
          <Alert
            title="Không thể tải danh sách kỳ đối soát"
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
          <Table<SettlementRunSummary>
            columns={columns}
            dataSource={filteredRuns}
            rowKey="settlementRunId"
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
