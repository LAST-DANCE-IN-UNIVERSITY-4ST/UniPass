"use client"

import { DashboardOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function DashboardPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.dashboard", { fallback: "Tổng quan" })}
      icon={DashboardOutlined}
    />
  )
}
