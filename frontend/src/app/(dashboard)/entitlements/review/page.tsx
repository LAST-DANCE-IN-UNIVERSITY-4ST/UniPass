"use client"

import { Card, Result } from "antd"
import { AuditOutlined } from "@ant-design/icons"
import { PageHero } from "../../../../components/layout/PageHero"
import { EntitlementReviewPanel } from "../../../../features/entitlement/components/EntitlementReviewPanel"
import { useAuthStore } from "../../../../stores/authStore"
import { useTranslation } from "../../../../lib/i18n/i18nContext"

export default function EntitlementReviewPage() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const canReview = Boolean(user?.permissions?.includes("ENTITLEMENT:REVIEW"))

  if (!user) return null

  if (!canReview) {
    return (
      <Result
        status="403"
        title={t("entitlement.forbiddenTitle", { fallback: "Không có quyền duyệt" })}
        subTitle={t("entitlement.forbiddenDesc", {
          fallback: "Chỉ tài khoản SUPPORT_AGENT (FMC chăm sóc KH) được duyệt minh chứng miễn giảm.",
        })}
      />
    )
  }

  return (
    <div className="space-y-6 w-full">
      <PageHero
        icon={AuditOutlined}
        title={t("entitlement.reviewTitle", { fallback: "Duyệt hồ sơ miễn giảm" })}
        subtitle={t("nav.entitlementReview", { fallback: "Duyệt miễn giảm" })}
      />
      <Card className="rounded-lg border-border bg-surface w-full">
        <EntitlementReviewPanel />
      </Card>
    </div>
  )
}
