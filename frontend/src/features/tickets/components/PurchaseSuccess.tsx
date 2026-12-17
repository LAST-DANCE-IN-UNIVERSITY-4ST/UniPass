"use client"

import type { ReactNode } from "react"
import Link from "next/link"
import { Button, Tag } from "antd"
import {
  CheckOutlined,
  ClockCircleOutlined,
  CreditCardOutlined,
  EnvironmentOutlined,
  FileTextOutlined,
  HomeOutlined,
  QrcodeOutlined,
  RollbackOutlined,
  ScanOutlined,
  WalletOutlined,
} from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { PayTicketOrderResult } from "../../../types/ticket"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import { productLabel } from "../lib/productLabel"

type Props = {
  result: PayTicketOrderResult
  onViewDetail: () => void
  onBuyAnother: () => void
  onHome?: () => void
}

const RIDER_CLASS_LABEL: Record<string, { key: string; fallback: string }> = {
  STANDARD: { key: "ticket.riderClassStandard", fallback: "Phổ thông" },
  PRIORITY: { key: "ticket.riderClassPriority", fallback: "Ưu tiên" },
  FREE: { key: "ticket.riderClassFree", fallback: "Miễn phí" },
}

/** How long a pass lasts once the first tap starts it, by product (catalog fact shown beside the price: ticket.passUnit*). */
const PASS_SPAN: Record<string, { span: string; unitKey: string; unitFallback: string }> = {
  MULTI_DAY: { span: "1", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_WEEK: { span: "7", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_MONTH: { span: "1", unitKey: "ticket.passUnitMonth", unitFallback: "tháng" },
}

function money(value: number): string {
  return `${value.toLocaleString("vi-VN")}đ`
}

function Row({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex items-baseline justify-between gap-4 py-2.5 first:pt-0 last:pb-0">
      <dt className="shrink-0 text-sm text-text-muted">{label}</dt>
      <dd className="m-0 min-w-0 break-words text-right text-sm font-semibold text-text">{children}</dd>
    </div>
  )
}

/**
 * The screen after a paid purchase: a green banner with the amount, the ticket as a card (what it is, who it is for, when it starts),
 * the payment facts (order, method, time, wallet balance after), and what to do next. Every figure comes from the server (UNI-90).
 */
export function PurchaseSuccess({ result, onViewDetail, onBuyAnother, onHome }: Props) {
  const { t } = useTranslation()
  const ticket = result.tickets[0]
  const order = result.order
  const span = ticket ? PASS_SPAN[ticket.productCode] : undefined
  const classLabel = ticket ? RIDER_CLASS_LABEL[ticket.riderClass] : undefined
  const paidAt = result.payment?.paidAt ?? order.paidAt ?? ticket?.purchasedAt
  const free = order.totalAmountVnd === 0

  const steps = [
    { icon: <QrcodeOutlined aria-hidden />, text: t("ticket.success.step1", { fallback: "Mở mã QR ở mục Vé của tôi." }) },
    { icon: <ScanOutlined aria-hidden />, text: t("ticket.success.step2", { fallback: "Quẹt mã tại cổng soát vé hoặc đầu đọc trên xe. Vé bắt đầu tính ở lần quẹt đầu tiên." }) },
    { icon: <RollbackOutlined aria-hidden />, text: t("ticket.success.step3", { fallback: "Chưa dùng vé thì có thể hủy và nhận lại tiền đầy đủ ở Vé của tôi, mục Vé đã mua." }) },
  ]

  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-5">
      <header
        className="relative overflow-hidden rounded-3xl px-5 py-7 text-center text-text-inverse shadow-popover sm:px-8 sm:py-9"
        style={{ background: "var(--gradient-hero)" }}
      >
        <span aria-hidden className="absolute -left-10 -top-10 h-40 w-40 rounded-full bg-surface/10" />
        <span aria-hidden className="absolute -bottom-14 -right-6 h-44 w-44 rounded-full bg-surface/10" />
        <div className="relative flex flex-col items-center gap-2">
          <span className="relative flex h-16 w-16 items-center justify-center sm:h-20 sm:w-20">
            <span aria-hidden className="absolute inset-0 animate-ping rounded-full bg-surface/25" />
            <span className="relative flex h-full w-full items-center justify-center rounded-full bg-surface text-3xl text-success shadow-card sm:text-4xl">
              <CheckOutlined aria-hidden />
            </span>
          </span>
          <h2 className="m-0 mt-1 text-2xl font-extrabold sm:text-3xl">{t("ticket.paymentSuccessTitle", { fallback: "Mua vé thành công" })}</h2>
          <p className="m-0 text-sm opacity-90">
            {free
              ? t("ticket.success.freeSubtitle", { fallback: "Vé miễn phí đã được phát hành." })
              : t("ticket.success.subtitle", { fallback: "Đã thanh toán bằng ví UniPass và phát hành vé." })}
          </p>
          <p className="m-0 mt-2 text-5xl font-extrabold tabular-nums leading-none sm:text-6xl">{money(order.totalAmountVnd)}</p>
          {paidAt ? <p className="m-0 mt-1 text-xs opacity-85">{formatDateTime(paidAt)}</p> : null}
        </div>
      </header>

      {ticket ? (
        <article className="overflow-hidden rounded-2xl border border-border bg-surface shadow-card">
          <div className="flex flex-wrap items-start justify-between gap-3 px-5 py-4 sm:px-6">
            <div className="min-w-0">
              <p className="m-0 text-xs font-bold uppercase tracking-wider text-text-muted">{t("ticket.success.yourTicket", { fallback: "Vé của bạn" })}</p>
              <p className="m-0 mt-0.5 text-xl font-extrabold text-text sm:text-2xl">{productLabel(t, ticket.productCode)}</p>
              <p className="m-0 mt-0.5 inline-flex items-center gap-1.5 text-sm text-text-muted">
                <EnvironmentOutlined aria-hidden />
                {t("ticket.passScope", { fallback: "Buýt + Metro" })}
              </p>
            </div>
            <div className="flex flex-col items-end gap-1.5">
              <Tag color="warning" className="m-0 rounded-full px-3 font-semibold">
                {t("ticket.success.statusIssued", { fallback: "Chờ kích hoạt" })}
              </Tag>
              {classLabel ? (
                <Tag color="success" className="m-0 rounded-full px-3 font-semibold">
                  {t(classLabel.key, { fallback: classLabel.fallback })}
                </Tag>
              ) : null}
            </div>
          </div>
          <div className="relative border-t border-dashed border-border">
            <span aria-hidden className="absolute -left-3 -top-3 h-6 w-6 rounded-full border border-border bg-page" />
            <span aria-hidden className="absolute -right-3 -top-3 h-6 w-6 rounded-full border border-border bg-page" />
          </div>
          <dl className="m-0 divide-y divide-dashed divide-border px-5 py-4 sm:px-6">
            <Row label={t("ticket.ticketNoLabel", { fallback: "Mã vé" })}>
              <span className="font-mono">{ticket.ticketNo}</span>
            </Row>
            <Row label={t("ticket.success.validity", { fallback: "Thời hạn sử dụng" })}>
              {span
                ? `${span.span} ${t(span.unitKey, { fallback: span.unitFallback })} ${t("ticket.success.fromFirstTap", { fallback: "kể từ lần quẹt đầu tiên" })}`
                : t("ticket.activationValue", { fallback: "Tính từ lần quẹt đầu tiên" })}
            </Row>
            <Row label={t("ticket.success.activation", { fallback: "Kích hoạt" })}>
              <span className="inline-flex items-center gap-1.5">
                <ClockCircleOutlined aria-hidden className="text-warning" />
                {t("ticket.success.activationValue", { fallback: "Tự động ở lần quẹt đầu tiên" })}
              </span>
            </Row>
            <Row label={t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}>{formatDateTime(ticket.purchasedAt)}</Row>
          </dl>
        </article>
      ) : null}

      <section className="rounded-2xl border border-border bg-surface px-5 py-4 shadow-card sm:px-6">
        <h3 className="m-0 mb-3 inline-flex items-center gap-2 text-base font-bold text-text">
          <CreditCardOutlined aria-hidden className="text-primary" />
          {t("ticket.success.paymentTitle", { fallback: "Thông tin thanh toán" })}
        </h3>
        <dl className="m-0 divide-y divide-dashed divide-border">
          <Row label={t("ticket.orderNoLabel", { fallback: "Mã đơn hàng" })}>
            <span className="font-mono">{order.orderNo}</span>
          </Row>
          <Row label={t("ticket.success.method", { fallback: "Hình thức" })}>
            <span className="inline-flex items-center gap-1.5">
              <WalletOutlined aria-hidden className="text-primary" />
              {free ? t("ticket.success.methodFree", { fallback: "Không phải thanh toán" }) : t("ticket.success.methodWallet", { fallback: "Ví UniPass" })}
            </span>
          </Row>
          {order.subtotalVnd !== order.totalAmountVnd ? (
            <Row label={t("ticket.success.subtotal", { fallback: "Giá niêm yết" })}>{money(order.subtotalVnd)}</Row>
          ) : null}
          {order.discountVnd > 0 ? (
            <Row label={t("ticket.success.discount", { fallback: "Miễn giảm" })}>
              <span className="text-success">{`-${money(order.discountVnd)}`}</span>
            </Row>
          ) : null}
          <Row label={t("ticket.pricePaidLabel", { fallback: "Đã thanh toán" })}>
            <span className="text-base font-extrabold text-primary">{money(order.paidAmountVnd)}</span>
          </Row>
          {paidAt ? <Row label={t("ticket.success.paidAt", { fallback: "Thời gian thanh toán" })}>{formatDateTime(paidAt)}</Row> : null}
          {result.balanceAfterVnd != null ? (
            <Row label={t("ticket.success.balanceAfter", { fallback: "Số dư ví còn lại" })}>{money(result.balanceAfterVnd)}</Row>
          ) : null}
        </dl>
      </section>

      <section className="rounded-2xl border border-primary-border bg-primary-soft px-5 py-4 sm:px-6">
        <h3 className="m-0 mb-3 text-base font-bold text-text">{t("ticket.success.nextTitle", { fallback: "Bước tiếp theo" })}</h3>
        <ol className="m-0 flex list-none flex-col gap-3 p-0">
          {steps.map((step, index) => (
            <li key={index} className="flex items-start gap-3 text-sm text-text">
              <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-primary text-xs font-bold text-text-inverse">{index + 1}</span>
              <span className="pt-0.5 leading-relaxed">
                <span className="mr-1.5 text-primary">{step.icon}</span>
                {step.text}
              </span>
            </li>
          ))}
        </ol>
      </section>

      <div className="flex flex-col gap-3 sm:flex-row sm:justify-center">
        <Link href="/tickets" className="sm:flex-none">
          <Button type="primary" size="large" icon={<QrcodeOutlined aria-hidden />} className="h-12 w-full rounded-full px-8 font-semibold">
            {t("ticket.success.openQr", { fallback: "Mở mã QR để đi" })}
          </Button>
        </Link>
        <Button size="large" icon={<FileTextOutlined aria-hidden />} onClick={onViewDetail} className="h-12 rounded-full px-6">
          {t("ticket.viewDetail", { fallback: "Xem chi tiết" })}
        </Button>
        <Button size="large" onClick={onBuyAnother} className="h-12 rounded-full px-6">
          {t("ticket.buyAnother", { fallback: "Mua vé khác" })}
        </Button>
        {onHome ? (
          <Button size="large" icon={<HomeOutlined aria-hidden />} onClick={onHome} className="h-12 rounded-full px-6">
            {t("ticket.success.backHome", { fallback: "Về trang chủ" })}
          </Button>
        ) : null}
      </div>
    </div>
  )
}
