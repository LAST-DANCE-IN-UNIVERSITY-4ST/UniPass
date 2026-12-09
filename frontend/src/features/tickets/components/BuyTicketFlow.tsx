"use client"

import type { ReactNode } from "react"
import { Alert, Button, Spin } from "antd"
import { useEffect, useMemo, useRef, useState } from "react"
import { generateUUID } from "../../../lib/util/uuid"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { listMyTickets, listTicketShelf, payTicketOrder, placeTicketOrder } from "../../../services/ticketOrderService"
import type { PassengerTicket, PayTicketOrderResult, TicketOrder, TicketShelfPrice } from "../../../types/ticket"
import type { ProductCode } from "./ProductPicker"
import { ticketGroupOf } from "../lib/ticketGrouping"
import { ticketErrorCode, ticketErrorMessage } from "../lib/ticketErrorMessage"
import { OrderSummary } from "./OrderSummary"
import { getMyIdentityStatus } from "../../../services/identityService"
import { listMyEntitlements } from "../../../services/entitlementService"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import type { PassengerIdentityStatusDto } from "../../../types/identity"
import { activeFreeRow, purchaseEntitlementGate } from "../lib/purchaseEntitlementGate"
import { hasExpiredConcession, pickExpressConcession } from "../lib/purchaseExpressConcession"
import { FreeRideNotice } from "./FreeRideNotice"
import { PendingReviewNotice } from "./PendingReviewNotice"
import { ConcessionExpressBanner } from "./ConcessionExpressBanner"
import { ProductPicker } from "./ProductPicker"
import { PurchaseFaceStep } from "./PurchaseFaceStep"
import { PurchaseIdentityStep } from "./PurchaseIdentityStep"
import type { CarriedCccd } from "../../identity/lib/carriedCccd"
import { TicketFlowCard } from "./TicketFlowCard"
import { PriorityPurchaseStatus } from "./PriorityPurchaseStatus"

function identityVerified(status: PassengerIdentityStatusDto): boolean {
  return status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED"
}

function hasFacePhoto(rows: EntitlementApplicationDto[]): boolean {
  return rows.some(
    (row) => row.approvalStatus !== "REJECTED" && (row.evidenceFiles ?? []).some((file) => file.documentType === "FACE_PHOTO"),
  )
}

/** A live concession file that can keep a face photo. Null on a standard ticket with no file. */
function faceHostId(rows: EntitlementApplicationDto[]): string | null {
  const host = rows.find((row) => row.approvalStatus === "PENDING" || row.approvalStatus === "APPROVED")
  return host?.passengerEntitlementId ?? null
}

const CHECKOUT_KEY = "unipass.ticketCheckout.v1"

type CheckoutDraft = {
  transitAccountId: string
  chosen: { productCode: ProductCode; idempotencyKey: string }
  order: TicketOrder
}

