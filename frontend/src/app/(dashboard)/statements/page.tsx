"use client"

import { FileTextOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function StatementsPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.statements", { fallback: "Sao kê đơn vị" })}
      icon={FileTextOutlined}
    />
  )
}
