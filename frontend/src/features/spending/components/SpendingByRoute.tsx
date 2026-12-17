"use client"

import { Button, Empty, Table, Tag } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../../wallet/lib/ledgerLabel"
import type { SpendingRouteLine } from "../../../types/spending"

/** Spending per route, largest first; a click on a route filters the whole screen to it (UNI-89 4.8). */
export function SpendingByRoute({
  lines,
  totalVnd,
  onPick,
}: {
  lines: SpendingRouteLine[]
  /** The sum of the route lines, used only for the share bar. */
  totalVnd: number
  onPick: (routeId: number) => void
}) {
  const { t } = useTranslation()
  if (lines.length === 0) {
    return (
      <div className="p-4 sm:p-5">
        <Empty description={t("spending.routeEmpty", { fallback: "Chưa có chuyến nào trong kỳ này" })} />
      </div>
    )
  }
  return (
    <Table<SpendingRouteLine>
      size="small"
      rowKey="routeId"
      pagination={false}
      scroll={{ x: true }}
      dataSource={lines}
      columns={[
        {
          title: t("spending.col.route", { fallback: "Tuyến" }),
          render: (_, line) => (
            <Button type="link" size="small" onClick={() => onPick(line.routeId)}>
              {line.routeCode} · {line.routeName}
            </Button>
          ),
        },
        {
          title: t("spending.col.mode", { fallback: "Loại" }),
          dataIndex: "mode",
          render: (mode: SpendingRouteLine["mode"]) => (
            <Tag color={mode === "METRO" ? "green" : "gold"}>{t(`spending.mode.${mode}`, { fallback: mode })}</Tag>
          ),
        },
        { title: t("spending.col.rides", { fallback: "Số chuyến" }), dataIndex: "rideCount", align: "right" },
        {
          title: t("spending.col.amount", { fallback: "Số tiền" }),
          dataIndex: "amountVnd",
          align: "right",
          render: (amount: number) => <span className="tabular-nums">{formatVnd(amount)}</span>,
        },
        {
          title: t("spending.col.share", { fallback: "Tỷ lệ" }),
          render: (_, line) => {
            const percent = totalVnd > 0 ? Math.round((line.amountVnd * 100) / totalVnd) : 0
            return (
              <div className="flex min-w-24 items-center gap-2">
                <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-surface-muted">
                  <div className="h-full bg-primary" style={{ width: `${percent}%` }} />
                </div>
                <span className="text-xs tabular-nums text-text-muted">{percent}%</span>
              </div>
            )
          },
        },
      ]}
    />
  )
}
