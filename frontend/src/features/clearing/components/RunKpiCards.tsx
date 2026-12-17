"use client"

import React from "react"
import {
  DollarCircleOutlined,
  PieChartOutlined,
  SafetyCertificateOutlined,
  SlidersOutlined,
  FileDoneOutlined,
} from "@ant-design/icons"
import type { SettlementRunDetail, OperatorStatementSummary } from "../../../types/clearing"
import { formatMoneyVnd } from "../lib/clearingFormat"
import { useTranslation } from "../../../lib/i18n/i18nContext"

interface RunKpiCardsProps {
  run: SettlementRunDetail
}

export function RunKpiCards({ run }: RunKpiCardsProps) {
  const { t } = useTranslation()
  const statements: OperatorStatementSummary[] = React.useMemo(() => {
    const list = run.statements ?? []
    if (run.runVersion) {
      const v = list.filter((s) => !s.runVersion || s.runVersion === run.runVersion)
      if (v.length > 0) return v
    }
    return list
  }, [run.statements, run.runVersion])
  const sumGross = statements.reduce((acc, s) => acc + (s.grossRevenueVnd ?? 0), 0)
  const sumNet = statements.reduce((acc, s) => acc + (s.netPayableVnd ?? s.grossRevenueVnd ?? 0), 0)
  const sumSubsidy = statements.reduce((acc, s) => acc + (s.subsidyVnd ?? 0), 0)
  const sumDeduction = statements.reduce((acc, s) => acc + (s.deductionVnd ?? 0), 0)

  const totalGross =
    run.totalGrossRevenueVnd && run.totalGrossRevenueVnd > 0 ? run.totalGrossRevenueVnd : sumGross
  const totalNet =
    run.totalNetPayableVnd && run.totalNetPayableVnd > 0
      ? run.totalNetPayableVnd
      : sumNet > 0
      ? sumNet
      : totalGross
  const totalSubsidy =
    run.totalSubsidyVnd && run.totalSubsidyVnd > 0 ? run.totalSubsidyVnd : sumSubsidy
  const totalDeduction =
    run.totalDeductionVnd && run.totalDeductionVnd > 0 ? run.totalDeductionVnd : sumDeduction

  const isStatementConfirmed = (s: (typeof statements)[number]) => {
    const st = String(s.status || "").toUpperCase()
    return (
      st === "CONFIRMED" ||
      st === "AUTO_CONFIRMED" ||
      st === "FINAL" ||
      st === "PAYOUT_SCHEDULED" ||
      st === "PAID" ||
      st === "PARTIALLY_PAID" ||
      Boolean(s.confirmedAt && st !== "DISPUTED" && st !== "SUPERSEDED")
    )
  }

  const calculatedConfirmed = statements.filter(isStatementConfirmed).length
  const confirmed =
    run.confirmedStatementsCount !== undefined && run.confirmedStatementsCount > calculatedConfirmed
      ? run.confirmedStatementsCount
      : calculatedConfirmed
  const total = run.totalStatementsCount && run.totalStatementsCount > 0 ? run.totalStatementsCount : statements.length

  const cards = [
    {
      key: "gross",
      title: t("clearing.kpiTotalGross", { fallback: "Tổng doanh thu" }),
      value: formatMoneyVnd(totalGross),
      icon: <DollarCircleOutlined className="text-xl text-blue-600" />,
      bgIcon: "bg-blue-50 text-blue-600",
      borderClass: "border-blue-100",
    },
    {
      key: "net",
      title: t("clearing.kpiTotalNet", { fallback: "Tổng phân bổ" }),
      value: formatMoneyVnd(totalNet),
      icon: <PieChartOutlined className="text-xl text-emerald-600" />,
      bgIcon: "bg-emerald-50 text-emerald-600",
      borderClass: "border-emerald-100",
    },
    {
      key: "subsidy",
      title: t("clearing.kpiTotalSubsidy", { fallback: "Tổng trợ giá" }),
      value: formatMoneyVnd(totalSubsidy),
      icon: <SafetyCertificateOutlined className="text-xl text-amber-600" />,
      bgIcon: "bg-amber-50 text-amber-600",
      borderClass: "border-amber-100",
    },
    {
      key: "deduction",
      title: t("clearing.kpiDeduction", { fallback: "Chênh lệch" }),
      value: formatMoneyVnd(totalDeduction),
      icon: <SlidersOutlined className="text-xl text-sky-600" />,
      bgIcon: "bg-sky-50 text-sky-600",
      borderClass: "border-sky-100",
    },
    {
      key: "statements",
      title: t("clearing.kpiStatements", { fallback: "Sao kê" }),
      value: `${confirmed}/${total}`,
      subtext: t("clearing.confirmed", { fallback: "Đã xác nhận" }),
      icon: <FileDoneOutlined className="text-xl text-teal-600" />,
      bgIcon: "bg-teal-50 text-teal-600",
      borderClass: "border-teal-100",
    },
  ]

  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3.5 mb-5">
      {cards.map((c) => (
        <div
          key={c.key}
          className={`bg-surface rounded-xl border ${c.borderClass} p-4 shadow-sm flex items-center gap-3.5`}
        >
          <div className={`w-11 h-11 rounded-lg flex items-center justify-center flex-shrink-0 ${c.bgIcon}`}>
            {c.icon}
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs font-semibold text-text-muted truncate">{c.title}</div>
            <div className="text-base sm:text-lg font-black text-text leading-tight mt-0.5 truncate">
              {c.value}
            </div>
            {c.subtext && (
              <div className="text-[11px] font-medium text-emerald-600 mt-0.5">{c.subtext}</div>
            )}
          </div>
        </div>
      ))}
    </div>
  )
}

