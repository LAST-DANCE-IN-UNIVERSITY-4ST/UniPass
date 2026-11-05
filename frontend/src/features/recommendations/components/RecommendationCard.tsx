"use client"

import { BulbOutlined } from "@ant-design/icons"
import { Empty, Skeleton } from "antd"
import { useEffect, useState } from "react"
import { FormPanel, FormPanelRow } from "../../../components/layout/FormPanel"
import { PageHero } from "../../../components/layout/PageHero"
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

  return (
    <div className="flex flex-col gap-4">
      <PageHero title={t("recommendation.title", { fallback: "Gợi ý vé" })} icon={BulbOutlined} />
      {loading && <Skeleton active paragraph={{ rows: 4 }} />}
      {!loading && !recommendation && <Empty description={t("recommendation.empty", { fallback: "Chưa có gợi ý nào cho bạn" })} />}
      {!loading && recommendation && (
        <FormPanel>
          <FormPanelRow label={t("recommendation.recommendedProductLabel", { fallback: "Gói đề xuất" })}>
            <span className="font-semibold">{productLabel(t, recommendation.recommendedProductCode)}</span>
          </FormPanelRow>
          <FormPanelRow label={t("recommendation.savingLabel", { fallback: "Có thể tiết kiệm" })}>
            <span className="text-lg font-bold" style={{ color: "var(--color-primary)" }}>
              {recommendation.estimatedSavingVnd.toLocaleString("vi-VN")}đ
            </span>
          </FormPanelRow>
          <FormPanelRow label={t("recommendation.baselineLabel", { fallback: "Chi phí hiện tại nếu trả theo lượt" })}>
            {recommendation.baselineCostVnd.toLocaleString("vi-VN")}đ
          </FormPanelRow>
          <FormPanelRow label={t("recommendation.validUntilLabel", { fallback: "Có hiệu lực đến" })} last>
            {new Date(recommendation.validUntil).toLocaleDateString("vi-VN")}
          </FormPanelRow>
        </FormPanel>
      )}
    </div>
  )
}
