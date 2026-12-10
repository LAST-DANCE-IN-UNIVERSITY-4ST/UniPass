"use client"

import { InfoCircleFilled } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { FiledApplicationViewButton } from "../../entitlement/components/FiledApplication"

/**
 * Short notice at the top of the ticket picker while a concession application waits for staff. It never blocks the purchase and
 * never promises a refund (UNI-97 SPECS 4.16 Q110, Q113).
 */
export function PendingPurchaseNotice({ application }: { application: EntitlementApplicationDto }) {
  const { t } = useTranslation()
  return (
    <div role="status" className="mb-4 flex items-center gap-3 rounded-2xl border border-warning/40 bg-warning-soft p-3.5 sm:p-4">
      <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-surface text-xl text-warning shadow-card" aria-hidden>
        <InfoCircleFilled />
      </span>
      <div className="min-w-0 flex-1">
        <p className="m-0 text-base font-bold leading-snug text-text">
          {t("ticket.pendingPurchase.title", { fallback: "Hồ sơ của bạn đang chờ duyệt" })}
        </p>
        <p className="m-0 text-sm leading-snug text-text-muted">
          {t("ticket.pendingPurchase.body", { fallback: "Vé mua bây giờ tính giá phổ thông." })}
        </p>
      </div>
      <FiledApplicationViewButton application={application} />
    </div>
  )
}
