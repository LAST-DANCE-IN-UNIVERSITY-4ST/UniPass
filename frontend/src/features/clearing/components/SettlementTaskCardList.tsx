"use client"

import React, { useEffect, useState, useMemo, useCallback } from "react"
import Link from "next/link"
import { Tag, Button, Empty, Spin } from "antd"
import {
  ClockCircleOutlined,
  CalculatorOutlined,
  ReloadOutlined,
  SendOutlined,
  AuditOutlined,
  ArrowRightOutlined,
  SyncOutlined,
} from "@ant-design/icons"
import { getSettlementTasks } from "../../../services/clearingService"
import { formatPeriodMonth } from "../lib/clearingFormat"
import { extractErrorMessage } from "../lib/clearingErrorMessage"
import type { SettlementTaskItem, TaskType } from "../../../types/clearing"
import { useTranslation } from "../../../lib/i18n/i18nContext"

interface SettlementTaskCardListProps {
  tasks?: SettlementTaskItem[]
  loading?: boolean
  filterType?: TaskType | "ALL"
  onReload?: () => void
  showTitle?: boolean
  compact?: boolean
}

function calculateTimeRemaining(deadlineStr?: string) {
  if (!deadlineStr) return { expired: false, text: "Không có hạn" }
  const deadline = new Date(deadlineStr).getTime()
  const now = Date.now()
  const diff = deadline - now

  if (diff <= 0) {
    return { expired: true, text: "Đang tự xác nhận (quá hạn)" }
  }

  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  const hours = Math.floor((diff % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60))
  const minutes = Math.floor((diff % (1000 * 60 * 60)) / (1000 * 60))

  if (days > 0) {
    return { expired: false, text: `Còn ${days} ngày ${hours} giờ` }
  }
  if (hours > 0) {
    return { expired: false, text: `Còn ${hours} giờ ${minutes} phút` }
  }
  return { expired: false, text: `Còn ${minutes} phút` }
}

