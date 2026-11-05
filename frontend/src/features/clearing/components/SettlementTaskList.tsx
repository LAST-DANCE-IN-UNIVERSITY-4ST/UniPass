"use client"

import React from "react"
import {
  CalendarOutlined,
  CheckCircleOutlined,
  WarningOutlined,
  ClockCircleOutlined,
  FlagOutlined,
  RightOutlined,
  BarChartOutlined,
} from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export interface TaskCounts {
  pendingApproval: number
  pendingStatement: number
  disputedStatement: number
  dueSoon: number
  completed: number
}

interface SettlementTaskListProps {
  counts: TaskCounts
  selectedFilter?: string
  onSelectFilter?: (filterKey: string) => void
}

export function SettlementTaskList({
  counts,
  selectedFilter,
  onSelectFilter,
}: SettlementTaskListProps) {
  const { t } = useTranslation()

  const cards = [
    {
      key: "pendingApproval",
      title: t("clearing.kpiPendingApproval", { fallback: "Kỳ chờ duyệt" }),
      count: counts.pendingApproval,
      icon: <CalendarOutlined className="text-xl text-blue-600" />,
      bgClass: "bg-blue-50/70 hover:bg-blue-100/70 border-blue-200/80 text-blue-900",
      activeClass: "ring-2 ring-blue-500",
    },
    {
      key: "pendingStatement",
      title: t("clearing.kpiPendingStatement", { fallback: "Sao kê chờ xác nhận" }),
      count: counts.pendingStatement,
      icon: <CheckCircleOutlined className="text-xl text-emerald-600" />,
      bgClass: "bg-emerald-50/70 hover:bg-emerald-100/70 border-emerald-200/80 text-emerald-900",
      activeClass: "ring-2 ring-emerald-500",
    },
    {
      key: "disputedStatement",
      title: t("clearing.kpiDisputedStatement", { fallback: "Sao kê tranh chấp" }),
      count: counts.disputedStatement,
      icon: <WarningOutlined className="text-xl text-amber-600" />,
      bgClass: "bg-amber-50/70 hover:bg-amber-100/70 border-amber-200/80 text-amber-900",
      activeClass: "ring-2 ring-amber-500",
    },
    {
      key: "dueSoon",
      title: t("clearing.kpiDueSoon", { fallback: "Kỳ sắp đến hạn" }),
      count: counts.dueSoon,
      icon: <ClockCircleOutlined className="text-xl text-purple-600" />,
      bgClass: "bg-purple-50/70 hover:bg-purple-100/70 border-purple-200/80 text-purple-900",
      activeClass: "ring-2 ring-purple-500",
    },
    {
      key: "completed",
      title: t("clearing.kpiCompleted", { fallback: "Kỳ đã hoàn tất" }),
      count: counts.completed,
      icon: <FlagOutlined className="text-xl text-teal-600" />,
      bgClass: "bg-teal-50/70 hover:bg-teal-100/70 border-teal-200/80 text-teal-900",
      activeClass: "ring-2 ring-teal-500",
    },
  ]

  return (
    <div className="bg-surface rounded-xl border border-border p-4 shadow-sm mb-5">
      <div className="flex items-center justify-between mb-3.5">
        <div className="flex items-center gap-2">
          <BarChartOutlined className="text-lg text-primary" />
          <h2 className="text-base font-bold text-text m-0">
            {t("clearing.tasksTitle", { fallback: "Việc cần xử lý" })}
          </h2>
        </div>
        {onSelectFilter && (
          <button
            type="button"
            onClick={() => onSelectFilter("all")}
            className="text-xs font-semibold text-primary hover:text-primary-dark hover:underline flex items-center gap-1 cursor-pointer bg-transparent border-none p-0"
          >
            <span>{t("clearing.viewAll", { fallback: "Xem tất cả" })}</span>
            <RightOutlined className="text-[10px]" />
          </button>
        )}
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
        {cards.map((card) => {
          const isSelected = selectedFilter === card.key
          return (
            <div
              key={card.key}
              onClick={() => onSelectFilter?.(isSelected ? "all" : card.key)}
              className={`flex items-center justify-between p-3.5 rounded-lg border transition-all cursor-pointer ${
                card.bgClass
              } ${isSelected ? card.activeClass : ""}`}
            >
              <div className="flex items-center gap-3">
                <div className="flex-shrink-0 w-10 h-10 rounded-lg bg-surface/80 flex items-center justify-center shadow-xs">
                  {card.icon}
                </div>
                <div>
                  <div className="text-2xl font-black leading-tight">{card.count}</div>
                  <div className="text-xs font-medium text-text-muted mt-0.5">{card.title}</div>
                </div>
              </div>
              <RightOutlined className="text-xs text-text-muted/60" />
            </div>
          )
        })}
      </div>
    </div>
  )
}

