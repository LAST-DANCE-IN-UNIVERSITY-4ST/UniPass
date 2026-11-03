"use client"

import { Alert, Button, Tag } from "antd"
import Link from "next/link"
import { useTranslation } from "../../../lib/i18n/i18nContext"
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

  if (payResult) {
    const ticket = payResult.tickets[0]
    return (
      <div className="flex flex-col gap-4 rounded-xl border border-border bg-surface p-6">
        <h1 className="text-xl font-bold text-text">{t("ticket.paymentSuccessTitle", { fallback: "Mua vé thành công" })}</h1>
        {ticket && (
          <div className="flex flex-col gap-2 text-text">
            <div>
              <span className="text-text-muted">{t("ticket.ticketNoLabel", { fallback: "Mã vé" })}: </span>
              <span className="font-semibold">{ticket.ticketNo}</span>
            </div>
            <div>
              <span className="text-text-muted">{t("ticket.pricePaidLabel", { fallback: "Đã thanh toán" })}: </span>
              <span className="font-semibold">{ticket.pricePaidVnd.toLocaleString("vi-VN")}đ</span>
            </div>
          </div>
        )}
        <Button type="primary" onClick={onBuyAnother}>
          {t("ticket.buyAnother", { fallback: "Mua vé khác" })}
        </Button>
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-4 rounded-xl border border-border bg-surface p-6">
      <h1 className="text-xl font-bold text-text">{t("ticket.orderSummaryTitle", { fallback: "Xác nhận đơn hàng" })}</h1>
      {line && (
        <div className="flex items-center justify-between">
          <span className="text-text">{line.productCode}</span>
          <Tag color="success">
            {t(RIDER_CLASS_LABEL[line.riderClass]?.key ?? "", { fallback: RIDER_CLASS_LABEL[line.riderClass]?.fallback ?? line.riderClass })}
          </Tag>
        </div>
      )}
      <div className="flex items-center justify-between text-lg">
        <span className="text-text-muted">{t("ticket.priceLabel", { fallback: "Số tiền cần trả" })}</span>
        <span className="font-bold text-primary">{order.totalAmountVnd.toLocaleString("vi-VN")}đ</span>
      </div>

      {errorMessage && (
        <Alert
          type="error"
          showIcon
          message={isInsufficientBalance ? t("ticket.insufficientBalance", { fallback: errorMessage }) : errorMessage}
          action={
            isInsufficientBalance ? (
              <Link href="/wallet" className="text-primary font-medium">
                {t("ticket.goToWallet", { fallback: "Nạp tiền vào ví" })}
              </Link>
            ) : undefined
          }
        />
      )}

      <div className="flex gap-3">
        <Button onClick={onChangeSelection}>{t("ticket.changeSelection", { fallback: "Chọn lại" })}</Button>
        <Button type="primary" loading={paying} onClick={onPay} className="flex-1">
          {t("ticket.payWithWallet", { fallback: "Thanh toán bằng ví" })}
        </Button>
      </div>
    </div>
  )
}
