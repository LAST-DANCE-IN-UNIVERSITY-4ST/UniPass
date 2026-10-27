"use client"

import { ScheduleOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function TicketsPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.tickets", { fallback: "Vé của tôi" })}
      icon={ScheduleOutlined}
    />
  )
}
