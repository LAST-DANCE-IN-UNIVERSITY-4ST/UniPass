"use client"

import { Alert, Button } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"

type Props = {
  application: EntitlementApplicationDto | null
  /** Back to the home chooser. */
  onLeave?: () => void
}

/** Same notice on priority registration and on buy-ticket while a concession file is still pending. */
export function PendingReviewNotice({ application, onLeave }: Props) {
  const { t } = useTranslation()
  const subject = application ? entitlementDisplayName(application.entitlementCode, t) : ""

  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-4">
      <Alert
        type="info"
        showIcon
        message={t("home.freeFlow.pendingReviewTitle", { fallback: "Hồ sơ đang chờ duyệt" })}
        description={t("home.freeFlow.pendingReviewBody", {
          subject,
          fallback: "Bạn đang có hồ sơ {{subject}} chờ duyệt. Thời gian xử lý tối đa 03 ngày làm việc.",
        })}
      />
      {onLeave ? (
        <Button type="primary" size="large" className="h-12 rounded-full font-semibold" onClick={onLeave}>
          {t("home.freeFlow.returnHome", { fallback: "Trở về" })}
        </Button>
      ) : null}
    </div>
  )
}
