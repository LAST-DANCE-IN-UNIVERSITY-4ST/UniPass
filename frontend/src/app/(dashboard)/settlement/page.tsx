"use client"

import { CalculatorOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function SettlementPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.settlement", { fallback: "Chốt kỳ bù trừ" })}
      icon={CalculatorOutlined}
    />
  )
}
