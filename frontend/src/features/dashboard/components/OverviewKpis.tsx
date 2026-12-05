"use client"

import { ArrowDownOutlined, ArrowUpOutlined, InfoCircleOutlined } from "@ant-design/icons"
import { Tooltip } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../../gate/lib/formatVnd"
import type { StaffAnalytics } from "../../../types/dashboard"
import { changeLabel } from "../lib/dashboardFormat"
import { faultyJourneyCount, intermodalPairRides, intermodalPercent, passengerCount } from "../lib/statsMetrics"

type CardProps = {
  label: string
  value: string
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

/** Four headline KPIs on the overview page: passengers, revenue, intermodal pairs, faulty journeys. */
export function OverviewKpis({ data }: { data: StaffAnalytics }) {
  const { t } = useTranslation()
  const { totals, previous } = data
  const passengers = passengerCount(data)
  const prevPassengers = previous.tapIn
  const intermodal = intermodalPairRides(data)
  const prevIntermodal = 0
  const pct = intermodalPercent(data)
  const faulty = faultyJourneyCount(data)
  const prevFaulty = previous.ridesOverdue + previous.ridesInferred
  const fareDiff = totals.totalFareVnd - previous.totalFareVnd

  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
      <Card
        label={t("dashboard.stats.kpi.passengers", { fallback: "Lượt khách (quẹt lên)" })}
        value={passengers.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.passengers", { fallback: "Số lần quẹt lên được chấp nhận trong kỳ." })}
        change={changeLabel(passengers, prevPassengers)}
      />
      <Card
        label={t("dashboard.stats.kpi.fare", { fallback: "Doanh thu ghi nhận" })}
        value={formatVnd(totals.totalFareVnd)}
        help={t("dashboard.stats.help.fare", { fallback: "Cộng cước các chuyến đã xong; chưa trừ hoàn tiền hay điều chỉnh bù trừ." })}
        change={
          fareDiff === 0
            ? { text: "0", direction: "same" }
            : { text: `${fareDiff > 0 ? "+" : "−"}${formatVnd(Math.abs(fareDiff))}`, direction: fareDiff > 0 ? "up" : "down" }
        }
      />
      <Card
        label={t("dashboard.stats.kpi.intermodal", { fallback: "Lượt liên thông (ước lượng)" })}
        value={intermodal.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.intermodal", {
          fallback: "Tổng chuyến thuộc các cặp ga đi–đến phổ biến trong kỳ; dùng để theo dõi nhu cầu liên vùng.",
        })}
        change={changeLabel(intermodal, prevIntermodal)}
        note={
          pct == null
            ? null
            : t("dashboard.stats.kpi.intermodalPct", { pct: pct.toLocaleString("vi-VN"), fallback: "{{pct}}% trên chuyến hoàn tất" })
        }
      />
      <Card
        label={t("dashboard.stats.kpi.faulty", { fallback: "Hành trình lỗi" })}
        value={faulty.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.faulty", {
          fallback: "Chuyến quá hạn chưa quẹt xuống và chuyến hệ thống tự đóng; ảnh hưởng đối soát nếu không xử lý.",
        })}
        change={changeLabel(faulty, prevFaulty)}
        tone={faulty > 0 ? "warn" : "default"}
      />
    </div>
  )
}