function readCheckoutDraft(): CheckoutDraft | null {
  if (typeof window === "undefined") return null
  try {
    const raw = sessionStorage.getItem(CHECKOUT_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as CheckoutDraft
    if (!parsed.order?.ticketOrderId || !parsed.chosen?.productCode || !parsed.transitAccountId) return null
    return parsed
  } catch {
    return null
  }
}

function writeCheckoutDraft(draft: CheckoutDraft) {
  sessionStorage.setItem(CHECKOUT_KEY, JSON.stringify(draft))
}

function clearCheckoutDraft() {
  sessionStorage.removeItem(CHECKOUT_KEY)
}

type Step = { name: "loadingAccount" } | { name: "picking"; transitAccountId: string } | { name: "accountError" }

type Phase = "pick" | "identity" | "face" | "confirm" | "free" | "priorityReady" | "passHold" | "pendingReview"

/** Mua vé: căn cước trước, chọn vé, thanh toán (đăng ký quyền lợi là luồng riêng trên Trang chủ). */
export function BuyTicketFlow({
  onPurchased,
  onBusyChange,
  onIdentityVerified,
  onBack,
  skipEkycConsent = false,
  onSwitchToFreePass,
}: {
  onPurchased?: () => void
  onBusyChange?: (busy: boolean) => void
  onIdentityVerified?: () => void
  onBack?: () => void
  skipEkycConsent?: boolean
  onSwitchToFreePass?: (draft: CarriedCccd) => void
}) {
  const { t } = useTranslation()
  const restored = useRef(readCheckoutDraft())
  const [step, setStep] = useState<Step>({ name: "loadingAccount" })
  const [phase, setPhase] = useState<Phase>(restored.current ? "confirm" : "identity")
  const [facePhotoApplicationId, setFacePhotoApplicationId] = useState<string | null>(null)
  const [chosen, setChosen] = useState<{ productCode: ProductCode; idempotencyKey: string } | null>(
    restored.current?.chosen ?? null,
  )
  const [placing, setPlacing] = useState(false)
  const [order, setOrder] = useState<TicketOrder | null>(restored.current?.order ?? null)
  const [paying, setPaying] = useState(false)
  const [payResult, setPayResult] = useState<PayTicketOrderResult | null>(null)
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [insufficientBalance, setInsufficientBalance] = useState(false)
  const [expressConcession, setExpressConcession] = useState<EntitlementApplicationDto | null>(null)
  const [fullWizard, setFullWizard] = useState(false)
  const [concessionExpired, setConcessionExpired] = useState(false)
  const [freeEntitlement, setFreeEntitlement] = useState<EntitlementApplicationDto | null>(null)
  const [freePending, setFreePending] = useState(false)
  const [pendingApplication, setPendingApplication] = useState<EntitlementApplicationDto | null>(null)
  const [resolvingCheckout, setResolvingCheckout] = useState(true)
  const [shelf, setShelf] = useState<TicketShelfPrice[] | null>(null)
  const [livePass, setLivePass] = useState<PassengerTicket | null>(null)
  const expressBooted = useRef(false)
  const payIdempotencyKey = useMemo(() => (order ? generateUUID() : null), [order])

  const steps = [
    { label: t("ticket.purchase.stepIdentity", { fallback: "Căn cước" }) },
    { label: t("ticket.stepChoose", { fallback: "Chọn loại vé" }) },
    { label: t("ticket.purchase.stepFace", { fallback: "Ảnh mặt" }) },
    { label: t("ticket.stepConfirm", { fallback: "Xác nhận & thanh toán" }) },
  ]
  const phaseIndex: Record<Phase, number> = {
    identity: 0,
    pick: 1,
    face: 2,
    confirm: 3,
    free: 3,
    priorityReady: 1,
    passHold: 1,
    pendingReview: 1,
  }

  useEffect(() => {
    onBusyChange?.(phase !== "pick" && phase !== "free" && phase !== "priorityReady" && phase !== "passHold" && phase !== "pendingReview" && !payResult)
  }, [phase, payResult, onBusyChange])

  useEffect(() => {
    if (payResult) onPurchased?.()
  }, [payResult, onPurchased])

  useEffect(() => {
    let cancelled = false
    fetchMyTransitAccount()
      .then((account) => {
        if (cancelled) return
        const draft = restored.current
        if (draft && draft.transitAccountId !== account.transitAccountId) {
          clearCheckoutDraft()
          restored.current = null
          setChosen(null)
          setOrder(null)
          setPhase("identity")
        }
        setStep({ name: "picking", transitAccountId: account.transitAccountId })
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

  const applyPostPickGate = (rows: EntitlementApplicationDto[], pick: { productCode: ProductCode; idempotencyKey: string }) => {
    const gate = purchaseEntitlementGate(rows)
    if (gate.action === "free") {
      setFreeEntitlement(activeFreeRow(rows))
      setPhase("free")
      return
    }
    if (gate.action === "face") {
      setFacePhotoApplicationId(gate.passengerEntitlementId)
      setPhase("face")
      return
    }
    setFacePhotoApplicationId(null)
    toConfirm(pick)
  }

  useEffect(() => {
    if (step.name !== "picking" || expressBooted.current || fullWizard || payResult) return
    let cancelled = false
    void Promise.all([getMyIdentityStatus(), listMyEntitlements(), listMyTickets(0, 20)])
      .then(([status, rows, tickets]) => {
        if (cancelled || expressBooted.current) return
        const currentPass = tickets.items.find((ticket) => ticketGroupOf(ticket, Date.now()) === "current") ?? null
        setLivePass(currentPass)
        const approvedFree = activeFreeRow(rows)
        if (approvedFree) {
          expressBooted.current = true
          setFreePending(false)
          setFreeEntitlement(approvedFree)
          setExpressConcession(null)
          setPhase("free")
          return
        }
        const pendingFiled = rows.find((row) => row.approvalStatus === "PENDING") ?? null
        if (pendingFiled) {
          expressBooted.current = true
          clearCheckoutDraft()
          restored.current = null
          setChosen(null)
          setOrder(null)
          setPendingApplication(pendingFiled)
          setPhase("pendingReview")
          return
        }
        if (restored.current) return
        setFreePending(false)
        const identityOk = identityVerified(status)
        if (identityOk) onIdentityVerified?.()
        const express = identityOk ? pickExpressConcession(rows) : null
        if (currentPass) {
          expressBooted.current = true
          setExpressConcession(express)
          setPhase("passHold")
          return
        }
        if (express) {
          expressBooted.current = true
          setExpressConcession(express)
          setFullWizard(false)
          setPhase("priorityReady")
          void listTicketShelf().then((shelfRows) => {
            if (!cancelled) setShelf(shelfRows)
          })
          return
        }
        if (hasExpiredConcession(rows)) setConcessionExpired(true)
        setPhase(identityOk ? "pick" : "identity")
      })
      .catch(() => {
        if (!cancelled) setPhase("identity")
      })
      .finally(() => {
        if (!cancelled) setResolvingCheckout(false)
      })
    return () => {
      cancelled = true
    }
  }, [step, fullWizard, payResult, onIdentityVerified])

  const toConfirm = (pick?: { productCode: ProductCode; idempotencyKey: string }) => {
    const product = pick ?? chosen
    setPhase("confirm")
    if (!product || step.name !== "picking") return
    if (pick || !order) continueToOrder(step.transitAccountId, product.productCode, product.idempotencyKey)
  }

  const continuePeriodPass = (pick: { productCode: ProductCode; idempotencyKey: string }) => {
    void Promise.all([getMyIdentityStatus(), listMyEntitlements()])
      .then(([status, rows]) => {
        if (!identityVerified(status)) {
          setPhase("identity")
          return
        }
        onIdentityVerified?.()
        if (!hasFacePhoto(rows)) {
          setFacePhotoApplicationId(faceHostId(rows))
          setPhase("face")
          return
        }
        applyPostPickGate(rows, pick)
      })
      .catch(() => setPhase("identity"))
  }

  const afterPick = (productCode: ProductCode, idempotencyKey: string) => {
    const pick = { productCode, idempotencyKey }
    setChosen(pick)
    setOrder(null)
    setErrorMessage(null)
    setFacePhotoApplicationId(null)
    continuePeriodPass(pick)
  }

  const afterIdentity = () => {
    if (!chosen) {
      setPhase("pick")
      return
    }
    continuePeriodPass(chosen)
  }

  const afterFace = () => {
    if (!chosen) {
      setPhase("pick")
      return
    }
    toConfirm(chosen)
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
    restored.current = null
    clearCheckoutDraft()
    setChosen(null)
    setOrder(null)
    setPayResult(null)
    setErrorMessage(null)
    setInsufficientBalance(false)
    setPhase("pick")
  }

  useEffect(() => {
    if (payResult) clearCheckoutDraft()
  }, [payResult])

  useEffect(() => {
    if (phase !== "confirm" || !order || !chosen || step.name !== "picking" || payResult) return
    writeCheckoutDraft({ transitAccountId: step.transitAccountId, chosen, order })
  }, [phase, order, chosen, step, payResult])

  const beginConcessionRenewal = () => {
    setFullWizard(true)
    setConcessionExpired(false)
    setExpressConcession(null)
    expressBooted.current = false
  }

  const backBar =
    onBack && phase !== "confirm" && !payResult ? (
      <div className="mb-3">
        <Button type="link" className="!px-0" onClick={onBack}>
          {t("home.backToChooser", { fallback: "← Quay lại lựa chọn" })}
        </Button>
      </div>
    ) : null

  const wrap = (node: ReactNode) => (
    <div>
      {backBar}
      {node}
    </div>
  )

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

  if (step.name === "picking" && resolvingCheckout && !fullWizard && (phase === "pick" || phase === "identity")) {
    return (
      <div className="flex justify-center rounded-2xl border border-border bg-surface p-10 shadow-card">
        <Spin />
      </div>
    )
  }

  if (phase === "pendingReview") {
    return wrap(<PendingReviewNotice application={pendingApplication} onLeave={onBack} />)
  }

  if (phase === "passHold" && livePass) {
    return wrap(
      <PriorityPurchaseStatus concession={expressConcession} pass={livePass} mode="hold" />,
    )
  }

  if (phase === "priorityReady" && expressConcession) {
    return wrap(
      <PriorityPurchaseStatus
        concession={expressConcession}
        pass={livePass}
        mode="ready"
        onChoosePass={() => setPhase("pick")}
      />,
    )
  }

  if (phase === "free") {
    return wrap(
      freePending && freeEntitlement ? (
        <PendingReviewNotice application={freeEntitlement} onLeave={onBack} />
      ) : (
        <FreeRideNotice entitlement={freeEntitlement} pass={livePass} />
      ),
    )
  }
  if (phase === "identity") {
    return wrap(
      <TicketFlowCard steps={steps} current={phaseIndex.identity} hideStepper={hideStepper}>
        <PurchaseIdentityStep skipEkycConsent={skipEkycConsent} onContinue={afterIdentity} onSwitchToFreePass={onSwitchToFreePass} />
      </TicketFlowCard>,
    )
  }
  if (phase === "pick") {
    return wrap(
      <TicketFlowCard steps={steps} current={phaseIndex.pick} hideStepper={hideStepper}>
        {concessionExpired ? (
          <Alert
            type="warning"
            showIcon
            className="mb-4"
            title={t("ticket.purchase.concessionExpiredTitle", {
              fallback: "Miễn giảm đã hết hiệu lực",
            })}
            description={t("ticket.purchase.concessionExpiredHint", {
              fallback: "Nộp lại hồ sơ tại mục Đăng ký quyền lợi trên Trang chủ. Bạn vẫn có thể mua vé phổ thông.",
            })}
            action={
              <Button size="small" onClick={beginConcessionRenewal}>
                {t("profile.benefits.resubmit", { fallback: "Nộp lại hồ sơ" })}
              </Button>
            }
          />
        ) : null}
        {freePending && freeEntitlement ? (
          <PendingReviewNotice application={freeEntitlement} onLeave={onBack} />
        ) : (
          <>
        {expressConcession ? (
          <Alert
            type="success"
            showIcon
            className="mb-4"
            message={t("ticket.purchase.priorityBanner", { fallback: "Đã duyệt ưu tiên. Vé tháng đã tính giá giảm." })}
          />
        ) : null}
        {errorMessage && <Alert type="error" showIcon message={errorMessage} className="mb-4" />}
        <ProductPicker loading={false} shelf={expressConcession ? shelf : null} onContinue={afterPick} />
          </>
        )}
      </TicketFlowCard>,
    )
  }
  if (phase === "face") {
    return wrap(
      <TicketFlowCard steps={steps} current={phaseIndex.face} hideStepper={hideStepper}>
        <PurchaseFaceStep passengerEntitlementId={facePhotoApplicationId} onContinue={afterFace} />
      </TicketFlowCard>,
    )
  }

  if (!order) {
    const retryPlace = () => {
      if (chosen) continueToOrder(step.transitAccountId, chosen.productCode, chosen.idempotencyKey)
    }
    return wrap(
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
      </TicketFlowCard>,
    )
  }

  return wrap(
    <TicketFlowCard steps={steps} current={payResult ? steps.length : phaseIndex.confirm} hideStepper={hideStepper}>
      {expressConcession && !payResult ? <ConcessionExpressBanner concession={expressConcession} /> : null}
      <OrderSummary
        order={order}
        listPriceVnd={shelf?.find((row) => row.productCode === order.lines[0]?.productCode)?.standardPriceVnd}
        transitAccountId={step.transitAccountId}
        paying={paying}
        payResult={payResult}
        errorMessage={errorMessage}
        isInsufficientBalance={insufficientBalance}
        onPay={pay}
        onChangeSelection={reset}
        onBuyAnother={reset}
      />
    </TicketFlowCard>,
  )
}