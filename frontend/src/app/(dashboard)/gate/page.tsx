"use client"

import { ScanOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function GatePage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.gate", { fallback: "Cổng soát vé" })}
      icon={ScanOutlined}
    />
  )
}
