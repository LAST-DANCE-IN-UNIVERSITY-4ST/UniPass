"use client"

import { QrcodeOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function CardPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.myCard", { fallback: "Thẻ của tôi & QR" })}
      icon={QrcodeOutlined}
    />
  )
}
