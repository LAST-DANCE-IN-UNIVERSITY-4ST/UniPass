"use client"

import { useState } from "react"
import { Alert, Button, Descriptions, Modal, Tag } from "antd"
import Link from "next/link"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { productLabel } from "../lib/productLabel"
import type { PayTicketOrderResult, TicketOrder } from "../../../types/ticket"

export interface OrderSummaryProps {
  order: TicketOrder
  paying: boolean
  payResult: PayTicketOrderResult | null
  errorMessage: string | null
  isInsufficientBalance: boolean
  onPay: () => void
  onChangeSelection: () => void
  onBuyAnother: () => void
}

const RIDER_CLASS_LABEL: Record<string, { key: string; fallback: string }> = {
  STANDARD: { key: "ticket.riderClassStandard", fallback: "Phổ thông" },
  PRIORITY: { key: "ticket.riderClassPriority", fallback: "Ưu tiên" },
}

/** T16a step 2-3: the server-fixed price, pay, and the result — every amount shown is server data, nothing is computed here. */
export function OrderSummary({
  order,
  paying,
  payResult,
  errorMessage,
  isInsufficientBalance,
  onPay,
  onChangeSelection,
  onBuyAnother,
}: OrderSummaryProps) {
  const { t } = useTranslation()
  const line = order.lines[0]
  const [invoiceOpen, setInvoiceOpen] = useState(true)

  if (payResult) {
    const ticket = payResult.tickets[0]
    const paidOrder = payResult.order
    return (
      <>
        <div className="flex flex-col gap-5">
          <h2 className="m-0 text-base font-bold text-text sm:text-lg">
            {t("ticket.paymentSuccessTitle", { fallback: "Mua vé thành công" })}
          </h2>
          <div className="flex flex-col gap-3 sm:flex-row">
            <Button onClick={() => setInvoiceOpen(true)}>{t("ticket.viewDetail", { fallback: "Xem chi tiết" })}</Button>
            <Button type="primary" onClick={onBuyAnother} className="h-12 flex-1 rounded-full font-semibold sm:flex-none sm:px-8">
              {t("ticket.buyAnother", { fallback: "Mua vé khác" })}
            </Button>
          </div>
        </div>
        <Modal
          title={t("ticket.invoiceTitle", { fallback: "Chi tiết hóa đơn" })}
          open={invoiceOpen}
          onCancel={() => setInvoiceOpen(false)}
          footer={
            <Button type="primary" onClick={onBuyAnother}>
              {t("ticket.buyAnother", { fallback: "Mua vé khác" })}
            </Button>
          }
          centered
          destroyOnHidden
        >
          {ticket ? (
            <Descriptions column={1} bordered size="small" styles={{ label: { width: "160px", fontWeight: 500 } }}>
              <Descriptions.Item label={t("ticket.orderNoLabel", { fallback: "Mã đơn hàng" })}>
                <span className="font-mono font-semibold">{paidOrder.orderNo}</span>
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.ticketNoLabel", { fallback: "Mã vé" })}>
                <span className="font-mono font-semibold">{ticket.ticketNo}</span>
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.chooseProduct", { fallback: "Loại vé" })}>
                {productLabel(t, ticket.productCode)}
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.riderClassLabel", { fallback: "Đối tượng" })}>
                {t(RIDER_CLASS_LABEL[ticket.riderClass]?.key ?? "", {
                  fallback: RIDER_CLASS_LABEL[ticket.riderClass]?.fallback ?? ticket.riderClass,
                })}
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.pricePaidLabel", { fallback: "Đã thanh toán" })}>
                <span className="font-semibold text-primary">{ticket.pricePaidVnd.toLocaleString("vi-VN")}đ</span>
              </Descriptions.Item>
              <Descriptions.Item label={t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}>
                {new Date(ticket.purchasedAt).toLocaleString("vi-VN")}
              </Descriptions.Item>
            </Descriptions>
          ) : null}
        </Modal>
      </>
    )
  }

  return (
    <div className="flex flex-col gap-5">
      <h2 className="m-0 text-base font-bold text-text sm:text-lg">
        {t("ticket.orderSummaryTitle", { fallback: "Xác nhận đơn hàng" })}
      </h2>

      {line ? (
        <div className="flex flex-col gap-3 rounded-xl border-2 border-primary bg-primary-soft p-4">
          <div className="flex items-center justify-between gap-3">
            <span className="text-sm text-text-muted">{t("ticket.chooseProduct", { fallback: "Loại vé" })}</span>
            <span className="flex items-center gap-2 font-semibold text-text">
              {productLabel(t, line.productCode)}
              <Tag color="success" className="m-0">
                {t(RIDER_CLASS_LABEL[line.riderClass]?.key ?? "", {
                  fallback: RIDER_CLASS_LABEL[line.riderClass]?.fallback ?? line.riderClass,
                })}
              </Tag>
            </span>
          </div>
          <div className="flex items-center justify-between gap-3">
            <span className="text-sm text-text-muted">{t("ticket.priceLabel", { fallback: "Số tiền cần trả" })}</span>
            <span className="text-lg font-bold text-primary">{order.totalAmountVnd.toLocaleString("vi-VN")}đ</span>
          </div>
        </div>
      ) : null}

      {errorMessage ? (
        <Alert
          type="error"
          showIcon
          title={isInsufficientBalance ? t("ticket.insufficientBalance", { fallback: errorMessage }) : errorMessage}
          action={
            isInsufficientBalance ? (
              <Link href="/wallet" className="font-medium text-primary">
                {t("ticket.goToWallet", { fallback: "Nạp tiền vào ví" })}
              </Link>
            ) : undefined
          }
        />
      ) : null}

      <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
        <Button onClick={onChangeSelection} className="h-12 rounded-full px-6">
          {t("ticket.changeSelection", { fallback: "Chọn lại" })}
        </Button>
        <Button type="primary" size="large" loading={paying} onClick={onPay} className="h-12 flex-1 rounded-full font-semibold">
          {t("ticket.payWithWallet", { fallback: "Thanh toán bằng ví" })}
        </Button>
      </div>
    </div>
  )
}
