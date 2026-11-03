"use client"

import { Spin } from "antd"
import { useEffect, useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchMyActiveRecommendation } from "../../../services/ticketRecommendationService"
import { productLabel } from "../../tickets/lib/productLabel"
import type { TicketRecommendation } from "../../../types/ticket"

/** T16c: xem gợi ý (S, phụ thuộc T15). Chỉ hiện số tiền và gói đã tính sẵn ở server (UNI-37); không tính gì ở đây. */
export function RecommendationCard() {
  const { t } = useTranslation()
  const [loading, setLoading] = useState(true)
  const [recommendation, setRecommendation] = useState<TicketRecommendation | null>(null)

  useEffect(() => {
    let cancelled = false
    fetchMyActiveRecommendation()
      .then((value) => {
        if (!cancelled) setRecommendation(value)
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  if (loading) {
    return (
      <div className="flex justify-center p-10">
        <Spin />
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-xl font-bold text-text">{t("recommendation.title", { fallback: "Gợi ý vé" })}</h1>
      {!recommendation && <p className="text-text-muted">{t("recommendation.empty", { fallback: "Chưa có gợi ý nào cho bạn" })}</p>}
      {recommendation && (
        <div className="flex flex-col gap-3 rounded-xl border border-border bg-surface p-6">
          <div className="flex items-center justify-between">
            <span className="text-text-muted">{t("recommendation.recommendedProductLabel", { fallback: "Gói đề xuất" })}</span>
            <span className="font-semibold text-text">{productLabel(t, recommendation.recommendedProductCode)}</span>
          </div>
          <div className="flex items-center justify-between text-lg">
            <span className="text-text-muted">{t("recommendation.savingLabel", { fallback: "Có thể tiết kiệm" })}</span>
            <span className="font-bold text-primary">{recommendation.estimatedSavingVnd.toLocaleString("vi-VN")}đ</span>
          </div>
          <div className="flex items-center justify-between text-sm">
            <span className="text-text-muted">{t("recommendation.baselineLabel", { fallback: "Chi phí hiện tại nếu trả theo lượt" })}</span>
            <span className="text-text">{recommendation.baselineCostVnd.toLocaleString("vi-VN")}đ</span>
          </div>
          <div className="flex items-center justify-between text-sm">
            <span className="text-text-muted">{t("recommendation.validUntilLabel", { fallback: "Có hiệu lực đến" })}</span>
            <span className="text-text">{new Date(recommendation.validUntil).toLocaleDateString("vi-VN")}</span>
          </div>
        </div>
      )}
    </div>
  )
}
