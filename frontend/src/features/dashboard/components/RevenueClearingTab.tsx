"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { Alert, Button, Empty, Skeleton, Table, Tag } from "antd"
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { useAuthStore } from "../../../stores/authStore"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import { formatVnd } from "../../gate/lib/formatVnd"
import { getSettlementRun, getSettlementRuns } from "../../../services/clearingService"
import type { DashboardFilter } from "../lib/dashboardFilter"
import type { OperatorStatementSummary, SettlementRunDetail } from "../../../types/clearing"
import { loadStatementEvidence } from "../../clearing/lib/loadStatementEvidence"
import { buildRunReportDoc } from "../../clearing/lib/runReportDocs"
import { createPdfReportBlob, loadReportBranding, savePdfBlob } from "../../clearing/lib/pdfReport"
import { exportRevenueCsv } from "../lib/statsExport"
import { RunStatusTag } from "../../clearing/components/RunStatusTag"
import { StatsPanel } from "./StatsPanel"

const CLOSED_STATUSES = new Set(["APPROVED", "LEVEL_1_APPROVED", "PENDING_APPROVAL"])

type Props = {
  filter: DashboardFilter
}

function overlapsPeriod(run: { periodStart: string; periodEnd: string }, from: string, to: string): boolean {
  return run.periodStart <= to && run.periodEnd >= from
}

function filterStatements(statements: OperatorStatementSummary[], filter: DashboardFilter): OperatorStatementSummary[] {
  if (filter.operatorCodes.length === 0) return statements
  const codes = new Set(filter.operatorCodes.map((code) => code.toUpperCase()))
  return statements.filter((row) => codes.has((row.organizationCode || "").toUpperCase()))
}

