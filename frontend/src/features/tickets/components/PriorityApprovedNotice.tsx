"use client"

import Link from "next/link"
import { Button } from "antd"
import { CheckCircleFilled, CompassOutlined, ShoppingOutlined } from "@ant-design/icons"
import type { Translate } from "../../../lib/i18n/i18nContext"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { FiledApplicationViewButton } from "../../entitlement/components/FiledApplication"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { formatUserWhen } from "../../profile/lib/formatUserWhen"

type Props = {
  /** The approved priority file. The eye opens the same filed-application view as a free ride. */
  entitlement: EntitlementApplicationDto | null
  /** Opens the ticket shop, where the month pass is already half price. */
  onBuyTicket?: () => void
}

function concessionRange(entitlement: EntitlementApplicationDto, t: Translate): string {
  const from = entitlement.validFrom ? formatUserWhen(entitlement.validFrom) : null
  const until = entitlement.validTo
    ? formatUserWhen(entitlement.validTo)
    : t("ticket.purchase.concessionOpenEnded", { fallback: "Không giới hạn thời gian" })
  if (from && until) {
    return t("ticket.purchase.passRange", { from, to: until, fallback: "Hiệu lực: {{from}} – {{to}}" })
  }
  return t("ticket.purchase.passUntil", { to: until, fallback: "Hiệu lực đến {{to}}" })
}

/** Approved PRIORITY: the same confirmation card as a free ride, with the eye on the filed application. */
export function PriorityApprovedNotice({ entitlement, onBuyTicket }: Props) {
  const { t } = useTranslation()
  const subject = entitlement
    ? entitlementDisplayName(entitlement.entitlementCode, t)
    : t("ticket.purchase.priorityProfileTitle", { fallback: "Hồ sơ ưu tiên" })
  const name = entitlement?.passengerFullName?.trim()

  return (
    <section className="relative mx-auto w-full max-w-md overflow-hidden rounded-2xl border border-primary/20 bg-surface shadow-card">
      {entitlement ? <FiledApplicationViewButton application={entitlement} className="!absolute right-3 top-3 z-10" /> : null}

      <div className="flex flex-col items-center bg-primary-soft px-6 pb-6 pt-8 text-center">
        <span className="flex h-16 w-16 items-center justify-center rounded-full bg-surface text-3xl text-primary shadow-card">
          <CheckCircleFilled aria-hidden />
        </span>
        <h2 className="m-0 mt-4 text-xl font-bold leading-snug text-text">
          {t("ticket.purchase.priorityReadyTitle", { fallback: "Hồ sơ ưu tiên đã được duyệt" })}
        </h2>
        <p className="m-0 mt-2 text-base font-semibold text-primary">{subject}</p>
        {name ? <p className="m-0 mt-1 text-sm text-text-muted">{name}</p> : null}
        <span className="mt-3 inline-flex rounded-full bg-surface px-3 py-1 text-xs font-semibold text-success">
          {t("profile.benefits.approved", { fallback: "Đã duyệt" })}
        </span>
        {entitlement ? <p className="m-0 mt-3 text-sm leading-relaxed text-text-muted">{concessionRange(entitlement, t)}</p> : null}
      </div>

      <div className="flex flex-col gap-3 border-t border-border px-5 py-5">
        {onBuyTicket ? (
          <Button type="primary" size="large" block icon={<ShoppingOutlined />} className="h-12 rounded-full font-semibold" onClick={onBuyTicket}>
            {t("ticket.purchase.priorityBuyTicket", { fallback: "Mua vé" })}
          </Button>
        ) : null}
        <Link href="/trips?tab=history" className="w-full">
          <Button size="large" block icon={<CompassOutlined />} className="h-12 rounded-full font-semibold">
            {t("ticket.purchase.freeViewTrips", { fallback: "Xem chuyến đi của tôi" })}
          </Button>
        </Link>
      </div>
    </section>
  )
}
