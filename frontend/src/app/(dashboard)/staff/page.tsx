"use client"

import { TeamOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function StaffPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.staff", { fallback: "Quản lý nhân viên" })}
      icon={TeamOutlined}
    />
  )
}