export function RevenueClearingTab({ filter }: Props) {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const [run, setRun] = useState<SettlementRunDetail | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [exporting, setExporting] = useState(false)

  useEffect(() => {
    let cancelled = false
    setRun(null)
    setLoadError(null)
    getSettlementRuns()
      .then(async (runs) => {
        const match =
          runs.find((item) => overlapsPeriod(item, filter.from, filter.to) && item.status !== "VOID") ??
          runs.find((item) => item.status !== "VOID")
        if (!match) {
          if (!cancelled) setRun(null)
          return
        }
        const detail = await getSettlementRun(match.settlementRunId)
        if (!cancelled) setRun(detail)
      })
      .catch(() => {
        if (!cancelled) setLoadError(t("dashboard.stats.revenueLoadError", { fallback: "Không tải được dữ liệu bù trừ." }))
      })
    return () => {
      cancelled = true
    }
  }, [filter.from, filter.to, t])

  const statements = useMemo(() => filterStatements(run?.statements ?? [], filter), [run?.statements, filter.operatorCodes])

  const chartRows = useMemo(
    () =>
      statements.map((row) => ({
        name: row.organizationCode || row.organizationName,
        collected: row.grossRevenueVnd,
        allocated: row.grossRevenueVnd,
        net: row.netPayableVnd ?? row.grossRevenueVnd,
      })),
    [statements],
  )

  const matrixRows = useMemo(() => {
    return statements.map((row) => {
      const net = row.netPayableVnd ?? 0
      return {
        key: String(row.operatorStatementId),
        organization: row.organizationName,
        collected: row.grossRevenueVnd,
        allocated: row.grossRevenueVnd,
        net,
        position:
          net > 0
            ? t("dashboard.stats.positionReceive", { fallback: "Phải thu" })
            : net < 0
              ? t("dashboard.stats.positionPay", { fallback: "Phải trả" })
              : t("dashboard.stats.positionBalanced", { fallback: "Cân bằng" }),
      }
    })
  }, [statements, t])

  const onExport = useCallback(async () => {
    if (statements.length === 0) return
    setExporting(true)
    try {
      if (run && CLOSED_STATUSES.has(run.status)) {
        const now = new Date()
        const meta = {
          printedBy: user?.fullName ?? user?.email,
          printedAt: formatDateTime(now.toISOString()),
          printedAtIso: now.toISOString(),
          branding: await loadReportBranding(),
        }
        const doc = buildRunReportDoc({ run, evidenceByStatement: await loadStatementEvidence(run.statements ?? []), meta }, t)
        const blob = await createPdfReportBlob(doc)
        savePdfBlob(blob, `bien-ban-bu-tru_${run.runNo}`)
      } else {
        exportRevenueCsv(statements, run, filter, t)
      }
    } finally {
      setExporting(false)
    }
  }, [filter, run, statements, t, user?.email, user?.fullName])

  if (loadError) return <Alert type="error" showIcon title={loadError} />
  if (run == null && statements.length === 0) {
    return (
      <Empty
        description={t("dashboard.stats.revenueEmpty", {
          fallback: "Chưa có kỳ bù trừ trong phạm vi lọc. Hãy lập kỳ ở màn Chốt kỳ bù trừ.",
        })}
      />
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        {run ? (
          <div className="flex flex-wrap items-center gap-2 text-sm text-text-muted">
            <span>
              {t("dashboard.stats.runLabel", { no: run.runNo, fallback: "Kỳ {{no}}" })}
            </span>
            <RunStatusTag status={run.status} />
          </div>
        ) : (
          <span />
        )}
        <Button type="default" loading={exporting} disabled={statements.length === 0} onClick={() => void onExport()}>
          {run && CLOSED_STATUSES.has(run.status)
            ? t("dashboard.stats.exportPdf", { fallback: "Xuất biên bản PDF" })
            : t("dashboard.stats.exportExcel", { fallback: "Xuất Excel" })}
        </Button>
      </div>

      {run == null ? <Skeleton active paragraph={{ rows: 4 }} /> : null}

      <StatsPanel
        title={t("dashboard.stats.revenueChartTitle", { fallback: "Thu được và phân bổ theo đơn vị vận hành" })}
        hint={t("dashboard.stats.revenueChartHint", { fallback: "Số liệu từ sao kê kỳ bù trừ; không tính lại trên trình duyệt." })}
      >
        {chartRows.length === 0 ? (
          <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
        ) : (
          <div className="h-72 w-full" role="img" aria-label={t("dashboard.stats.revenueChartTitle", { fallback: "Thu được và phân bổ theo đơn vị vận hành" })}>
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartRows}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="name" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} width={72} tickFormatter={(value: number) => formatVnd(value)} />
                <Tooltip formatter={(value) => formatVnd(Number(value))} />
                <Legend />
                <Bar
                  dataKey="collected"
                  name={t("dashboard.stats.col.collected", { fallback: "Thu được" })}
                  fill="var(--color-primary)"
                  radius={[4, 4, 0, 0]}
                />
                <Bar
                  dataKey="net"
                  name={t("dashboard.stats.col.net", { fallback: "Thanh toán ròng" })}
                  fill="var(--color-info)"
                  radius={[4, 4, 0, 0]}
                />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </StatsPanel>

      <StatsPanel title={t("dashboard.stats.matrixTitle", { fallback: "Phải thu / phải trả giữa các đơn vị" })}>
        <Table
          size="small"
          rowKey="key"
          pagination={false}
          dataSource={matrixRows}
          locale={{ emptyText: t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" }) }}
          columns={[
            { title: t("dashboard.stats.col.operator", { fallback: "Đơn vị" }), dataIndex: "organization" },
            {
              title: t("dashboard.stats.col.collected", { fallback: "Thu được" }),
              dataIndex: "collected",
              align: "right",
              render: (value: number) => formatVnd(value),
            },
            {
              title: t("dashboard.stats.col.net", { fallback: "Thanh toán ròng" }),
              dataIndex: "net",
              align: "right",
              render: (value: number) => formatVnd(value),
            },
            {
              title: t("dashboard.stats.col.position", { fallback: "Vị thế" }),
              dataIndex: "position",
              render: (label: string, row) => (
                <Tag color={row.net > 0 ? "green" : row.net < 0 ? "volcano" : "default"} className="m-0">
                  {label}
                </Tag>
              ),
            },
            {
              title: t("dashboard.stats.col.periodStatus", { fallback: "Trạng thái kỳ" }),
              render: () => (run ? <RunStatusTag status={run.status} /> : "—"),
            },
          ]}
        />
      </StatsPanel>
    </div>
  )
}