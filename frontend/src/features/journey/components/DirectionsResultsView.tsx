"use client"

import { ArrowLeftOutlined, SwapOutlined } from "@ant-design/icons"
import { Alert, Button, Tag } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { emptyReasonText, rankingReasonText } from "../lib/journeyText"
import type { JourneyRecommendResponse } from "../types"
import { RouteSummaryCard } from "./RouteSummaryCard"

type DirectionsResultsViewProps = {
  result: JourneyRecommendResponse
  loading: boolean
  onBack: () => void
  onSwap: () => void
  onSelect: (rank: number) => void
}

/** "Kết quả tìm đường": a plain title row with a back button, the start and end with a swap button, then one card per journey. */
export function DirectionsResultsView({ result, loading, onBack, onSwap, onSelect }: DirectionsResultsViewProps) {
  const { t } = useTranslation()

  return (
    <div className="flex flex-col gap-3">
      <header className="flex items-center gap-1">
        <Button
          type="text"
          size="large"
          aria-label={t("journey.back", { fallback: "Quay lại" })}
          icon={<ArrowLeftOutlined />}
          onClick={onBack}
        />
        <h1 className="m-0 min-w-0 flex-1 text-lg font-bold text-text">{t("journey.resultsTitle", { fallback: "Kết quả tìm đường" })}</h1>
      </header>

      <section className="flex items-center gap-2 rounded-2xl border border-border bg-surface p-3 shadow-card">
        <ol className="relative m-0 flex min-w-0 flex-1 list-none flex-col gap-3 p-0">
          <span aria-hidden className="absolute bottom-4 left-[11px] top-5 w-0 border-l-2 border-dotted border-border" />
          <li className="relative flex items-start gap-3">
            <span aria-hidden className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-primary text-xs font-bold text-text-inverse">
              A
            </span>
            <span className="min-w-0 break-words text-sm font-medium text-text">{result.origin.label}</span>
          </li>
          <li className="relative flex items-start gap-3">
            <span aria-hidden className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-warning text-xs font-bold text-text-inverse">
              B
            </span>
            <span className="min-w-0 break-words text-sm font-medium text-text">{result.destination.label}</span>
          </li>
        </ol>
        <Button
          shape="circle"
          size="large"
          loading={loading}
          aria-label={t("journey.swap", { fallback: "Đổi điểm đi và điểm đến" })}
          title={t("journey.swap", { fallback: "Đổi điểm đi và điểm đến" })}
          icon={<SwapOutlined className="rotate-90" />}
          onClick={onSwap}
        />
      </section>

      {result.hasPass ? (
        <Alert type="info" showIcon title={t("journey.hasPass", { fallback: "Vé thời gian của bạn bao gồm các chặng này." })} />
      ) : null}

      {result.journeys.length > 0 ? (
        <p className="m-0 flex flex-wrap items-center gap-2 text-sm text-text-muted">
          {result.rankingModel === "FALLBACK_RULE" ? (
            <Tag className="m-0">{t("journey.ruleRanked", { fallback: "Xếp hạng theo quy tắc" })}</Tag>
          ) : (
            <Tag color="processing" className="m-0">
              {t("journey.aiRanked", { fallback: "AI xếp hạng" })}
            </Tag>
          )}
        </p>
      ) : null}

      {result.journeys.length === 0 ? (
        <Alert type="warning" showIcon title={emptyReasonText(result.emptyReason, t)} />
      ) : (
        <ul className="m-0 flex list-none flex-col gap-3 p-0">
          {result.journeys.map((journey) => (
            <li key={journey.rank}>
              <RouteSummaryCard
                journey={journey}
                reason={journey.recommended ? rankingReasonText(journey, result.journeys[1], t) : ""}
                onSelect={() => onSelect(journey.rank)}
              />
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
