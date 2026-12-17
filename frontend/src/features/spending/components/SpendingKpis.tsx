"use client"

import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../../wallet/lib/ledgerLabel"
import type { SpendingSummary } from "../../../types/spending"

function Kpi({ label, value, note, accent }: { label: string; value: string; note?: string | null; accent?: string }) {
  return (
    <div className="rounded-lg border border-border bg-surface px-4 py-3" style={accent ? { borderLeft: `4px solid ${accent}` } : undefined}>
      <p className="m-0 text-xs text-text-muted">{label}</p>
      <p className="m-0 mt-1 text-xl font-bold tabular-nums text-text">{value}</p>
      {note ? <p className="m-0 mt-0.5 text-xs text-text-muted">{note}</p> : null}
    </div>
  )
}

// Signed difference of two integer amounts: the server sends both periods, the screen only subtracts for display.
function deltaNote(current: number, previous: number, t: ReturnType<typeof useTranslation>["t"]): string {
  const diff = current - previous
  if (diff === 0) return t("spending.deltaSame", { fallback: "Bằng kỳ trước" })
  const sign = diff > 0 ? "+" : "−"
  return t("spending.delta", { amount: `${sign}${formatVnd(Math.abs(diff))}`, fallback: "{{amount}} so với kỳ trước" })
}

/** Totals of the period and the difference with the period before (UNI-89 4.8). */
export function SpendingKpis({ summary }: { summary: SpendingSummary }) {
  const { t } = useTranslation()
  const { totals, previous } = summary
  const km = (totals.distanceM / 1000).toLocaleString("vi-VN", { maximumFractionDigits: 1 })
  return (
    <div className="grid grid-cols-1 gap-3 p-4 sm:grid-cols-2 sm:p-5 lg:grid-cols-3">
      <Kpi
        label={t("spending.kpi.total", { fallback: "Tổng chi" })}
        value={formatVnd(totals.totalVnd)}
        note={deltaNote(totals.totalVnd, previous.totalVnd, t)}
        accent="var(--color-primary)"
      />
      <Kpi label={t("spending.kpi.bus", { fallback: "Chi đi bus" })} value={formatVnd(totals.busVnd)} accent="var(--color-bus)" />
      <Kpi label={t("spending.kpi.metro", { fallback: "Chi đi metro" })} value={formatVnd(totals.metroVnd)} accent="var(--color-metro)" />
      <Kpi
        label={t("spending.kpi.ticket", { fallback: "Mua vé" })}
        value={summary.ticketExcludedByFilter ? "—" : formatVnd(totals.ticketVnd)}
        note={
          summary.ticketExcludedByFilter
            ? t("spending.ticketExcluded", { fallback: "Vé không thuộc bộ lọc này" })
            : totals.refundVnd > 0
              ? t("spending.refunded", { amount: formatVnd(totals.refundVnd), fallback: "Đã hoàn {{amount}}" })
              : null
        }
        accent="var(--color-info)"
      />
      <Kpi label={t("spending.kpi.rides", { fallback: "Số chuyến" })} value={totals.rideCount.toLocaleString("vi-VN")} />
      <Kpi label={t("spending.kpi.distance", { fallback: "Quãng đường" })} value={`${km} km`} />
      <p className="m-0 text-xs text-text-muted sm:col-span-2 lg:col-span-3">
        {t("spending.adjustmentNote", { fallback: "Chưa gồm các khoản điều chỉnh hoặc bút toán đảo do quản trị ghi." })}
      </p>
    </div>
  )
}
