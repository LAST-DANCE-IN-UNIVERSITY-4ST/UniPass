"use client"

import { Alert, Spin } from "antd"
import { useEffect, useMemo, useState } from "react"
import { StepperNav } from "../../../components/layout/StepperNav"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { payTicketOrder, placeTicketOrder } from "../../../services/ticketOrderService"
import type { PayTicketOrderResult, TicketOrder } from "../../../types/ticket"
import { ticketErrorCode, ticketErrorMessage } from "../lib/ticketErrorMessage"
import { OrderSummary } from "./OrderSummary"
import { ProductPicker, type ProductCode } from "./ProductPicker"

type Step = { name: "loadingAccount" } | { name: "picking"; transitAccountId: string } | { name: "accountError" }

/** T16a: mua vé và thanh toán (L, phụ thuộc T8). Mỗi số tiền hiện trên màn hình đến từ response API, không tính ở đây. */
export function BuyTicketFlow() {
  const { t } = useTranslation()
  const [step, setStep] = useState<Step>({ name: "loadingAccount" })
  const [placing, setPlacing] = useState(false)
  const [order, setOrder] = useState<TicketOrder | null>(null)
  const [paying, setPaying] = useState(false)
  const [payResult, setPayResult] = useState<PayTicketOrderResult | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [insufficientBalance, setInsufficientBalance] = useState(false)
  // One key per order, stable across retried pay() clicks for the SAME order; a new order (buy another) gets a new
  // key (auto-review round 1 R1) — reusing it is what makes the server's own replay protection work on a retry.
  const payIdempotencyKey = useMemo(() => (order ? crypto.randomUUID() : null), [order])

  useEffect(() => {
    let cancelled = false
    fetchMyTransitAccount()
      .then((account) => {
        if (!cancelled) setStep({ name: "picking", transitAccountId: account.transitAccountId })
      })
      .catch(() => {
        if (!cancelled) setStep({ name: "accountError" })
      })
    return () => {
      cancelled = true
    }
  }, [])

  const continueToOrder = (transitAccountId: string, productCode: ProductCode, idempotencyKey: string) => {
    setPlacing(true)
    setErrorMessage(null)
    placeTicketOrder(transitAccountId, productCode, idempotencyKey)
      .then(setOrder)
      .catch((err: unknown) => setErrorMessage(ticketErrorMessage(err, t)))
      .finally(() => setPlacing(false))
  }

  const pay = () => {
    if (!order || !payIdempotencyKey) return
    setPaying(true)
    setErrorMessage(null)
    setInsufficientBalance(false)
    payTicketOrder(order.ticketOrderId, payIdempotencyKey)
      .then(setPayResult)
      .catch((err: unknown) => {
        setInsufficientBalance(ticketErrorCode(err) === "INSUFFICIENT_BALANCE")
        setErrorMessage(ticketErrorMessage(err, t))
      })
      .finally(() => setPaying(false))
  }

  const reset = () => {
    setOrder(null)
    setPayResult(null)
    setErrorMessage(null)
    setInsufficientBalance(false)
  }

  if (step.name === "loadingAccount") {
    return (
      <div className="flex justify-center p-10">
        <Spin />
      </div>
    )
  }

  if (step.name === "accountError") {
    return <Alert type="error" showIcon message={t("ticket.genericError", { fallback: "Có lỗi xảy ra, vui lòng thử lại" })} />
  }

  const steps = [
    { label: t("ticket.stepChoose", { fallback: "Chọn loại vé" }) },
    { label: t("ticket.stepConfirm", { fallback: "Xác nhận & thanh toán" }) },
  ]

  if (!order) {
    return (
      <div className="flex flex-col gap-4">
        <StepperNav steps={steps} current={0} />
        {errorMessage && <Alert type="error" showIcon message={errorMessage} className="mb-4" />}
        <ProductPicker
          loading={placing}
          onContinue={(productCode, idempotencyKey) => continueToOrder(step.transitAccountId, productCode, idempotencyKey)}
        />
      </div>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <StepperNav steps={steps} current={payResult ? 2 : 1} />
      <OrderSummary
        order={order}
        paying={paying}
        payResult={payResult}
        errorMessage={errorMessage}
        isInsufficientBalance={insufficientBalance}
        onPay={pay}
        onChangeSelection={reset}
        onBuyAnother={reset}
      />
    </div>
  )
}
