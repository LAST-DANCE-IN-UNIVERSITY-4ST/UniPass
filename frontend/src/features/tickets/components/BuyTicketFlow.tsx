"use client"

import type { ReactNode } from "react"
import { Alert, Spin } from "antd"
import { useEffect, useMemo, useState } from "react"
import { generateUUID } from "../../../lib/util/uuid"
import { StepperNav } from "../../../components/layout/StepperNav"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { payTicketOrder, placeTicketOrder } from "../../../services/ticketOrderService"
import type { PayTicketOrderResult, TicketOrder } from "../../../types/ticket"
import { ticketErrorCode, ticketErrorMessage } from "../lib/ticketErrorMessage"
import { OrderSummary } from "./OrderSummary"
import { getMyIdentityStatus } from "../../../services/identityService"
import { listMyEntitlements } from "../../../services/entitlementService"
import { ProductPicker, type ProductCode } from "./ProductPicker"
import { PurchaseBenefitStep } from "./PurchaseBenefitStep"
import { PurchaseFaceStep } from "./PurchaseFaceStep"
import { PurchaseIdentityStep } from "./PurchaseIdentityStep"

function TicketFlowCard({
  steps,
  current,
  children,
}: {
  steps: { label: string }[]
  current: number
  children: ReactNode
}) {
  return (
    <div className="flex flex-col overflow-hidden rounded-2xl border border-border bg-surface shadow-card">
      <div className="border-b border-border px-5 py-4 sm:px-7">
        <StepperNav steps={steps} current={current} />
      </div>
      <div className="px-5 py-5 sm:px-7 sm:py-6">{children}</div>
    </div>
  )
}

type Step = { name: "loadingAccount" } | { name: "picking"; transitAccountId: string } | { name: "accountError" }

/**
 * Where the buyer is: pick the ticket, citizen ID, benefit (Có/Không), face photos, confirm the order, pay with the wallet PIN
 * (UNI-90 Q10 to Q17). A buyer whose ID or benefit is already approved skips that step (Q11).
 */
type Phase = "pick" | "identity" | "benefit" | "face" | "confirm"

