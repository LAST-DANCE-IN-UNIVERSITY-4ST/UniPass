"use client"

import { ArrowDownOutlined, ArrowUpOutlined, InfoCircleOutlined } from "@ant-design/icons"
import { Tooltip } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { StaffAnalytics } from "../../../types/dashboard"
import { changeLabel } from "../lib/dashboardFormat"
import { faultyJourneyCount, overviewIntermodal, passengerCount } from "../lib/statsMetrics"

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

/** Three headline KPIs on the overview page: boardings, transfers and faulty journeys. */
export function OverviewKpis({ data }: { data: StaffAnalytics }) {
  const { t } = useTranslation()
  const { previous } = data
  const passengers = passengerCount(data)
  const prevPassengers = previous.tapIn
  const intermodal = overviewIntermodal(data)
  const transferChange = intermodal?.prior == null ? null : changeLabel(intermodal.current, intermodal.prior)
  const pct = intermodal?.pct?.toLocaleString("vi-VN")
  const faulty = faultyJourneyCount(data)
  const prevFaulty = previous.ridesOverdue + previous.ridesInferred

  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-3">
      <Card
        label={t("dashboard.stats.kpi.passengers", { fallback: "Lượt khách (quẹt lên)" })}
        value={passengers.toLocaleString("vi-VN")}
        help={t("dashboard.stats.help.passengers", { fallback: "Số lần quẹt lên được chấp nhận trong kỳ." })}
        change={changeLabel(passengers, prevPassengers)}
      />
      <Card
        label={t("dashboard.stats.kpi.intermodal", { fallback: "Lượt liên thông" })}
        value={intermodal?.current.toLocaleString("vi-VN") ?? "—"}
        help={
          intermodal == null
            ? t("dashboard.stats.help.intermodalUnavailable", { fallback: "Chưa có dữ liệu liên thông trong phạm vi bạn được xem." })
            : t("dashboard.stats.help.intermodal", {
                minutes: data.intermodalWindowMinutes,
                fallback: "Cùng hành khách đổi giữa xe buýt và metro trong tối đa {{minutes}} phút từ lúc quẹt xuống đến khi quẹt lên. Hai chuyến liên tiếp phải hoàn tất. Bộ lọc áp dụng cho chuyến thứ hai.",
              })
        }
        change={
          transferChange && intermodal?.samplePrevious && !intermodal.sampleCurrent
            ? { ...transferChange, text: t("dashboard.stats.kpi.intermodalSampleChange", { change: transferChange.text, fallback: "{{change}} · So sánh ước tính" }) }
            : transferChange
        }
        note={
          pct == null
            ? null
            : intermodal?.sampleCurrent
              ? t("dashboard.stats.kpi.intermodalSamplePct", { pct, fallback: "{{pct}}% trên chuyến hoàn tất · Dữ liệu mẫu" })
              : t("dashboard.stats.kpi.intermodalPct", { pct, fallback: "{{pct}}% trên chuyến hoàn tất" })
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
