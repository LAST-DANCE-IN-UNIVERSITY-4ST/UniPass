"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import { Alert, Button, Skeleton, Tag } from "antd"
import { CheckOutlined, PrinterOutlined, WalletOutlined } from "@ant-design/icons"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getRefundReceipt } from "../../../services/refundReceiptService"
import type { RefundReceipt } from "../../../types/refund"
import { formatDate, formatDateTime } from "../../clearing/lib/clearingFormat"
import { productLabel } from "../../tickets/lib/productLabel"

type Props = { receiptId: string }

type Load = { status: "loading" } | { status: "ready"; receipt: RefundReceipt } | { status: "notFound" } | { status: "error" }

function money(value: number): string {
  return `${value.toLocaleString("vi-VN")}đ`
}

/**
 * The refund bill a rider opens from the refund notification: banner with the amount, the facts of the approval, one row
 * per refunded month pass (price paid, concession price, days covered, refund) and how the refund was worked out.
 * Every figure comes from the server; nothing is computed here (UNI-90 SPECS 4b R6 to R9).
 */
export function RefundReceiptView({ receiptId }: Props) {
  const { t } = useTranslation()
  const [load, setLoad] = useState<Load>({ status: "loading" })

  useEffect(() => {
    let cancelled = false
    getRefundReceipt(receiptId)
      .then((receipt) => {
        if (!cancelled) setLoad({ status: "ready", receipt })
      })
      .catch((error: unknown) => {
        if (cancelled) return
        setLoad(error instanceof ApiError && error.status === 404 ? { status: "notFound" } : { status: "error" })
      })
    return () => {
      cancelled = true
    }
  }, [receiptId])

  if (load.status === "loading") {
    return (
      <div className="mx-auto w-full max-w-3xl">
        <Skeleton active paragraph={{ rows: 8 }} />
      </div>
    )
  }
  if (load.status !== "ready") {
    return (
      <div className="mx-auto flex w-full max-w-3xl flex-col gap-4">
        <Alert
          type={load.status === "notFound" ? "warning" : "error"}
          showIcon
          title={
            load.status === "notFound"
              ? t("refund.notFound", { fallback: "Không tìm thấy hóa đơn hoàn tiền này trong tài khoản của bạn." })
              : t("refund.loadError", { fallback: "Chưa tải được hóa đơn. Bạn thử lại sau ít phút." })
          }
        />
        <Link href="/notifications" className="font-medium text-primary">
          {t("refund.backToNotifications", { fallback: "Quay lại thông báo" })}
        </Link>
      </div>
    )
  }

  const { receipt } = load
  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-5">
      <header
        className="relative overflow-hidden rounded-3xl px-5 py-7 text-center text-text-inverse shadow-popover sm:px-8 sm:py-9"
        style={{ background: "var(--gradient-hero)" }}
      >
        <div className="relative flex flex-col items-center gap-2">
          <span className="flex h-14 w-14 items-center justify-center rounded-full bg-surface text-2xl text-success shadow-card">
            <CheckOutlined aria-hidden />
          </span>
          <h2 className="m-0 mt-1 text-2xl font-extrabold">{t("refund.title", { fallback: "Hoàn tiền chênh lệch vé tháng" })}</h2>
          <p className="m-0 text-sm opacity-90">
            {t("refund.subtitle", { fallback: "Đã hoàn vào ví UniPass vì hồ sơ miễn giảm được duyệt sau khi bạn mua vé." })}
          </p>
          <p className="m-0 mt-2 text-5xl font-extrabold tabular-nums leading-none sm:text-6xl">+{money(receipt.totalRefundVnd)}</p>
          <p className="m-0 mt-1 text-xs opacity-85">{formatDateTime(receipt.approvedAt)}</p>
        </div>
      </header>

      <article className="rounded-2xl border border-border bg-surface px-5 py-4 shadow-card sm:px-6">
        <dl className="m-0 divide-y divide-dashed divide-border">
          <Fact label={t("refund.receiptNo", { fallback: "Số hóa đơn" })} mono>{receipt.receiptNo}</Fact>
          <Fact label={t("refund.holder", { fallback: "Người nhận" })}>{receipt.holderName || "-"}</Fact>
          <Fact label={t("refund.entitlement", { fallback: "Nhóm miễn giảm" })}>{receipt.entitlementName}</Fact>
          {receipt.legalBasis ? <Fact label={t("refund.legalBasis", { fallback: "Căn cứ" })}>{receipt.legalBasis}</Fact> : null}
          <Fact label={t("refund.balanceAfter", { fallback: "Số dư ví sau hoàn tiền" })}>
            <span className="inline-flex items-center gap-1.5">
              <WalletOutlined aria-hidden className="text-primary" />
              {money(receipt.balanceAfterVnd)}
            </span>
          </Fact>
        </dl>
      </article>

      <section className="flex flex-col gap-3" aria-label={t("refund.linesTitle", { fallback: "Chi tiết từng vé" })}>
        <h3 className="m-0 text-base font-bold text-text">{t("refund.linesTitle", { fallback: "Chi tiết từng vé" })}</h3>
        {receipt.lines.map((line) => (
          <article key={line.ticketNo} className="rounded-2xl border border-border bg-surface px-5 py-4 shadow-card sm:px-6">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <p className="m-0 text-sm font-bold text-text">{productLabel(t, line.productCode)}</p>
                <p className="m-0 font-mono text-xs text-text-muted">{line.ticketNo}</p>
              </div>
              <Tag color="success" className="m-0 rounded-full px-3 font-semibold">
                +{money(line.refundVnd)}
              </Tag>
            </div>
            <dl className="m-0 mt-3 divide-y divide-dashed divide-border">
              <Fact label={t("refund.paid", { fallback: "Giá trước lần duyệt này" })}>{money(line.standardPriceVnd)}</Fact>
              <Fact label={t("refund.concessionPrice", { fallback: "Giá sau miễn giảm" })}>{money(line.concessionPriceVnd)}</Fact>
              <Fact label={t("refund.difference", { fallback: "Chênh lệch" })}>{money(line.differenceVnd)}</Fact>
              <Fact label={t("refund.daysCovered", { fallback: "Số ngày được hoàn" })}>
                {t("refund.daysValue", {
                  fallback: "{{days}} trên {{total}} ngày, tính từ {{from}}",
                  days: String(line.refundDays),
                  total: String(line.validityDays),
                  from: formatDate(line.effectiveFrom),
                })}
              </Fact>
            </dl>
          </article>
        ))}
      </section>

      <p className="m-0 rounded-2xl bg-surface-muted px-5 py-4 text-sm leading-relaxed text-text-muted">
        {t("refund.formula", {
          fallback:
            "Cách tính: chênh lệch giá × số ngày còn lại từ ngày duyệt ÷ tổng số ngày của vé, làm tròn xuống đến đồng. Vé chưa quẹt lần đầu được hoàn đủ chênh lệch. Những ngày đã đi trước khi hồ sơ được duyệt không được hoàn.",
        })}
      </p>

      <div className="flex flex-wrap justify-center gap-3">
        <Button size="large" icon={<PrinterOutlined />} onClick={() => window.print()} className="h-11 rounded-full px-6 font-semibold">
          {t("refund.print", { fallback: "In hóa đơn" })}
        </Button>
        <Link href="/wallet">
          <Button type="primary" size="large" className="h-11 rounded-full px-6 font-semibold">
            {t("refund.openWallet", { fallback: "Xem ví của tôi" })}
          </Button>
        </Link>
      </div>
    </div>
  )
}

function Fact({ label, children, mono = false }: { label: string; children: React.ReactNode; mono?: boolean }) {
  return (
    <div className="flex items-baseline justify-between gap-4 py-2.5 first:pt-0 last:pb-0">
      <dt className="shrink-0 text-sm text-text-muted">{label}</dt>
      <dd className={`m-0 min-w-0 break-words text-right text-sm font-semibold text-text ${mono ? "font-mono" : ""}`}>{children}</dd>
    </div>
  )
}
