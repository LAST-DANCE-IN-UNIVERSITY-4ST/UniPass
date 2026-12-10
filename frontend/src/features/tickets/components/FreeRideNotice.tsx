"use client"

import Link from "next/link"
import { Alert, Button, Descriptions, Tag } from "antd"
import { CheckCircleFilled, CompassOutlined, QrcodeOutlined } from "@ant-design/icons"
import type { Translate } from "../../../lib/i18n/i18nContext"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import type { PassengerTicket } from "../../../types/ticket"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { formatUserWhen } from "../../profile/lib/formatUserWhen"

type Props = {
  /** The FREE entitlement in force (highest benefit — no priority profile on this screen). */
  entitlement: EntitlementApplicationDto | null
  /** Optional month pass still on file; only used for a short refund note, not as the main profile. */
  pass?: PassengerTicket | null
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

/** Approved FREE: chỉ chi tiết hồ sơ miễn phí đang dùng (FREE > ưu tiên). */
export function FreeRideNotice({ entitlement, pass = null }: Props) {
  const { t } = useTranslation()
  const subject = entitlement ? entitlementDisplayName(entitlement.entitlementCode, t) : null
  const proofHref = "/profile#passenger-verify-history"

  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-4">
      <div className="flex flex-col items-center gap-2 rounded-2xl border border-primary/25 bg-primary-soft px-4 py-5 text-center shadow-card">
        <span className="flex h-12 w-12 items-center justify-center rounded-full bg-surface text-2xl text-primary">
          <CheckCircleFilled aria-hidden />
        </span>
        <p className="m-0 text-lg font-bold text-text">
          {t("ticket.purchase.freeHeroTitle", { fallback: "Quý khách được miễn tiền vé" })}
        </p>
        <p className="m-0 max-w-md text-sm text-text-muted">
          {t("ticket.purchase.freeOwnedHint", { fallback: "Chi tiết hồ sơ miễn giảm bên dưới." })}
        </p>
      </div>

      <section className="rounded-2xl border border-border bg-surface p-4 shadow-card sm:p-5">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
          <h2 className="m-0 text-base font-bold text-text">
            {t("ticket.purchase.freeProfileTitle", { fallback: "Hồ sơ miễn giảm" })}
          </h2>
          <Tag color="success" className="m-0">
            {t("profile.benefits.approved", { fallback: "Đã duyệt" })}
          </Tag>
        </div>
        <Descriptions column={{ xs: 1, sm: 2 }} size="small" className="[&_.ant-descriptions-item-label]:text-text-muted">
          <Descriptions.Item label={t("entitlement.type", { fallback: "Đối tượng" })}>
            {subject ?? t("ticket.purchase.freeNoTicketTitle", { fallback: "Miễn vé" })}
          </Descriptions.Item>
          <Descriptions.Item label={t("ticket.purchase.priorityValidLabel", { fallback: "Hiệu lực hồ sơ" })}>
            {entitlement ? concessionRange(entitlement, t) : "—"}
          </Descriptions.Item>
        </Descriptions>
        <Link href={proofHref} className="mt-3 inline-block text-sm font-semibold text-primary">
          {t("ticket.purchase.viewFiled", { fallback: "Xem chi tiết hồ sơ đã nộp" })}
        </Link>
      </section>

      {pass ? (
        <Alert
          type="info"
          showIcon
          message={t("ticket.purchase.freeRefundLine", {
            fallback: "Vé tháng không bị hủy. Phần chênh lệch từ ngày duyệt được hoàn về ví.",
          })}
        />
      ) : null}

      <div className="flex flex-wrap justify-center gap-3">
        <Link href="/tickets">
          <Button type="primary" size="large" icon={<QrcodeOutlined />} className="h-12 rounded-full font-semibold">
            {t("ticket.purchase.freeOpenQr", { fallback: "Mở mã QR đi xe" })}
          </Button>
        </Link>
        <Link href="/trips?tab=history">
          <Button size="large" icon={<CompassOutlined />} className="h-12 rounded-full font-semibold">
            {t("ticket.purchase.freeViewTrips", { fallback: "Xem chuyến đi của tôi" })}
          </Button>
        </Link>
      </div>
    </div>
  )
}