"use client"

import { WalletOutlined } from "@ant-design/icons"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export default function WalletPage() {
  const { t } = useTranslation()
  return (
    <PagePlaceholder
      title={t("nav.wallet", { fallback: "Ví điện tử" })}
      icon={WalletOutlined}
    />
  )
}
