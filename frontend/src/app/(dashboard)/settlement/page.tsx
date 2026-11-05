"use client"

import { CalculatorOutlined } from "@ant-design/icons"
import { PageHero } from "../../../components/layout/PageHero"
import { PagePlaceholder } from "../../../components/layout/PagePlaceholder"
import { SettlementJobsPanel } from "../../../features/settlement/components/SettlementJobsPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { useAuthStore } from "../../../stores/authStore"

export default function SettlementPage() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  // The API already enforces SETTLEMENT:RUN on every call this screen makes; this check only decides whether to
  // show the screen at all, so a passenger does not see a page of 403 errors (UNI-75 Q6).
  const canRunJobs = Boolean(user?.permissions.includes("SETTLEMENT:RUN"))

  if (!canRunJobs) {
    return (
      <PagePlaceholder
        title={t("nav.settlement", { fallback: "Chốt kỳ bù trừ" })}
        icon={CalculatorOutlined}
        description={t("settlement.needsPermission", { fallback: "Cần quyền vận hành bù trừ (SETTLEMENT:RUN) để xem mục này." })}
      />
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <PageHero title={t("nav.settlement", { fallback: "Chốt kỳ bù trừ" })} icon={CalculatorOutlined} />
      <SettlementJobsPanel />
    </div>
  )
}
