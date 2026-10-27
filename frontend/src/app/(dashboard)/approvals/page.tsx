"use client"

import { CheckCircleOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function ApprovalsPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.approvals", { fallback: "Duyệt bù trừ" })}
      icon={CheckCircleOutlined}
    />
  )
}
