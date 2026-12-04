"use client"

import Link from "next/link"
import { Button } from "antd"
import { CheckCircleFilled, CompassOutlined, QrcodeOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { PurchaseStepShell } from "./PurchaseStepShell"

type Props = {
  /** The FREE entitlement in force; its end date, when it has one, is shown so the rider knows when to renew. */
  entitlement: EntitlementApplicationDto | null
}

/**
 * Shown on the home page instead of the ticket picker when the rider holds a FREE entitlement in force: no ticket to buy,
 * just tap. Source: docs/database/03-passenger-identity-entitlement.md §4.4 (FREE > time pass > wallet), UNI-97.
 */
export function FreeRideNotice({ entitlement }: Props) {
  const { t } = useTranslation()
  const validTo = entitlement?.validTo ? new Date(entitlement.validTo).toLocaleDateString("vi-VN") : null

  const steps = [
    t("ticket.purchase.freeStep1", { fallback: "Mở mã QR trong Vé của tôi, hoặc dùng thẻ đã kích hoạt." }),
    t("ticket.purchase.freeStep2", { fallback: "Quẹt khi lên xe buýt hoặc vào ga metro." }),
    t("ticket.purchase.freeStep3", { fallback: "Quẹt lại khi xuống xe để ghi đủ chuyến đi." }),
  ]

  return (
    <PurchaseStepShell
      icon={CheckCircleFilled}
      title={t("ticket.purchase.freeNoTicketTitle", { fallback: "Bạn được miễn tiền vé" })}
      subtitle={t("ticket.purchase.freeNoTicketHint", {
        fallback: "Bạn không cần mua vé. Chỉ cần quẹt thẻ khi lên và xuống xe.",
      })}
      footer={
        <>
          <Link href="/tickets">
            <Button type="primary" size="large" icon={<QrcodeOutlined />} className="h-12 rounded-full font-semibold">
              {t("ticket.purchase.freeOpenQr", { fallback: "Mở mã QR đi xe" })}
            </Button>
          </Link>
          <Link href="/trips">
            <Button size="large" icon={<CompassOutlined />} className="h-12 rounded-full font-semibold">
              {t("ticket.purchase.freeViewTrips", { fallback: "Xem chuyến đi của tôi" })}
            </Button>
          </Link>
        </>
      }
    >
      <ol className="m-0 flex list-none flex-col gap-3 rounded-2xl border border-border bg-surface p-5 shadow-card">
        {steps.map((text, index) => (
          <li key={text} className="flex items-start gap-3 text-sm text-text">
            <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-primary text-xs font-bold text-text-inverse">
              {index + 1}
            </span>
            <span>{text}</span>
          </li>
        ))}
        {validTo ? (
          <li className="border-t border-border pt-3 text-xs text-text-muted">
            {t("ticket.purchase.freeValidTo", { fallback: "Quyền miễn tiền vé có hiệu lực đến hết ngày {date}." }).replace(
              "{date}",
              validTo,
            )}
          </li>
        ) : null}
      </ol>
    </PurchaseStepShell>
  )
}
