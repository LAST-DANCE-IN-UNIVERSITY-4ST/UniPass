"use client"

import { RightOutlined } from "@ant-design/icons"
import { Tag } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../../gate/lib/formatVnd"
import { chainOf, formatKm, rideCount } from "../lib/journeyView"
import type { Journey } from "../types"
import { RouteChain } from "./RouteChain"

type RouteSummaryCardProps = {
  journey: Journey
  /** Why this journey was ranked first, from the AI score. Empty for the others and when the rule ranked. */
  reason?: string
  onSelect: () => void
}

/**
 * One result: its rank, the chain of legs, then the two figures a passenger reads first (time and fare) in large type, and the
 * distance, walk and number of routes in one quiet line. Numbers come from the server. UNI-91 SPECS 1.20.
 */
export function RouteSummaryCard({ journey, reason, onSelect }: RouteSummaryCardProps) {
  const { t, locale } = useTranslation()
  const rides = rideCount(journey)

  return (
    <button
      type="button"
      onClick={onSelect}
      className={`flex w-full cursor-pointer touch-manipulation flex-col gap-3 rounded-2xl border bg-surface p-4 text-left shadow-card transition-shadow active:shadow-popover ${
        journey.recommended ? "border-primary" : "border-border"
      }`}
    >
      <div className="flex items-center justify-between gap-2">
        <div className="flex min-w-0 flex-wrap items-center gap-2">
          <span aria-hidden className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-primary text-sm font-bold text-text-inverse">
            {journey.rank}
          </span>
          {journey.recommended ? (
            <Tag color="success" className="m-0">
              {t("journey.recommended", { fallback: "Gợi ý cho bạn" })}
            </Tag>
          ) : null}
          {journey.farWalk ? (
            <Tag color="warning" className="m-0">
              {t("journey.farWalk", { fallback: "Đi bộ xa hơn 500 m" })}
            </Tag>
          ) : null}
        </div>
        <RightOutlined aria-hidden className="shrink-0 text-text-muted" />
      </div>

      <RouteChain items={chainOf(journey)} />

      {reason ? <p className="m-0 text-sm text-text-muted">{reason}</p> : null}

      <div className="flex items-end justify-between gap-3">
        <p className="m-0 text-xl font-bold leading-tight text-text">
          {t("journey.aboutMinutes", { fallback: "Khoảng {{n}} phút", n: journey.totalMinutes })}
        </p>
        <p className="m-0 text-xl font-bold leading-tight text-primary">{formatVnd(journey.totalFareVnd)}</p>
      </div>

      <p className="m-0 flex flex-wrap gap-x-3 gap-y-0.5 text-sm text-text-muted">
        <span>
          {t("journey.statDistance", { fallback: "Quãng đường" })} <b className="font-semibold text-text">{formatKm(journey.totalDistanceM, locale)} km</b>
        </span>
        <span>
          {t("journey.statWalk", { fallback: "Đi bộ" })} <b className="font-semibold text-text">{journey.walkMetres.toLocaleString("vi-VN")} m</b>
        </span>
        <span>
          {t("journey.statTransfers", { fallback: "Chuyển tuyến" })} <b className="font-semibold text-text">{t("journey.routesCount", { fallback: "{{n}} tuyến", n: rides })}</b>
        </span>
      </p>
    </button>
  )
}
