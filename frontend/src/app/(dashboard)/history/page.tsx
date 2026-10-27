"use client"

import { HistoryOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function HistoryPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.history", { fallback: "Lịch sử chuyến đi" })}
      icon={HistoryOutlined}
    />
  )
}
