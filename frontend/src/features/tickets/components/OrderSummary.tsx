"use client"

import { Alert, Button, Tag } from "antd"
import Link from "next/link"
import { FormPanel, FormPanelActions, FormPanelRow, FormPanelTitle } from "../../../components/layout/FormPanel"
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

  if (payResult) {
    const ticket = payResult.tickets[0]
    return (
      <FormPanel>
        <FormPanelTitle>{t("ticket.paymentSuccessTitle", { fallback: "Mua vé thành công" })}</FormPanelTitle>
        {ticket && (
          <>
            <FormPanelRow label={t("ticket.ticketNoLabel", { fallback: "Mã vé" })}>
              <span className="font-mono font-semibold">{ticket.ticketNo}</span>
            </FormPanelRow>
            <FormPanelRow label={t("ticket.pricePaidLabel", { fallback: "Đã thanh toán" })} last>
              <span className="font-semibold" style={{ color: "var(--color-primary)" }}>
                {ticket.pricePaidVnd.toLocaleString("vi-VN")}đ
              </span>
            </FormPanelRow>
          </>
        )}
        <FormPanelActions>
          <Button type="primary" onClick={onBuyAnother} className="w-full sm:w-auto sm:px-10">
            {t("ticket.buyAnother", { fallback: "Mua vé khác" })}
          </Button>
        </FormPanelActions>
      </FormPanel>
    )
  }

  return (
    <FormPanel>
      <FormPanelTitle>{t("ticket.orderSummaryTitle", { fallback: "Xác nhận đơn hàng" })}</FormPanelTitle>

      {line && (
        <FormPanelRow label={t("ticket.chooseProduct", { fallback: "Loại vé" })}>
          <span className="flex items-center justify-end gap-2 font-medium">
            {productLabel(t, line.productCode)}
            <Tag color="success" className="m-0">
              {t(RIDER_CLASS_LABEL[line.riderClass]?.key ?? "", { fallback: RIDER_CLASS_LABEL[line.riderClass]?.fallback ?? line.riderClass })}
            </Tag>
          </span>
        </FormPanelRow>
      )}
      <FormPanelRow label={t("ticket.priceLabel", { fallback: "Số tiền cần trả" })} last>
        <span className="text-lg font-bold" style={{ color: "var(--color-primary)" }}>
          {order.totalAmountVnd.toLocaleString("vi-VN")}đ
        </span>
      </FormPanelRow>

      {errorMessage && (
        <div className="px-4 pt-3 sm:px-5">
          <Alert
            type="error"
            showIcon
            title={isInsufficientBalance ? t("ticket.insufficientBalance", { fallback: errorMessage }) : errorMessage}
            action={
              isInsufficientBalance ? (
                <Link href="/wallet" className="font-medium" style={{ color: "var(--color-primary)" }}>
                  {t("ticket.goToWallet", { fallback: "Nạp tiền vào ví" })}
                </Link>
              ) : undefined
            }
          />
        </div>
      )}

      <FormPanelActions>
        <Button onClick={onChangeSelection}>{t("ticket.changeSelection", { fallback: "Chọn lại" })}</Button>
        <Button type="primary" loading={paying} onClick={onPay} className="flex-1">
          {t("ticket.payWithWallet", { fallback: "Thanh toán bằng ví" })}
        </Button>
      </FormPanelActions>
    </FormPanel>
  )
}
