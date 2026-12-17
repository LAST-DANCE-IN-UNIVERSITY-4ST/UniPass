"use client"

import { ArrowDownOutlined, ArrowUpOutlined, InfoCircleOutlined } from "@ant-design/icons"
import { Tooltip } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../../gate/lib/formatVnd"
import type { StaffAnalytics } from "../../../types/dashboard"
import { completionPercent } from "../lib/dashboardFilter"
import { changeLabel } from "../lib/dashboardFormat"

type CardProps = {
  label: string
  value: string
  /** How the figure is defined, shown on hover: the answer to "what is this for". */
  help: string
  change?: { text: string; direction: "up" | "down" | "same" } | null
  note?: string | null
  tone?: "default" | "warn" | "bad"
}

function Card({ label, value, help, change, note, tone = "default" }: CardProps) {
  const accent = tone === "bad" ? "var(--color-danger)" : tone === "warn" ? "var(--color-warning)" : "var(--color-primary)"
  return (
    <div className="rounded-lg border border-border bg-surface px-4 py-3" style={{ borderLeft: `4px solid ${accent}` }}>
      <p className="m-0 flex items-center gap-1 text-xs text-text-muted">
        {label}
        <Tooltip title={help}>
          <InfoCircleOutlined aria-label={help} />
        </Tooltip>
      </p>
      <p className="m-0 mt-1 text-2xl font-bold tabular-nums text-text">{value}</p>
      {change ? (
        <p className="m-0 mt-0.5 flex items-center gap-1 text-xs text-text-muted">
          {change.direction === "up" ? <ArrowUpOutlined aria-hidden /> : change.direction === "down" ? <ArrowDownOutlined aria-hidden /> : null}
          <span className="tabular-nums">{change.text}</span>
        </p>
      ) : null}
      {note ? <p className="m-0 mt-0.5 text-xs text-text-muted">{note}</p> : null}
    </div>
  )
}

/**
 * The eight key figures of the staff dashboard, each against the period before (UNI-89 SPECS 4.11). Rides are counted by ride,
 * never as taps in minus taps out. The fare is the recorded fare of finished rides, not net revenue.
 */
export function DashboardKpis({ data }: { data: StaffAnalytics }) {
  const { t } = useTranslation()
  const { totals, previous } = data
  const rate = completionPercent(totals.ridesCompleted, totals.eligibleRides)
  const previousRate = completionPercent(previous.ridesCompleted, previous.eligibleRides)
  const rateChange =
    rate == null || previousRate == null
      ? null
      : { text: `${rate - previousRate >= 0 ? "+" : "−"}${Math.abs(Math.round((rate - previousRate) * 10) / 10).toLocaleString("vi-VN")} điểm`, direction: rate > previousRate ? ("up" as const) : rate < previousRate ? ("down" as const) : ("same" as const) }
  const fareDiff = totals.totalFareVnd - previous.totalFareVnd

  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
      <Card
        label={t("dashboard.stats.kpi.tapIn", { fallback: "Lượt quẹt lên" })}
        value={totals.tapIn.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.tapIn", { fallback: "Số lần quẹt lên được hệ thống chấp nhận trong kỳ." })}
        change={changeLabel(totals.tapIn, previous.tapIn)}
      />
      <Card
        label={t("dashboard.stats.kpi.tapOut", { fallback: "Lượt quẹt xuống" })}
        value={totals.tapOut.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.tapOut", { fallback: "Số lần quẹt xuống được chấp nhận. Không lấy lượt lên trừ lượt xuống để suy ra chuyến chưa xong." })}
        change={changeLabel(totals.tapOut, previous.tapOut)}
      />
      <Card
        label={t("dashboard.stats.kpi.completed", { fallback: "Chuyến hoàn tất" })}
        value={totals.ridesCompleted.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.completed", { fallback: "Số chuyến có lượt quẹt xuống hợp lệ. Đếm theo chuyến, không theo lượt quẹt." })}
        change={changeLabel(totals.ridesCompleted, previous.ridesCompleted)}
      />
      <Card
        label={t("dashboard.stats.kpi.inProgress", { fallback: "Chuyến đang đi" })}
        value={totals.ridesInProgress.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.inProgress", { fallback: "Chuyến đã quẹt lên, chưa quá thời hạn chờ quẹt xuống." })}
      />
      <Card
        label={t("dashboard.stats.kpi.overdue", { fallback: "Quá hạn chưa quẹt xuống" })}
        value={totals.ridesOverdue.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.overdue", {
          hours: data.overdueAfterHours,
          fallback: "Chuyến còn mở quá {{hours}} giờ kể từ lúc quẹt lên, vẫn chưa có lượt quẹt xuống.",
        })}
        note={t("dashboard.stats.kpi.inferredNote", { count: totals.ridesInferred, fallback: "Hệ thống tự đóng chuyến: {{count}}" })}
        change={changeLabel(totals.ridesOverdue, previous.ridesOverdue)}
        tone={totals.ridesOverdue > 0 ? "warn" : "default"}
      />
      <Card
        label={t("dashboard.stats.kpi.denied", { fallback: "Quẹt bị từ chối" })}
        value={totals.tapDenied.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.denied", { fallback: "Lần quẹt bị từ chối: mã không hợp lệ, hết hạn, thiếu số dư..." })}
        change={changeLabel(totals.tapDenied, previous.tapDenied)}
        tone={totals.tapDenied > 0 ? "bad" : "default"}
      />
      <Card
        label={t("dashboard.stats.kpi.rate", { fallback: "Tỷ lệ hoàn tất" })}
        value={rate == null ? "—" : `${rate.toLocaleString("vi-VN")}%`}
        help={t("dashboard.stats.help.rate", {
          fallback: "Chuyến hoàn tất ÷ (hoàn tất + quá hạn + tự đóng). Chuyến đang đi chưa tính vì chưa thể đánh giá.",
        })}
        change={rateChange}
        note={t("dashboard.stats.kpi.rateNote", { count: totals.eligibleRides, fallback: "Trên {{count}} chuyến có thể đánh giá" })}
      />
      <Card
        label={t("dashboard.stats.kpi.fare", { fallback: "Tổng cước ghi nhận" })}
        value={formatVnd(totals.totalFareVnd)}
        help={t("dashboard.stats.help.fare", { fallback: "Cộng cước của các chuyến đã xong. Chưa trừ giảm giá, hoàn tiền hay điều chỉnh, nên không phải doanh thu ròng." })}
        change={
          fareDiff === 0
            ? { text: "0", direction: "same" }
            : { text: `${fareDiff > 0 ? "+" : "−"}${formatVnd(Math.abs(fareDiff))}`, direction: fareDiff > 0 ? "up" : "down" }
        }
      />
    </div>
  )
}
