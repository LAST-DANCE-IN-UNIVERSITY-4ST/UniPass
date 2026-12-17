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
import { PrintReportButton } from "./PrintReportButton"
import { buildRunListReportDoc } from "../lib/runReportDocs"
import { extractErrorMessage } from "../lib/clearingErrorMessage"
import type { SettlementRunSummary, SettlementTaskItem } from "../../../types/clearing"
import { CalculatorOutlined } from "@ant-design/icons"
import { useAuthStore } from "../../../stores/authStore"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { PageHero } from "../../../components/layout/PageHero"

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

      // Filter from filter card — tháng ưu tiên hơn năm
      if (filters.month) {
        if (!run.periodStart?.startsWith(filters.month)) return false
      } else if (filters.year) {
        if (!run.periodStart?.startsWith(filters.year)) return false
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

  return (
    <div className="w-full space-y-4">
      <PageHero
        icon={CalculatorOutlined}
        title={t("clearing.settlementTitle", { fallback: "Chốt kỳ bù trừ" })}
        subtitle={t("clearing.settlementSubtitle", {
          fallback: "Quản lý, tính toán và phê duyệt kỳ bù trừ doanh thu vé liên thông xe buýt – metro",
        })}
      />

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
        printAction={
          <PrintReportButton
            label={t("report.printList", { fallback: "In danh sách" })}
            fileName={`Danh_sach_ky_doi_soat_${new Date().toISOString().slice(0, 10)}`}
            buildDefinition={(meta, tr) => buildRunListReportDoc({ runs: filteredRuns, meta }, tr)}
          />
        }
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
