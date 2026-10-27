"use client"

import { AlertOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function FraudAlertsPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.fraudAlerts", { fallback: "Cảnh báo gian lận" })}
      icon={AlertOutlined}
    />
  )
}
