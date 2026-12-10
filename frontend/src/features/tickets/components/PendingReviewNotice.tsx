"use client"

import { ClockCircleFilled } from "@ant-design/icons"
import { Button } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { FiledApplicationViewButton } from "../../entitlement/components/FiledApplication"

type Props = {
  application: EntitlementApplicationDto | null
  /** Back to the home chooser. */
  onLeave?: () => void
}

/**
 * The screen after an application is filed, and every time the passenger opens the registration while it waits for staff:
 * one status, one line, one button. There is no submit and no edit here (UNI-97 SPECS 4.16 Q112).
 */
export function PendingReviewNotice({ application, onLeave }: Props) {
  const { t } = useTranslation()
  const subject = application ? entitlementDisplayName(application.entitlementCode, t) : ""

  return (
    <div className="relative mx-auto flex w-full max-w-md flex-col items-center gap-4 rounded-2xl border border-border bg-surface px-6 py-10 text-center shadow-card">
      {application ? <FiledApplicationViewButton application={application} className="!absolute right-3 top-3" /> : null}
      <span className="flex h-20 w-20 items-center justify-center rounded-full bg-primary-soft text-4xl text-primary" aria-hidden>
        <ClockCircleFilled />
      </span>
      <h2 className="m-0 text-xl font-bold text-text">{t("home.freeFlow.pendingReviewTitle", { fallback: "Hồ sơ đang chờ duyệt" })}</h2>
      <p className="m-0 text-base leading-relaxed text-text-muted">
        {t("home.freeFlow.pendingReviewBody", {
          subject,
          fallback: "Bạn đang có hồ sơ {{subject}} chờ duyệt. Thời gian xử lý tối đa 03 ngày làm việc.",
        })}
      </p>
      {onLeave ? (
        <Button type="primary" size="large" className="mt-2 h-12 min-w-56 rounded-full font-semibold" onClick={onLeave}>
          {t("home.freeFlow.returnHome", { fallback: "Về trang chủ" })}
        </Button>
      ) : null}
    </div>
  )
}
