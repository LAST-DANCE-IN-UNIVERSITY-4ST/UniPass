"use client"

import Link from "next/link"
import { Breadcrumb, Card, Result } from "antd"
import { AuditOutlined, HomeOutlined } from "@ant-design/icons"
import { EntitlementReviewPanel } from "../../../../features/entitlement/components/EntitlementReviewPanel"
import { useAuthStore } from "../../../../stores/authStore"
import { useTranslation } from "../../../../lib/i18n/i18nContext"
import { destinationFor } from "../../../../features/auth/lib/destination"

export default function EntitlementReviewPage() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const homeHref = user ? destinationFor(user) : "/dashboard"
  const canReview = Boolean(user?.permissions?.includes("ENTITLEMENT:REVIEW"))

  if (!user) return null

  if (!canReview) {
    return (
      <Result
        status="403"
        title={t("entitlement.forbiddenTitle", { fallback: "Không có quyền duyệt" })}
        subTitle={t("entitlement.forbiddenDesc", {
          fallback: "Cần quyền ENTITLEMENT:REVIEW (SYS_ADMIN hoặc SUPPORT_AGENT).",
        })}
      />
    )
  }

  return (
    <div className="space-y-6 w-full">
      <Breadcrumb
        items={[
          {
            title: (
              <Link href={homeHref} className="flex items-center gap-1.5 text-text-muted hover:text-primary">
                <HomeOutlined />
                <span>{t("nav.dashboard", { fallback: "Tổng quan" })}</span>
              </Link>
            ),
          },
          {
            title: (
              <span className="flex items-center gap-1 text-text font-medium">
                <AuditOutlined />
                <span>{t("nav.entitlementReview", { fallback: "Duyệt miễn giảm" })}</span>
              </span>
            ),
          },
        ]}
      />
      <Card
        title={t("entitlement.reviewTitle", { fallback: "Duyệt hồ sơ miễn giảm" })}
        className="rounded-lg border-border bg-surface w-full"
      >
        <EntitlementReviewPanel />
      </Card>
    </div>
  )
}
