"use client"

import Link from "next/link"
import { Alert, Button, Tag } from "antd"
import { QrcodeOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import type { PassengerTicket } from "../../../types/ticket"
import { FiledApplicationViewButton } from "../../entitlement/components/FiledApplication"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
import { formatUserWhen } from "../../profile/lib/formatUserWhen"
import { productLabel } from "../lib/productLabel"

type Props = {
  application: EntitlementApplicationDto
  /** The paid pass still in force. Null when the rider has not bought one. */
  pass: PassengerTicket | null
  /** The approved priority profile, when one is still on the account. */
  priority: EntitlementApplicationDto | null
}

function filedOn(application: EntitlementApplicationDto): string | null {
  const uploaded = (application.evidenceFiles ?? [])
    .map((file) => file.uploadedAt)
    .filter((value) => value.length > 0)
    .sort()
  return uploaded[0] ?? application.validFrom ?? null
}

/** Buy-ticket while a free application is pending: the paid pass stays visible, then the application under review. */
export function PendingPassNotice({ application, pass, priority }: Props) {
  const { t } = useTranslation()
  const subject = entitlementDisplayName(application.entitlementCode, t)
  const filed = filedOn(application)
  const product = pass ? productLabel(t, pass.productCode) : ""
  const priorityName = priority ? entitlementDisplayName(priority.entitlementCode, t) : null
  const passTitle =
    pass == null
      ? ""
      : pass.riderClass === "PRIORITY" && priorityName
        ? t("ticket.purchase.passPriorityName", {
            product,
            subject: priorityName,
            fallback: "{{product}} (Ưu tiên · {{subject}})",
          })
        : pass.riderClass === "PRIORITY"
          ? t("ticket.purchase.passPriority", { product, fallback: "{{product}} (Ưu tiên)" })
          : product
  const until = pass?.validTo
    ? t("ticket.purchase.pendingReviewUntil", {
        to: formatUserWhen(pass.validTo),
        fallback: " đến hết {{to}}",
      })
    : ""
  const range =
    pass?.validFrom && pass.validTo
      ? t("ticket.purchase.passRange", {
          from: formatUserWhen(pass.validFrom),
          to: formatUserWhen(pass.validTo),
          fallback: "Hiệu lực: {{from}} – {{to}}",
        })
      : pass?.validTo
        ? t("ticket.purchase.passUntil", {
            to: formatUserWhen(pass.validTo),
            fallback: "Hiệu lực đến {{to}}",
          })
        : t("ticket.statusNoteIssued", {
            fallback: "Hạn dùng bắt đầu khi bạn quẹt lần đầu tại cổng.",
          })

  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-4">
      {pass ? (
        <section className="rounded-2xl border border-border bg-surface p-4 shadow-card sm:p-5">
          <div className="flex flex-wrap items-start justify-between gap-3">
            <div className="min-w-0">
              <h2 className="m-0 text-base font-bold text-text sm:text-lg">{passTitle}</h2>
              <p className="m-0 mt-1 text-sm text-text-muted">{range}</p>
              <p className="m-0 mt-1 text-sm font-semibold tabular-nums text-text">
                {t("ticket.purchase.passPaid", {
                  amount: pass.pricePaidVnd.toLocaleString("vi-VN"),
                  fallback: "Đã trả {{amount}}đ",
                })}
              </p>
            </div>
            <Tag color="success" className="m-0">
              {t("ticket.purchase.passActive", { fallback: "Đang hoạt động" })}
            </Tag>
          </div>
          <Link href="/tickets" className="mt-4 inline-block">
            <Button type="primary" size="large" icon={<QrcodeOutlined />} className="h-12 rounded-full font-semibold">
              {t("ticket.purchase.freeOpenQr", { fallback: "Mở mã QR đi xe" })}
            </Button>
          </Link>
        </section>
      ) : null}

      <div className="relative">
        <FiledApplicationViewButton application={application} className="!absolute right-3 top-3 z-10" />
        <Alert
          type="info"
          showIcon
          message={t("ticket.purchase.pendingReviewTitle", {
            subject,
            fallback: "Đang xét duyệt hồ sơ miễn phí: {{subject}}",
          })}
          description={
            <div className="flex flex-col gap-2 pr-8">
              <span className="font-semibold">
                {t("ticket.purchase.pendingReviewWindow", { fallback: "Thời gian xử lý: 1–3 ngày làm việc" })}
              </span>
              {filed ? (
                <span>
                  {t("ticket.purchase.pendingReviewFiled", {
                    date: formatUserWhen(filed),
                    fallback: "Nộp ngày {{date}}",
                  })}
                </span>
              ) : null}
              <span>
                {pass
                  ? t("ticket.purchase.pendingReviewKeep", {
                      subject,
                      until,
                      fallback:
                        "Trong thời gian chờ duyệt hồ sơ {{subject}}, vé hiện tại của quý khách vẫn dùng được{{until}}. Quý khách không cần mua thêm vé lúc này. Quyền lợi miễn phí sẽ áp dụng khi hồ sơ được duyệt.",
                    })
                  : t("ticket.purchase.pendingReviewNoPass", {
                      subject,
                      fallback:
                        "Chưa có vé tháng đang dùng. Hồ sơ {{subject}} đang chờ duyệt. Miễn vé có hiệu lực sau khi được duyệt.",
                    })}
              </span>
            </div>
          }
        />
      </div>
    </div>
  )
}