export function SettlementTaskCardList({
  tasks: initialTasks,
  loading: initialLoading,
  filterType = "ALL",
  onReload,
  showTitle = true,
  compact = false,
}: SettlementTaskCardListProps) {
  const { t } = useTranslation()
  const [tasks, setTasks] = useState<SettlementTaskItem[]>(initialTasks ?? [])
  const [loading, setLoading] = useState(initialLoading ?? false)
  const [error, setError] = useState<string | null>(null)
  const [, setTick] = useState(0)

  // Update clock every minute for countdown accuracy
  useEffect(() => {
    const timer = setInterval(() => setTick((v) => v + 1), 60000)
    return () => clearInterval(timer)
  }, [])

  const loadTasks = useCallback(() => {
    if (initialTasks !== undefined) {
      onReload?.()
      return
    }
    setLoading(true)
    setError(null)
    getSettlementTasks()
      .then((data) => setTasks(Array.isArray(data) ? data : []))
      .catch((err) => setError(extractErrorMessage(err, "Không thể tải danh sách việc cần xử lý")))
      .finally(() => setLoading(false))
  }, [initialTasks, onReload])

  useEffect(() => {
    if (initialTasks !== undefined) {
      setTasks(initialTasks)
      if (initialLoading !== undefined) setLoading(initialLoading)
    } else {
      loadTasks()
    }
  }, [initialTasks, initialLoading, loadTasks])

  const filteredTasks = useMemo(() => {
    if (!Array.isArray(tasks)) return []
    if (filterType === "ALL") return tasks
    return tasks.filter((t) => t.taskType === filterType)
  }, [tasks, filterType])

  const renderTaskCard = (task: SettlementTaskItem, index: number) => {
    const monthFormatted = formatPeriodMonth(task.periodStart, task.runNo)

    switch (task.taskType) {
      case "CONFIRM_STATEMENT": {
        const timeInfo = calculateTimeRemaining(task.confirmDeadlineAt)
        const targetUrl = task.operatorStatementId ? `/statements/${task.operatorStatementId}` : "/statements"

        return (
          <div
            key={`task-stmt-${task.operatorStatementId || index}`}
            className="p-3.5 bg-surface rounded-xl border border-blue-200/90 hover:border-blue-400 transition-all shadow-xs flex flex-col justify-between"
          >
            <div>
              <div className="flex items-center justify-between gap-2 mb-1.5">
                <Tag color="blue" icon={<ClockCircleOutlined />} className="!text-[11px] !font-bold">
                  Xác nhận sao kê
                </Tag>
                <span
                  className={`text-xs font-semibold px-2 py-0.5 rounded-full ${
                    timeInfo.expired
                      ? "bg-red-50 text-red-600 border border-red-200"
                      : "bg-amber-50 text-amber-700 border border-amber-200"
                  }`}
                >
                  {timeInfo.text}
                </span>
              </div>

              <div className="font-bold text-text text-sm">
                Bảng kê: <span className="text-primary">{task.statementNo || "Chưa có mã"}</span>
              </div>
              <div className="text-xs text-text-muted mt-0.5">
                Kỳ: <span className="font-semibold text-text">{task.runNo}</span> (Tháng {monthFormatted}) • Bản V{task.runVersion}
              </div>
              {task.organizationCode && (
                <div className="text-xs text-text-muted mt-0.5">
                  Đơn vị: <span className="font-semibold text-text">{task.organizationCode}</span>
                </div>
              )}
            </div>

            <div className="mt-3 pt-2.5 border-t border-border/60 flex items-center justify-between">
              <span className="text-[11px] text-text-muted">Hạn: {task.confirmDeadlineAt?.slice(0, 16) || "—"}</span>
              <Link
                href={targetUrl}
                className="inline-flex items-center gap-1 text-xs font-bold text-primary hover:text-primary-dark"
              >
                <span>Đối soát &amp; Duyệt</span>
                <ArrowRightOutlined className="text-[10px]" />
              </Link>
            </div>
          </div>
        )
      }

      case "CALCULATE": {
        const targetUrl = `/settlement/${task.settlementRunId}`
        return (
          <div
            key={`task-calc-${task.settlementRunId || index}`}
            className="p-3.5 bg-surface rounded-xl border border-purple-200/90 hover:border-purple-400 transition-all shadow-xs flex flex-col justify-between"
          >
            <div>
              <div className="flex items-center justify-between gap-2 mb-1.5">
                <Tag color="purple" icon={<CalculatorOutlined />} className="!text-[11px] !font-bold">
                  Kỳ mới cần tính
                </Tag>
                <Tag className="!text-[11px]">Bản nháp</Tag>
              </div>

              <div className="font-bold text-text text-sm">
                Kỳ bù trừ tháng {monthFormatted}
              </div>
              <div className="text-xs text-text-muted mt-0.5">
                Mã kỳ: <span className="font-semibold text-text">{task.runNo}</span> • Phiên bản: V{task.runVersion}
              </div>
              <div className="text-xs text-purple-700 mt-1 font-medium">
                Kỳ vừa mở, chưa tính toán phân bổ doanh thu và sao kê.
              </div>
            </div>

            <div className="mt-3 pt-2.5 border-t border-border/60 flex items-center justify-end">
              <Link
                href={targetUrl}
                className="inline-flex items-center gap-1 text-xs font-bold text-purple-700 hover:text-purple-900"
              >
                <span>Xem &amp; Tính kỳ</span>
                <ArrowRightOutlined className="text-[10px]" />
              </Link>
            </div>
          </div>
        )
      }

      case "RECALCULATE": {
        const targetUrl = `/settlement/${task.settlementRunId}`
        return (
          <div
            key={`task-recalc-${task.settlementRunId || index}`}
            className="p-3.5 bg-surface rounded-xl border border-amber-300/90 hover:border-amber-400 bg-amber-50/20 transition-all shadow-xs flex flex-col justify-between"
          >
            <div>
              <div className="flex items-center justify-between gap-2 mb-1.5">
                <Tag color="warning" icon={<ReloadOutlined />} className="!text-[11px] !font-bold">
                  Yêu cầu tính lại
                </Tag>
                <Tag color="red" className="!text-[11px]">Cần xử lý</Tag>
              </div>

              <div className="font-bold text-text text-sm">
                Kỳ {task.runNo} (Tháng {monthFormatted})
              </div>
              <div className="text-xs text-text-muted mt-0.5">
                Phiên bản hiện tại: <span className="font-bold text-text">V{task.runVersion}</span>
              </div>
              <div className="text-xs text-amber-800 mt-1 font-medium">
                Có sao kê bị từ chối hoặc kỳ bị cấp thẩm định từ chối. Cần tạo phiên bản V{task.runVersion + 1}.
              </div>
            </div>

            <div className="mt-3 pt-2.5 border-t border-border/60 flex items-center justify-end">
              <Link
                href={targetUrl}
                className="inline-flex items-center gap-1 text-xs font-bold text-amber-800 hover:text-amber-950"
              >
                <span>Xử lý &amp; Tính lại</span>
                <ArrowRightOutlined className="text-[10px]" />
              </Link>
            </div>
          </div>
        )
      }

      case "SUBMIT": {
        const targetUrl = `/settlement/${task.settlementRunId}`
        const autoStmts = task.autoConfirmedStatementNos ?? []

        return (
          <div
            key={`task-sub-${task.settlementRunId || index}`}
            className="p-3.5 bg-surface rounded-xl border border-emerald-200/90 hover:border-emerald-400 transition-all shadow-xs flex flex-col justify-between"
          >
            <div>
              <div className="flex items-center justify-between gap-2 mb-1.5">
                <Tag color="success" icon={<SendOutlined />} className="!text-[11px] !font-bold">
                  Sẵn sàng trình duyệt
                </Tag>
                <Tag color="green" className="!text-[11px]">Đã đủ sao kê</Tag>
              </div>

              <div className="font-bold text-text text-sm">
                Kỳ {task.runNo} (Tháng {monthFormatted})
              </div>
              <div className="text-xs text-text-muted mt-0.5">
                Phiên bản: <span className="font-bold text-text">V{task.runVersion}</span> • Mọi sao kê đã được xác nhận
              </div>

              {autoStmts.length > 0 && (
                <div className="text-[11px] text-teal-700 bg-teal-50 p-1.5 rounded mt-1.5 border border-teal-200 font-medium">
                  Hệ thống tự xác nhận: {autoStmts.join(", ")}
                </div>
              )}
            </div>

            <div className="mt-3 pt-2.5 border-t border-border/60 flex items-center justify-end">
              <Link
                href={targetUrl}
                className="inline-flex items-center gap-1 text-xs font-bold text-emerald-700 hover:text-emerald-900"
              >
                <span>Kiểm tra &amp; Trình duyệt</span>
                <ArrowRightOutlined className="text-[10px]" />
              </Link>
            </div>
          </div>
        )
      }

      case "APPROVE_RUN": {
        const targetUrl = `/approvals/${task.settlementRunId}`
        const autoStmts = task.autoConfirmedStatementNos ?? []

        return (
          <div
            key={`task-app-${task.settlementRunId || index}`}
            className="p-3.5 bg-surface rounded-xl border border-red-200/90 hover:border-red-400 transition-all shadow-xs flex flex-col justify-between"
          >
            <div>
              <div className="flex items-center justify-between gap-2 mb-1.5">
                <Tag color="red" icon={<AuditOutlined />} className="!text-[11px] !font-bold">
                  Chờ bạn thẩm định
                </Tag>
                <span className="w-2 h-2 rounded-full bg-red-500 animate-pulse" />
              </div>

              <div className="font-bold text-text text-sm">
                Kỳ {task.runNo} (Tháng {monthFormatted})
              </div>
              <div className="text-xs text-text-muted mt-0.5">
                Phiên bản: <span className="font-bold text-text">V{task.runVersion}</span>
              </div>

              {autoStmts.length > 0 && (
                <div className="text-[11px] text-amber-800 bg-amber-50 p-1.5 rounded mt-1.5 border border-amber-200 font-medium">
                  Lưu ý: Có {autoStmts.length} sao kê do hệ thống tự xác nhận ({autoStmts.join(", ")})
                </div>
              )}
            </div>

            <div className="mt-3 pt-2.5 border-t border-border/60 flex items-center justify-end">
              <Link
                href={targetUrl}
                className="inline-flex items-center gap-1 text-xs font-bold text-red-600 hover:text-red-800"
              >
                <span>Thẩm định ngay</span>
                <ArrowRightOutlined className="text-[10px]" />
              </Link>
            </div>
          </div>
        )
      }

      default:
        return null
    }
  }

  if (loading) {
    return (
      <div className="bg-surface rounded-xl border border-border p-5 text-center shadow-sm">
        <Spin size="small" />
        <span className="text-xs text-text-muted ml-2">Đang tải danh sách công việc...</span>
      </div>
    )
  }

  if (error) {
    return (
      <div className="bg-surface rounded-xl border border-red-200 p-4 text-xs text-red-600 shadow-sm flex items-center justify-between">
        <span>{error}</span>
        <Button size="small" onClick={loadTasks} icon={<SyncOutlined />}>
          Thử lại
        </Button>
      </div>
    )
  }

  if (filteredTasks.length === 0) {
    if (compact) return null
    return (
      <div className="bg-surface rounded-xl border border-border p-6 shadow-sm text-center">
        <Empty
          image={Empty.PRESENTED_IMAGE_SIMPLE}
          description={
            <span className="text-xs text-text-muted">
              {t("clearing.noTasks", { fallback: "Không có công việc nào đang chờ bạn xử lý" })}
            </span>
          }
        />
      </div>
    )
  }

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm mb-4">
      {showTitle && (
        <div className="flex items-center justify-between mb-3">
          <div className="flex items-center gap-2">
            <span className="w-2.5 h-2.5 rounded-full bg-primary" />
            <h3 className="text-sm font-bold text-text m-0">
              {t("clearing.directTasksTitle", { fallback: "Công việc trực tiếp cần xử lý" })} ({filteredTasks.length})
            </h3>
          </div>
          <Button
            type="text"
            size="small"
            icon={<SyncOutlined className="text-xs" />}
            onClick={loadTasks}
            title="Làm mới danh sách việc"
          />
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
        {filteredTasks.map((t, idx) => renderTaskCard(t, idx))}
      </div>
    </div>
  )
}

