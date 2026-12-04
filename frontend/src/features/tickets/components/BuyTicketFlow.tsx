"use client"

import type { ReactNode } from "react"
import { Alert, Button, Spin } from "antd"
import { useEffect, useMemo, useRef, useState } from "react"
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
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { activeFreeRow, purchaseEntitlementGate, resolvePurchaseStepAfterBenefit } from "../lib/purchaseEntitlementGate"
import { hasExpiredConcession, pickExpressConcession } from "../lib/purchaseExpressConcession"
import { FreeRideNotice } from "./FreeRideNotice"
import { ConcessionExpressBanner } from "./ConcessionExpressBanner"
import { ProductPicker, type ProductCode } from "./ProductPicker"
import { PurchaseBenefitStep } from "./PurchaseBenefitStep"
import { PurchaseFaceStep } from "./PurchaseFaceStep"
import { PurchaseIdentityStep } from "./PurchaseIdentityStep"

const EXPRESS_DEFAULT_PRODUCT: ProductCode = "MULTI_MONTH"

function TicketFlowCard({
  steps,
  current,
  hideStepper,
  children,
}: {
  steps: { label: string }[]
  current: number
  hideStepper?: boolean
  children: ReactNode
}) {
  return (
    <div className="flex flex-col rounded-2xl border border-border bg-surface shadow-card">
      {hideStepper ? null : (
        <div className="border-b border-border px-2 py-3 sm:px-7 sm:py-4">
          <StepperNav steps={steps} current={current} />
        </div>
      )}
      <div className="px-5 py-5 sm:px-7 sm:py-6">{children}</div>
    </div>
  )
}

type Step = { name: "loadingAccount" } | { name: "picking"; transitAccountId: string } | { name: "accountError" }

/**
 * Where the buyer is: pick the ticket, citizen ID, benefit (Có/Không), face photos, confirm the order, pay with the wallet PIN
 * (UNI-90 Q10 to Q17). A buyer whose ID or benefit is already approved skips that step (Q11).
 */
