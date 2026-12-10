"use client"

import Link from "next/link"
import { Button, Descriptions, Tag } from "antd"
import { CheckCircleFilled, QrcodeOutlined } from "@ant-design/icons"
import type { Translate } from "../../../lib/i18n/i18nContext"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import type { PassengerTicket } from "../../../types/ticket"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { formatUserWhen } from "../../profile/lib/formatUserWhen"
import { productLabel, ticketStatusLabel } from "../lib/productLabel"

type Props = {
  /** Approved priority profile. Omitted when the rider holds a standard pass only. */
  concession?: EntitlementApplicationDto | null
  pass: PassengerTicket | null
  /** Vé đang dùng: chỉ mở QR. Chưa có vé hiện tại: đi tới chọn vé. */
  mode: "hold" | "ready"
  onChoosePass?: () => void
}

function concessionRange(concession: EntitlementApplicationDto, t: Translate): string {
  const from = concession.validFrom ? formatUserWhen(concession.validFrom) : null
  const until = concession.validTo
    ? formatUserWhen(concession.validTo)
    : t("ticket.purchase.concessionOpenEnded", { fallback: "Không giới hạn thời gian" })
  if (from && until) {
    return t("ticket.purchase.passRange", { from, to: until, fallback: "Hiệu lực: {{from}} – {{to}}" })
  }
  return t("ticket.purchase.passUntil", { to: until, fallback: "Hiệu lực đến {{to}}" })
}

function passValidity(pass: PassengerTicket, t: Translate): string {
  if (pass.validFrom && pass.validTo) {
    return t("ticket.purchase.passRange", {
      from: formatUserWhen(pass.validFrom),
      to: formatUserWhen(pass.validTo),
      fallback: "Hiệu lực: {{from}} – {{to}}",
    })
  }
  if (pass.validTo) {
    return t("ticket.purchase.passUntil", {
      to: formatUserWhen(pass.validTo),
      fallback: "Hiệu lực đến {{to}}",
    })
  }
  return t("ticket.statusNoteIssued", {
    fallback: "Hạn dùng bắt đầu khi quý khách quẹt lần đầu tại cổng.",
  })
}

/** Chi tiết vé tháng ưu tiên và hồ sơ sinh viên trên màn Mua vé. */
export function PriorityPurchaseStatus({ concession = null, pass, mode, onChoosePass }: Props) {
  const { t } = useTranslation()
  const subject = concession ? entitlementDisplayName(concession.entitlementCode, t) : ""
  const product = pass ? productLabel(t, pass.productCode) : ""
  const passTitle =
    pass == null
      ? ""
      : pass.riderClass === "PRIORITY"
        ? t("ticket.purchase.passPriorityName", {
            product,
            subject,
            fallback: "{{product}} (Ưu tiên · {{subject}})",
          })
        : product

  const proofHref = `/profile#passenger-verify-history`

  const ownedPass = Boolean(pass && mode === "hold")

  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-4">
      {ownedPass ? (
        <div className="flex flex-col items-center gap-2 rounded-2xl border border-primary/25 bg-primary-soft px-4 py-5 text-center shadow-card">
          <span className="flex h-12 w-12 items-center justify-center rounded-full bg-surface text-2xl text-primary">
            <CheckCircleFilled aria-hidden />
          </span>
          <p className="m-0 text-lg font-bold text-text">
            {t("ticket.purchase.passOwnedTitle", { fallback: "Quý khách đã mua vé" })}
          </p>
          <p className="m-0 max-w-md text-sm text-text-muted">
            {concession
              ? t("ticket.purchase.passOwnedHint", { fallback: "Chi tiết vé và hồ sơ ưu tiên bên dưới." })
              : t("ticket.purchase.passOwnedHintStandard", { fallback: "Chi tiết vé bên dưới." })}
          </p>
        </div>
      ) : null}

      {pass ? (
        <section className="rounded-2xl border border-border bg-surface p-4 shadow-card sm:p-5">
          <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
            <h2 className="m-0 text-base font-bold text-text">
              {t("ticket.purchase.currentPassTitle", { fallback: "Vé đang dùng" })}
            </h2>
            <Tag color="success" className="m-0">
              {ticketStatusLabel(t, pass.status)}
            </Tag>
          </div>
          <Descriptions
            column={{ xs: 1, sm: 2 }}
            size="small"
            className="[&_.ant-descriptions-item-label]:text-text-muted"
          >
            <Descriptions.Item label={t("ticket.stepChoose", { fallback: "Loại vé" })}>{passTitle}</Descriptions.Item>
            <Descriptions.Item label={t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}>
              {formatUserWhen(pass.purchasedAt)}
            </Descriptions.Item>
            <Descriptions.Item label={t("ticket.purchase.passValidityLabel", { fallback: "Hiệu lực vé" })} span={2}>
              {passValidity(pass, t)}
            </Descriptions.Item>
            <Descriptions.Item label={t("ticket.purchase.passPaidLabel", { fallback: "Số tiền đã trả" })}>
              <span className="font-semibold tabular-nums text-primary">{pass.pricePaidVnd.toLocaleString("vi-VN")}đ</span>
            </Descriptions.Item>
          </Descriptions>
        </section>
      ) : null}

      {concession ? (
      <section className="rounded-2xl border border-border bg-surface p-4 shadow-card sm:p-5">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
          <h2 className="m-0 text-base font-bold text-text">
            {t("ticket.purchase.priorityProfileTitle", { fallback: "Hồ sơ ưu tiên" })}
          </h2>
          <Tag color="success" className="m-0">
            {t("profile.benefits.approved", { fallback: "Đã duyệt" })}
          </Tag>
        </div>
        <Descriptions column={{ xs: 1, sm: 2 }} size="small" className="[&_.ant-descriptions-item-label]:text-text-muted">
          <Descriptions.Item label={t("entitlement.type", { fallback: "Đối tượng" })}>{subject}</Descriptions.Item>
          <Descriptions.Item label={t("ticket.purchase.priorityValidLabel", { fallback: "Hiệu lực hồ sơ" })}>
            {concessionRange(concession, t)}
          </Descriptions.Item>
        </Descriptions>
        <Link href={proofHref} className="mt-3 inline-block text-sm font-semibold text-primary">
          {t("ticket.purchase.viewPriorityProof", { fallback: "Xem minh chứng đã nộp" })}
        </Link>
      </section>
      ) : null}

      <div className="flex flex-wrap justify-center gap-3">
        {mode === "hold" ? (
          <Link href="/tickets">
            <Button type="primary" size="large" icon={<QrcodeOutlined />} className="h-12 rounded-full font-semibold">
              {t("ticket.purchase.freeOpenQr", { fallback: "Mở mã QR đi xe" })}
            </Button>
          </Link>
        ) : (
          <Button type="primary" size="large" className="h-12 rounded-full font-semibold" onClick={onChoosePass}>
            {t("ticket.purchase.choosePass", { fallback: "Chọn vé" })}
          </Button>
        )}
      </div>
    </div>
  )
}