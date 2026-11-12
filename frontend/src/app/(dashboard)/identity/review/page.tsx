"use client"

import { Card, Result } from "antd"
import { IdcardOutlined } from "@ant-design/icons"
import { PageHero } from "../../../../components/layout/PageHero"
import { IdentityReviewPanel } from "../../../../features/identity/components/IdentityReviewPanel"
import { useAuthStore } from "../../../../stores/authStore"
import { useTranslation } from "../../../../lib/i18n/i18nContext"

export default function IdentityReviewPage() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const canReview = Boolean(user?.permissions?.includes("IDENTITY:REVIEW"))

  if (!user) return null

  if (!canReview) {
    return (
      <Result
        status="403"
        title={t("identity.forbiddenTitle", { fallback: "Không có quyền duyệt" })}
        subTitle={t("identity.forbiddenDesc", {
          fallback: "Chỉ tài khoản SUPPORT_AGENT (FMC chăm sóc KH) được duyệt xác thực danh tính.",
        })}
      />
    )
  }

  return (
    <div className="space-y-6 w-full">
      <PageHero
        icon={IdcardOutlined}
        title={t("identity.reviewTitle", { fallback: "Duyệt xác thực danh tính" })}
        subtitle={t("nav.identityReview", { fallback: "Duyệt danh tính" })}
      />
      <Card className="rounded-lg border-border bg-surface w-full">
        <IdentityReviewPanel />
      </Card>
    </div>
  )
}