type Phase = "pick" | "identity" | "benefit" | "face" | "confirm" | "free"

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
  const [expressConcession, setExpressConcession] = useState<EntitlementApplicationDto | null>(null)
  const [fullWizard, setFullWizard] = useState(false)
  const [concessionExpired, setConcessionExpired] = useState(false)
  // A FREE application waits for review: the rider is warned before buying a ticket they may not need.
  const [freeEntitlement, setFreeEntitlement] = useState<EntitlementApplicationDto | null>(null)
  const [freePending, setFreePending] = useState(false)
  const [resolvingCheckout, setResolvingCheckout] = useState(true)
  const expressBooted = useRef(false)
  // One key per order, stable across retried pay() clicks for the SAME order; a new order (buy another) gets a new
  // key (auto-review round 1 R1) — reusing it is what makes the server's own replay protection work on a retry.
  const payIdempotencyKey = useMemo(() => (order ? generateUUID() : null), [order])

  // The home page hides the QR card from the first step after picking a ticket until the purchase is done (UNI-90).
  useEffect(() => {
    onBusyChange?.(phase !== "pick" && phase !== "free" && !payResult)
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

  const hideStepper = expressConcession !== null && !fullWizard && !payResult

  const continueToOrder = (transitAccountId: string, productCode: ProductCode, idempotencyKey: string) => {
    setPlacing(true)
    setErrorMessage(null)
    placeTicketOrder(transitAccountId, productCode, idempotencyKey)
      .then(setOrder)
      .catch((err: unknown) => setErrorMessage(ticketErrorMessage(err, t)))
      .finally(() => setPlacing(false))
  }

  const startExpressCheckout = (
    transitAccountId: string,
    concession: EntitlementApplicationDto,
    productCode: ProductCode = EXPRESS_DEFAULT_PRODUCT,
  ) => {
    const pick = { productCode, idempotencyKey: `${productCode}-${generateUUID()}` }
    setChosen(pick)
    setExpressConcession(concession)
    setFullWizard(false)
    setConcessionExpired(false)
    setOrder(null)
    setErrorMessage(null)
    setIdentityApproved(true)
    onIdentityVerified?.()
    setPhase("confirm")
    continueToOrder(transitAccountId, pick.productCode, pick.idempotencyKey)
  }

  useEffect(() => {
    if (step.name !== "picking" || expressBooted.current || fullWizard || payResult) return
    let cancelled = false
    void Promise.all([getMyIdentityStatus(), listMyEntitlements()])
      .then(([status, rows]) => {
        if (cancelled || expressBooted.current) return
        // An active FREE entitlement means no ticket at all: skip the ticket picker (UNI-97, direction a).
        if (purchaseEntitlementGate(rows).action === "free") {
          expressBooted.current = true
          setFreeEntitlement(activeFreeRow(rows))
          setPhase("free")
          return
        }
        setFreePending(rows.some((row) => row.entitlementClass === "FREE" && row.approvalStatus === "PENDING"))
        const identityOk = status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED"
        setIdentityApproved(identityOk)
        const express = identityOk ? pickExpressConcession(rows) : null
        if (express) {
          expressBooted.current = true
          startExpressCheckout(step.transitAccountId, express)
          return
        }
        if (hasExpiredConcession(rows)) setConcessionExpired(true)
      })
      .catch(() => undefined)
      .finally(() => {
        if (!cancelled) setResolvingCheckout(false)
      })
    return () => {
      cancelled = true
    }
  }, [step, fullWizard, payResult, onIdentityVerified])

  // The order is placed when the buyer reaches the confirm step, so the price already knows an approved benefit (Q11, Q12).
  const toConfirm = (pick?: { productCode: ProductCode; idempotencyKey: string }) => {
    const product = pick ?? chosen
    setPhase("confirm")
    if (!product || step.name !== "picking") return
    // A fresh pick after "chọn lại vé" must place again even if React has not cleared `order` yet.
    if (pick || !order) continueToOrder(step.transitAccountId, product.productCode, product.idempotencyKey)
  }

  const applyEntitlementGate = (rows: EntitlementApplicationDto[], pick: { productCode: ProductCode; idempotencyKey: string }) => {
    const gate = purchaseEntitlementGate(rows)
    if (gate.action === "free") {
      setFreeEntitlement(activeFreeRow(rows))
      setPhase("free")
      return
    }
    if (gate.action === "confirm") {
      toConfirm(pick)
      return
    }
    if (gate.action === "face") {
      setFacePhotoApplicationId(gate.passengerEntitlementId)
      setPhase("face")
      return
    }
    setPhase("benefit")
  }

  // After the ticket is picked: identity required; skip benefit/face when concession path already done (Q11).
  const afterPick = (productCode: ProductCode, idempotencyKey: string) => {
    const pick = { productCode, idempotencyKey }
    setChosen(pick)
    setOrder(null)
    setErrorMessage(null)
    setFacePhotoApplicationId(null)
    void Promise.all([getMyIdentityStatus(), listMyEntitlements()])
      .then(([status, rows]) => {
        const approved = status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED"
        setIdentityApproved(approved)
        if (approved) onIdentityVerified?.()
        if (!approved) {
          setPhase("identity")
          return
        }
        applyEntitlementGate(rows, pick)
      })
      .catch(() => setPhase("identity"))
  }

  const afterIdentity = () => {
    setIdentityApproved(true)
    onIdentityVerified?.()
    if (!chosen) {
      setPhase("benefit")
      return
    }
    void listMyEntitlements()
      .then((rows) => applyEntitlementGate(rows, chosen))
      .catch(() => setPhase("benefit"))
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
    expressBooted.current = false
    setPhase("pick")
    setChosen(null)
    setOrder(null)
    setPayResult(null)
    setErrorMessage(null)
    setInsufficientBalance(false)
    if (expressConcession && !fullWizard) {
      setFullWizard(true)
      setExpressConcession(null)
    }
  }

  const beginConcessionRenewal = () => {
    setFullWizard(true)
    setConcessionExpired(false)
    setExpressConcession(null)
    expressBooted.current = false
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

  if (step.name === "picking" && resolvingCheckout && !fullWizard && phase === "pick") {
    return (
      <div className="flex justify-center rounded-2xl border border-border bg-surface p-10 shadow-card">
        <Spin />
      </div>
    )
  }

  const steps = [
    { label: t("ticket.stepChoose", { fallback: "Chọn loại vé" }) },
    { label: t("ticket.purchase.stepIdentity", { fallback: "Căn cước" }) },
    { label: t("ticket.purchase.stepBenefit", { fallback: "Miễn giảm" }) },
    { label: t("ticket.purchase.stepFace", { fallback: "Ảnh khuôn mặt" }) },
    { label: t("ticket.stepConfirm", { fallback: "Xác nhận & thanh toán" }) },
  ]
  const phaseIndex: Record<Phase, number> = { pick: 0, identity: 1, benefit: 2, face: 3, confirm: 4, free: 4 }

  const goAfterBenefit = (rows: EntitlementApplicationDto[]) => {
    const next = resolvePurchaseStepAfterBenefit(rows)
    if (next.next === "free") {
      setFreeEntitlement(activeFreeRow(rows))
      setPhase("free")
      return
    }
    if (next.next === "face") {
      setFacePhotoApplicationId(next.passengerEntitlementId)
      setPhase("face")
      return
    }
    setFacePhotoApplicationId(null)
    toConfirm()
  }

  /** Face step is required when a PENDING application has no FACE_PHOTO yet (UNI-90 Q13). */
  const afterBenefit = (justSubmittedEntitlementId?: string) => {
    if (justSubmittedEntitlementId) {
      setFacePhotoApplicationId(justSubmittedEntitlementId)
      setPhase("face")
      return
    }
    void listMyEntitlements()
      .then(goAfterBenefit)
      .catch(() => setPhase("benefit"))
  }

  if (phase === "pick") {
    return (
      <TicketFlowCard steps={steps} current={0} hideStepper={hideStepper}>
        {concessionExpired ? (
          <Alert
            type="warning"
            showIcon
            className="mb-4"
            title={t("ticket.purchase.concessionExpiredTitle", {
              fallback: "Miễn giảm đã hết hiệu lực",
            })}
            description={t("ticket.purchase.concessionExpiredHint", {
              fallback: "Nộp lại hồ sơ để được giá ưu đãi. Bạn vẫn có thể mua vé phổ thông.",
            })}
            action={
              <Button size="small" onClick={beginConcessionRenewal}>
                {t("profile.benefits.resubmit", { fallback: "Nộp lại hồ sơ" })}
              </Button>
            }
          />
        ) : null}
        {freePending ? (
          <Alert
            type="info"
            showIcon
            className="mb-4"
            message={t("ticket.purchase.freePendingTitle", { fallback: "Hồ sơ miễn phí của bạn đang chờ duyệt" })}
            description={t("ticket.purchase.freePendingHint", {
              fallback:
                "Nếu được duyệt, bạn sẽ không cần mua vé. Hãy cân nhắc trước khi mua trong lúc chờ.",
            })}
          />
        ) : null}
        {errorMessage && <Alert type="error" showIcon message={errorMessage} className="mb-4" />}
        <ProductPicker loading={false} onContinue={afterPick} />
      </TicketFlowCard>
    )
  }
  if (phase === "free") {
    return <FreeRideNotice entitlement={freeEntitlement} />
  }
  if (phase === "identity") {
    return (
      <TicketFlowCard steps={steps} current={phaseIndex.identity} hideStepper={hideStepper}>
        <PurchaseIdentityStep onContinue={afterIdentity} />
      </TicketFlowCard>
    )
  }
  if (phase === "benefit") {
    return (
      <TicketFlowCard steps={steps} current={phaseIndex.benefit} hideStepper={hideStepper}>
        <PurchaseBenefitStep identityApproved={identityApproved} onContinue={afterBenefit} />
      </TicketFlowCard>
    )
  }
  if (phase === "face") {
    return (
      <TicketFlowCard steps={steps} current={phaseIndex.face} hideStepper={hideStepper}>
        {facePhotoApplicationId ? <PurchaseFaceStep passengerEntitlementId={facePhotoApplicationId} onContinue={toConfirm} /> : null}
      </TicketFlowCard>
    )
  }

  if (!order) {
    const retryPlace = () => {
      if (chosen) continueToOrder(step.transitAccountId, chosen.productCode, chosen.idempotencyKey)
    }
    return (
      <TicketFlowCard steps={steps} current={phaseIndex.confirm} hideStepper={hideStepper}>
        {expressConcession ? <ConcessionExpressBanner concession={expressConcession} /> : null}
        {errorMessage ? <Alert type="error" showIcon message={errorMessage} className="mb-4" /> : null}
        <div className="flex flex-col items-center gap-4 p-10">
          <Spin spinning={placing && !errorMessage} />
          {errorMessage && !placing ? (
            <Button type="primary" onClick={retryPlace}>
              {t("common.refresh", { fallback: "Tải lại" })}
            </Button>
          ) : null}
        </div>
      </TicketFlowCard>
    )
  }

  return (
    <TicketFlowCard steps={steps} current={payResult ? 5 : phaseIndex.confirm} hideStepper={hideStepper}>
      {expressConcession && !payResult ? <ConcessionExpressBanner concession={expressConcession} /> : null}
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