/** T16a: mua vé và thanh toán (L, phụ thuộc T8). Mỗi số tiền hiện trên màn hình đến từ response API, không tính ở đây. */
export function BuyTicketFlow({
  onPurchased,
  onBusyChange,
  onIdentityVerified,
}: {
  onPurchased?: () => void
  onBusyChange?: (busy: boolean) => void
  /** Called once the citizen ID is verified: the QR card is activated then, a ticket is not needed first (UNI-90). */
  onIdentityVerified?: () => void
}) {
  const { t } = useTranslation()
  const [step, setStep] = useState<Step>({ name: "loadingAccount" })
  const [phase, setPhase] = useState<Phase>("pick")
  const [facePhotoApplicationId, setFacePhotoApplicationId] = useState<string | null>(null)
  const [chosen, setChosen] = useState<{ productCode: ProductCode; idempotencyKey: string } | null>(null)
  const [identityApproved, setIdentityApproved] = useState(false)
  const [placing, setPlacing] = useState(false)
  const [order, setOrder] = useState<TicketOrder | null>(null)
  const [paying, setPaying] = useState(false)
  const [payResult, setPayResult] = useState<PayTicketOrderResult | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [insufficientBalance, setInsufficientBalance] = useState(false)
  // One key per order, stable across retried pay() clicks for the SAME order; a new order (buy another) gets a new
  // key (auto-review round 1 R1) — reusing it is what makes the server's own replay protection work on a retry.
  const payIdempotencyKey = useMemo(() => (order ? generateUUID() : null), [order])

  // The home page hides the QR card from the first step after picking a ticket until the purchase is done (UNI-90).
  useEffect(() => {
    onBusyChange?.(phase !== "pick" && !payResult)
  }, [phase, payResult, onBusyChange])

  // The home page activates the QR card once the last step is done (UNI-90: verify, then pay, then the QR).
  useEffect(() => {
    if (payResult) onPurchased?.()
  }, [payResult, onPurchased])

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

  // After the ticket is picked: skip the ID step when the ID is approved already (Q11).
  const afterPick = (productCode: ProductCode, idempotencyKey: string) => {
    setChosen({ productCode, idempotencyKey })
    setErrorMessage(null)
    void getMyIdentityStatus()
      .then((status) => {
        const approved = status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED"
        setIdentityApproved(approved)
        if (approved) onIdentityVerified?.()
        setPhase(approved ? "benefit" : "identity")
      })
      .catch(() => setPhase("identity"))
  }

  const afterIdentity = () => {
    setIdentityApproved(true)
    onIdentityVerified?.()
    void listMyEntitlements()
      .then((rows) => {
        const now = Date.now()
        const approved = rows.some(
          (row) => row.approvalStatus === "APPROVED" && (row.validTo == null || new Date(row.validTo).getTime() > now),
        )
        if (approved) toConfirm()
        else setPhase("benefit")
      })
      .catch(() => setPhase("benefit"))
  }

  const continueToOrder = (transitAccountId: string, productCode: ProductCode, idempotencyKey: string) => {
    setPlacing(true)
    setErrorMessage(null)
    placeTicketOrder(transitAccountId, productCode, idempotencyKey)
      .then(setOrder)
      .catch((err: unknown) => setErrorMessage(ticketErrorMessage(err, t)))
      .finally(() => setPlacing(false))
  }

  const pay = (pin: string) => {
    if (!order || !payIdempotencyKey) return
    setPaying(true)
    setErrorMessage(null)
    setInsufficientBalance(false)
    payTicketOrder(order.ticketOrderId, payIdempotencyKey, pin)
      .then(setPayResult)
      .catch((err: unknown) => {
        setInsufficientBalance(ticketErrorCode(err) === "INSUFFICIENT_BALANCE")
        setErrorMessage(ticketErrorMessage(err, t))
      })
      .finally(() => setPaying(false))
  }

  const reset = () => {
    setPhase("pick")
    setChosen(null)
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
    { label: t("ticket.purchase.stepIdentity", { fallback: "Căn cước" }) },
    { label: t("ticket.purchase.stepBenefit", { fallback: "Miễn giảm" }) },
    { label: t("ticket.purchase.stepFace", { fallback: "Ảnh khuôn mặt" }) },
    { label: t("ticket.stepConfirm", { fallback: "Xác nhận & thanh toán" }) },
  ]
  const phaseIndex: Record<Phase, number> = { pick: 0, identity: 1, benefit: 2, face: 3, confirm: 4 }

  // The order is placed when the buyer reaches the confirm step, so the price already knows an approved benefit (Q11, Q12).
  const toConfirm = () => {
    setPhase("confirm")
    if (!order && chosen) continueToOrder(step.transitAccountId, chosen.productCode, chosen.idempotencyKey)
  }

  // Face photos belong to a concession application: with no pending one the buyer goes straight to the confirm step.
  const afterBenefit = (pendingApplicationId: string | null) => {
    setFacePhotoApplicationId(pendingApplicationId)
    if (pendingApplicationId) setPhase("face")
    else toConfirm()
  }

  if (phase === "pick") {
    return (
      <TicketFlowCard steps={steps} current={0}>
        {errorMessage && <Alert type="error" showIcon message={errorMessage} className="mb-4" />}
        <ProductPicker loading={false} onContinue={afterPick} />
      </TicketFlowCard>
    )
  }
  if (phase === "identity") {
    return (
      <TicketFlowCard steps={steps} current={phaseIndex.identity}>
        <PurchaseIdentityStep onContinue={afterIdentity} />
      </TicketFlowCard>
    )
  }
  if (phase === "benefit") {
    return (
      <TicketFlowCard steps={steps} current={phaseIndex.benefit}>
        <PurchaseBenefitStep identityApproved={identityApproved} onContinue={afterBenefit} />
      </TicketFlowCard>
    )
  }
  if (phase === "face") {
    return (
      <TicketFlowCard steps={steps} current={phaseIndex.face}>
        {facePhotoApplicationId ? <PurchaseFaceStep passengerEntitlementId={facePhotoApplicationId} onContinue={toConfirm} /> : null}
      </TicketFlowCard>
    )
  }

  if (!order) {
    return (
      <TicketFlowCard steps={steps} current={phaseIndex.confirm}>
        {errorMessage ? <Alert type="error" showIcon message={errorMessage} className="mb-4" /> : null}
        <div className="flex justify-center p-10">
          <Spin spinning={placing || !errorMessage} />
        </div>
      </TicketFlowCard>
    )
  }

  return (
    <TicketFlowCard steps={steps} current={payResult ? 5 : phaseIndex.confirm}>
      <OrderSummary
        order={order}
        transitAccountId={step.transitAccountId}
        paying={paying}
        payResult={payResult}
        errorMessage={errorMessage}
        isInsufficientBalance={insufficientBalance}
        onPay={pay}
        onChangeSelection={reset}
        onBuyAnother={reset}
      />
    </TicketFlowCard>
  )
}
