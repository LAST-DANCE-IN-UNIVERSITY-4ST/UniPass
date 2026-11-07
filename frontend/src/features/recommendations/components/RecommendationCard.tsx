"use client"

import { BulbOutlined } from "@ant-design/icons"
import { Empty, Skeleton } from "antd"
import { useEffect, useState } from "react"
import { FormPanel, FormPanelRow } from "../../../components/layout/FormPanel"
import { PageHero } from "../../../components/layout/PageHero"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { refreshMySuggestion } from "../../../services/ticketRecommendationService"
import { productLabel } from "../../tickets/lib/productLabel"
import type { TicketSuggestion } from "../../../types/ticket"

function vnd(amount: number): string {
  return `${amount.toLocaleString("vi-VN")}đ`
}

/** Opens Gợi ý vé and shows the server comparison. This screen never calculates a fare. */
export function RecommendationCard() {
  const { t } = useTranslation()
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [suggestion, setSuggestion] = useState<TicketSuggestion | null>(null)

  useEffect(() => {
    let cancelled = false
    refreshMySuggestion()
      .then((value) => {
        if (!cancelled) setSuggestion(value)
      })
      .catch((err: unknown) => {
        if (!cancelled) {
          setError(err instanceof ApiError && err.message ? err.message : t("recommendation.loadError", { fallback: "Không tính được gợi ý vé" }))
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  const showSuggestion = suggestion?.suggested === true
  const showComparison = suggestion !== null && !suggestion.suggested && suggestion.ridesCount > 0

  return (
    <div className="flex flex-col gap-4">
      <PageHero
        title={t("recommendation.title", { fallback: "Gợi ý vé" })}
        subtitle={t("recommendation.subtitle", {
          fallback: "Gói đề xuất từ lịch sử chuyến đi. Hệ thống không tự ghi số tiền.",
        })}
        icon={BulbOutlined}
      />
      {loading && <Skeleton active paragraph={{ rows: 4 }} />}
      {!loading && error && <Empty description={error} />}
      {!loading && !error && !suggestion && (
        <Empty description={t("recommendation.empty", { fallback: "Chưa có chuyến đã xuống xe trong 30 ngày gần nhất, nên chưa có gợi ý." })} />
      )}
      {!loading && !error && suggestion && !showSuggestion && !showComparison && (
        <Empty description={t("recommendation.empty", { fallback: "Chưa có chuyến đã xuống xe trong 30 ngày gần nhất, nên chưa có gợi ý." })} />
      )}
      {!loading && !error && showComparison && suggestion && (
        <>
          <p className="m-0 text-sm" style={{ color: "var(--color-text-muted)" }}>
            {t("recommendation.notCheaper", {
              fallback: "Trả theo lượt trong 30 ngày gần nhất vẫn rẻ hơn gói vé, nên chưa gợi ý đổi.",
            })}
          </p>
          <FormPanel>
            <FormPanelRow label={t("recommendation.baselineLabel", { fallback: "Chi phí hiện tại nếu trả theo lượt" })}>
              {vnd(suggestion.baselineCostVnd)}
            </FormPanelRow>
            <FormPanelRow label={t("recommendation.recommendedProductLabel", { fallback: "Gói đề xuất" })}>
              <span className="font-semibold">{productLabel(t, suggestion.recommendedProductCode)}</span>
            </FormPanelRow>
            <FormPanelRow label={t("recommendation.cheapestLabel", { fallback: "Gói rẻ nhất cho 30 ngày" })}>
              {vnd(suggestion.cheapestScaledVnd)}
            </FormPanelRow>
            <FormPanelRow label={t("recommendation.savingLabel", { fallback: "Có thể tiết kiệm" })} last>
              {vnd(suggestion.estimatedSavingVnd)}
            </FormPanelRow>
          </FormPanel>
        </>
      )}
      {!loading && !error && showSuggestion && suggestion && (
        <FormPanel>
          <FormPanelRow label={t("recommendation.recommendedProductLabel", { fallback: "Gói đề xuất" })}>
            <span className="font-semibold">{productLabel(t, suggestion.recommendedProductCode)}</span>
          </FormPanelRow>
          <FormPanelRow label={t("recommendation.savingLabel", { fallback: "Có thể tiết kiệm" })}>
            <span className="text-lg font-bold" style={{ color: "var(--color-primary)" }}>
              {vnd(suggestion.estimatedSavingVnd)}
            </span>
          </FormPanelRow>
          <FormPanelRow label={t("recommendation.baselineLabel", { fallback: "Chi phí hiện tại nếu trả theo lượt" })}>
            {vnd(suggestion.baselineCostVnd)}
          </FormPanelRow>
          <FormPanelRow label={t("recommendation.validUntilLabel", { fallback: "Có hiệu lực đến" })} last>
            {suggestion.validUntil ? new Date(suggestion.validUntil).toLocaleDateString("vi-VN") : ""}
          </FormPanelRow>
        </FormPanel>
      )}
    </div>
  )
}
