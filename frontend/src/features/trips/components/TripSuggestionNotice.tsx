"use client"

import { BulbOutlined } from "@ant-design/icons"
import { Alert } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"

/** Trip suggestions are not built yet; the card says so and calls no suggestion API (UNI-80 Q3). */
export function TripSuggestionNotice() {
  const { t } = useTranslation()
  return (
    <section className="overflow-hidden rounded-2xl border border-border bg-surface shadow-card">
      <div className="flex flex-col items-center gap-3 px-5 py-10 text-center">
        <span aria-hidden className="flex h-12 w-12 items-center justify-center rounded-full bg-primary-soft text-2xl text-primary">
          <BulbOutlined />
        </span>
        <h2 className="m-0 text-base font-bold text-text sm:text-lg">
          {t("trips.suggestTitle", { fallback: "Gợi ý chuyến đi" })}
        </h2>
        <Alert
          type="info"
          showIcon
          title={t("trips.suggestInDevelopment", {
            fallback: "Tính năng đang phát triển. Bạn có thể dùng Tìm chuyến để xem giờ chạy và bản đồ tuyến.",
          })}
          className="max-w-md text-left"
        />
      </div>
    </section>
  )
}
