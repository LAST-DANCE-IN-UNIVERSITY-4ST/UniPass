"use client"

import { HistoryOutlined } from "@ant-design/icons"
import { PageHero } from "../../../components/layout/PageHero"
import { RideHistoryList } from "../../../features/ride/components/RideHistoryList"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function HistoryPage() {
  const { t } = useTranslation()
  return (
    <div className="flex flex-col gap-4">
      <PageHero
        title={t("nav.history", { fallback: "Lịch sử chuyến đi" })}
        subtitle={t("ride.subtitle", {
          fallback: "Danh sách tuyến đã đi. Bấm Xem chi tiết để xem giờ lên, giờ xuống và cước.",
        })}
        icon={HistoryOutlined}
      />
      <RideHistoryList />
    </div>
  )
}
