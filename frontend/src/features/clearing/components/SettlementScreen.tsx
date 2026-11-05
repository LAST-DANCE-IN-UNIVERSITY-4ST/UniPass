"use client"

import React, { useEffect, useState, useMemo, useCallback } from "react"
import { useRouter } from "next/navigation"
import { App } from "antd"
import { SettlementTaskList, type TaskCounts } from "./SettlementTaskList"
import { SettlementTaskCardList } from "./SettlementTaskCardList"
import {
  SettlementFilterCard,
  type SettlementFilterState,
} from "./SettlementFilterCard"
import { SettlementRunTable } from "./SettlementRunTable"
import { CreateRunModal } from "./CreateRunModal"
import { getSettlementRuns, getSettlementTasks } from "../../../services/clearingService"
import { exportToCsv } from "../lib/exportCsv"
import { formatPeriodMonth, formatDateTime } from "../lib/clearingFormat"
import { extractErrorMessage } from "../lib/clearingErrorMessage"
import type { SettlementRunSummary, SettlementTaskItem } from "../../../types/clearing"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export function SettlementScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const { message } = App.useApp()
  const user = useAuthStore((s) => s.user)
  const canCreate = Boolean(user?.permissions?.includes("SETTLEMENT:RUN") || user?.roles?.includes("CLEARING_OPERATOR"))

  const [runs, setRuns] = useState<SettlementRunSummary[]>([])
  const [tasks, setTasks] = useState<SettlementTaskItem[]>([])
  const [loading, setLoading] = useState(true)
  const [createModalOpen, setCreateModalOpen] = useState(false)
  const [selectedTaskFilter, setSelectedTaskFilter] = useState<string>("all")
  const [filters, setFilters] = useState<SettlementFilterState>({})

  const loadData = useCallback(() => {
    setLoading(true)
    Promise.all([
      getSettlementRuns().catch(() => [] as SettlementRunSummary[]),
      getSettlementTasks().catch(() => [] as SettlementTaskItem[]),
    ])
      .then(([runsData, tasksData]) => {
        setRuns(Array.isArray(runsData) ? runsData : [])
        setTasks(Array.isArray(tasksData) ? tasksData : [])
      })
      .catch((err) => {
        message.error(extractErrorMessage(err, "Không thể tải danh sách kỳ đối soát"))
      })
      .finally(() => {
        setLoading(false)
      })
  }, [message])

  useEffect(() => {
    let cancelled = false
    Promise.all([
      getSettlementRuns().catch(() => [] as SettlementRunSummary[]),
      getSettlementTasks().catch(() => [] as SettlementTaskItem[]),
    ])
      .then(([runsData, tasksData]) => {
        if (!cancelled) {
          setRuns(Array.isArray(runsData) ? runsData : [])
          setTasks(Array.isArray(tasksData) ? tasksData : [])
        }
      })
      .catch((err) => {
        if (!cancelled) {
          message.error(extractErrorMessage(err, "Không thể tải danh sách kỳ đối soát"))
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })

    return () => {
      cancelled = true
    }
  }, [message])

  // Count metrics for the 5 KPI cards (safe for non-array)
  const taskCounts: TaskCounts = useMemo(() => {
    const safeRuns = Array.isArray(runs) ? runs : []
    const safeTasks = Array.isArray(tasks) ? tasks : []

    const pendingApproval = safeRuns.filter((r) => r.status === "PENDING_APPROVAL").length
    const pendingStatement = safeRuns.reduce(
      (acc, r) => acc + Math.max(0, (r.totalStatementsCount ?? 0) - (r.confirmedStatementsCount ?? 0)),
      0
    )
    const disputedStatement = safeRuns.reduce((acc, r) => acc + (r.disputedStatementsCount ?? 0), 0)
    const dueSoon = safeTasks.filter((t) => t.confirmDeadlineAt !== undefined).length
    const completed = safeRuns.filter((r) => r.status === "APPROVED").length

    return {
      pendingApproval,
      pendingStatement,
      disputedStatement,
      dueSoon,
      completed,
    }
  }, [runs, tasks])

  // Filtered runs based on search filter card and task filter
  const filteredRuns = useMemo(() => {
    const safeRuns = Array.isArray(runs) ? runs : []

    return safeRuns.filter((run) => {
      // Filter from KPI task cards
      if (selectedTaskFilter === "pendingApproval" && run.status !== "PENDING_APPROVAL") return false
      if (selectedTaskFilter === "disputedStatement" && (run.disputedStatementsCount ?? 0) === 0) return false
      if (selectedTaskFilter === "completed" && run.status !== "APPROVED") return false

      // Filter from filter card
      if (filters.month) {
        if (!run.periodStart?.startsWith(filters.month)) return false
      }
      if (filters.status && run.status !== filters.status) return false
      if (filters.keyword) {
        const kw = filters.keyword.toLowerCase()
        const matchNo = run.runNo?.toLowerCase().includes(kw)
        if (!matchNo) return false
      }
      return true
    })
  }, [runs, selectedTaskFilter, filters])

  const handleExportCsv = () => {
    const headers = [
      "Mã kỳ",
      "Kỳ đối soát",
      "Phiên bản",
      "Trạng thái",
      "Tổng doanh thu (VND)",
      "Tổng phân bổ (VND)",
      "Trợ giá (VND)",
      "Sao kê đã xác nhận",
      "Tổng sao kê",
      "Tranh chấp",
      "Cập nhật gần nhất",
    ]

    const rows = filteredRuns.map((r) => [
      r.runNo,
      formatPeriodMonth(r.periodStart),
      `V${r.runVersion}`,
      r.status,
      r.totalGrossRevenueVnd ?? 0,
      r.totalNetPayableVnd ?? r.totalGrossRevenueVnd ?? 0,
      r.totalSubsidyVnd ?? 0,
      r.confirmedStatementsCount ?? 0,
      r.totalStatementsCount ?? 0,
      r.disputedStatementsCount ?? 0,
      formatDateTime(r.updatedAt),
    ])

    exportToCsv(`Danh_sach_ky_doi_soat_${new Date().toISOString().slice(0, 10)}`, headers, rows)
  }

  return (
    <div className="w-full space-y-4">
      {/* Top Banner / Header theo form thiết kế Ảnh 1 */}
      <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-emerald-800 via-teal-700 to-emerald-900 text-white p-6 sm:p-8 shadow-md">
        <div className="relative z-10 max-w-2xl">
          <div className="text-xs font-semibold text-emerald-200 uppercase tracking-wider mb-2 flex items-center gap-1.5">
            <span>{t("nav.home", { fallback: "Trang chủ" })}</span>
            <span>&gt;</span>
            <span className="text-white">{t("nav.settlement", { fallback: "Kỳ bù trừ" })}</span>
          </div>
          <h1 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight mb-2">
            {t("clearing.settlementTitle", { fallback: "Chốt kỳ bù trừ" })}
          </h1>
          <p className="text-sm text-emerald-100 font-medium leading-relaxed m-0">
            {t("clearing.settlementSubtitle", {
              fallback: "Quản lý, tính toán và phê duyệt kỳ bù trừ doanh thu vé liên thông Bus – Metro",
            })}
          </p>
        </div>

        {/* Decorative background visual elements */}
        <div className="absolute right-0 bottom-0 top-0 w-1/3 opacity-20 pointer-events-none flex items-center justify-end pr-8">
          <svg className="w-64 h-64 text-white" viewBox="0 0 24 24" fill="currentColor">
            <path d="M4 16c0 .88.39 1.67 1 2.22V20c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-1h8v1c0 .55.45 1 1 1h1c.55 0 1-.45 1-1v-1.78c.61-.55 1-1.34 1-2.22V6c0-3.5-3.58-4-8-4s-8 .5-8 4v10zm3.5 1c-.83 0-1.5-.67-1.5-1.5S6.67 14 7.5 14s1.5.67 1.5 1.5S8.33 17 7.5 17zm9 0c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zm1.5-6H6V6h12v5z" />
          </svg>
        </div>
      </div>

      {/* 5 Thẻ KPI việc cần xử lý */}
      <SettlementTaskList
        counts={taskCounts}
        selectedFilter={selectedTaskFilter}
        onSelectFilter={(key) => setSelectedTaskFilter(key)}
      />

      {/* Danh sách nhiệm vụ cụ thể cần xử lý (M1) */}
      <SettlementTaskCardList
        tasks={tasks}
        loading={loading}
        onReload={loadData}
        showTitle={true}
        compact={true}
      />

      {/* Bộ lọc tìm kiếm */}
      <SettlementFilterCard
        filters={filters}
        onChange={(next) => setFilters(next)}
        onReset={() => setFilters({})}
      />

      {/* Bảng danh sách kỳ */}
      <SettlementRunTable
        runs={filteredRuns}
        loading={loading}
        canCreate={canCreate}
        onCreateClick={() => setCreateModalOpen(true)}
        onExportClick={handleExportCsv}
      />

      {/* Modal mở kỳ mới */}
      <CreateRunModal
        open={createModalOpen}
        onClose={() => setCreateModalOpen(false)}
        onSuccess={(newRunId) => {
          loadData()
          router.push(`/settlement/${newRunId}`)
        }}
      />
    </div>
  )
}
