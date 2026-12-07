"use client"

import { useEffect, useRef, useState } from "react"
import { Alert, App, Button, Spin } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getMyIdentityStatus } from "../../../services/identityService"
import { getMyProfile } from "../../../services/passengerProfileService"
import { listMyEntitlements, openSeniorFaceReview } from "../../../services/entitlementService"
import { isSeniorEligibleFromDob } from "../../../lib/age/seniorEligibility"
import { ApiError } from "../../../lib/api/apiClient"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { activeFreeRow, purchaseEntitlementGate, resolvePurchaseStepAfterBenefit } from "../../tickets/lib/purchaseEntitlementGate"
import { FreeRideNotice } from "../../tickets/components/FreeRideNotice"
import { FreeEntitlementRegistrationStep } from "./FreeEntitlementRegistrationStep"
import { PurchaseFaceStep } from "../../tickets/components/PurchaseFaceStep"
import { PurchaseIdentityStep } from "../../tickets/components/PurchaseIdentityStep"
import { TicketFlowCard } from "../../tickets/components/TicketFlowCard"
import { EntitlementRegistrationDone } from "./EntitlementRegistrationDone"
import { SeniorWaitTip } from "../../identity/components/SeniorCccdToast"
import type { CarriedCccd } from "../../identity/lib/carriedCccd"

type Phase = "boot" | "identity" | "benefit" | "face" | "free" | "done" | "seniorHold"

type Props = {
  onIdentityVerified?: () => void
  onBusyChange?: (busy: boolean) => void
  onBack?: () => void
  skipEkycConsent?: boolean
  /** Buy ticket just scanned a 60+ CCCD and handed the file over. Do not ask for another scan. */
  seniorFromBuy?: boolean
  /** Photos and OCR fields from that scan. The identity step shows them filled in. */
  carriedCccd?: CarriedCccd | null
}

/** Luồng đăng ký quyền lợi: căn cước → hồ sơ → ảnh mặt → hoàn tất (không chọn vé). */
export function EntitlementRegistrationFlow({ onIdentityVerified, onBusyChange, onBack, skipEkycConsent = false, seniorFromBuy = false, carriedCccd = null }: Props) {
  const { t } = useTranslation()
  const { message: toast } = App.useApp()
  const [phase, setPhase] = useState<Phase>(carriedCccd ? "identity" : "boot")
  const phaseRef = useRef(phase)
  phaseRef.current = phase
  const [identityApproved, setIdentityApproved] = useState(false)
  const [facePhotoApplicationId, setFacePhotoApplicationId] = useState<string | null>(null)
  const [freeEntitlement, setFreeEntitlement] = useState<EntitlementApplicationDto | null>(null)
  const [latestRows, setLatestRows] = useState<EntitlementApplicationDto[]>([])
  const [skipProof, setSkipProof] = useState(seniorFromBuy)

  const faceOnFile = latestRows.some(
    (row) =>
      row.approvalStatus !== "REJECTED" &&
      (row.evidenceFiles ?? []).some((file) => file.documentType === "FACE_PHOTO"),
  )
  const showFaceStep = !faceOnFile
  const steps = [
    { label: t("ticket.purchase.stepIdentity", { fallback: "Căn cước" }) },
    ...(skipProof ? [] : [{ label: t("home.freeFlow.stepProof", { fallback: "Minh chứng" }) }]),
    ...(showFaceStep ? [{ label: t("ticket.purchase.stepFace", { fallback: "Ảnh mặt" }) }] : []),
    { label: t("home.freeFlow.stepConfirm", { fallback: "Xác nhận" }) },
  ]
  let stepCursor = 0
  const identityIndex = stepCursor
  const benefitIndex = skipProof ? stepCursor : ++stepCursor
  const faceIndex = showFaceStep ? ++stepCursor : stepCursor
  const doneIndex = ++stepCursor
  const phaseIndex: Record<Exclude<Phase, "boot" | "free" | "seniorHold">, number> = {
    identity: identityIndex,
    benefit: benefitIndex,
    face: faceIndex,
    done: doneIndex,
  }

  useEffect(() => {
    onBusyChange?.(phase !== "done" && phase !== "free")
  }, [phase, onBusyChange])

  useEffect(() => {
    let cancelled = false
    void Promise.all([getMyIdentityStatus(), listMyEntitlements()])
      .then(([status, rows]) => {
        if (cancelled) return
        setLatestRows(rows)
        if (phaseRef.current !== "boot" && phaseRef.current !== "identity") return
        if (purchaseEntitlementGate(rows).action === "free") {
          setFreeEntitlement(activeFreeRow(rows))
          setPhase("free")
          return
        }
        if (seniorFromBuy && carriedCccd) {
          setPhase("identity")
          return
        }
        if (seniorFromBuy && status.reviewStatus === "PENDING") {
          setPhase("seniorHold")
          return
        }
        const identityOk = status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED"
        setIdentityApproved(identityOk)
        if (identityOk) {
          onIdentityVerified?.()
          setPhase("benefit")
          return
        }
        setPhase("identity")
      })
      .catch(() => {
        if (!cancelled) setPhase("identity")
      })
    return () => {
      cancelled = true
    }
  }, [onIdentityVerified, seniorFromBuy, carriedCccd])

  const goAfterBenefit = (rows: EntitlementApplicationDto[]) => {
    setLatestRows(rows)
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
    setPhase("done")
  }

  const afterSeniorCccd = () => {
    void getMyIdentityStatus()
      .then((status) => {
        const identityOnFile =
          status.passengerIdentityId != null &&
          (status.reviewStatus === "PENDING" ||
            status.reviewStatus === "APPROVED" ||
            status.verifiedEnoughForEntitlement)
        if (!identityOnFile) {
          toast.error(
            t("identity.needSubmitBeforeFace", {
              fallback: "Cần bấm Gửi xác thực căn cước trước khi nộp ảnh khuôn mặt.",
            }),
          )
          setPhase("identity")
          return
        }
        return openSeniorFaceReview().then((application) => {
          if (application.approvalStatus === "APPROVED") {
            setLatestRows((rows) => [
              application,
              ...rows.filter((row) => row.passengerEntitlementId !== application.passengerEntitlementId),
            ])
            setFreeEntitlement(application)
            setPhase("free")
            return
          }
          setFacePhotoApplicationId(application.passengerEntitlementId)
          setPhase("face")
        })
      })
      .catch((err: unknown) => {
        toast.error(
          err instanceof ApiError && err.message
            ? err.message
            : t("identity.submitError", { fallback: "Không nộp được hồ sơ xác thực." }),
        )
      })
  }

  const afterIdentity = () => {
    void getMyIdentityStatus().then(async (status) => {
      const identityOnFile =
        status.passengerIdentityId != null &&
        (status.reviewStatus === "PENDING" || status.reviewStatus === "APPROVED" || status.verifiedEnoughForEntitlement)
      const ok = status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED"
      setIdentityApproved(ok)
      if (ok) onIdentityVerified?.()
      const profile = await getMyProfile().catch(() => null)
      if (isSeniorEligibleFromDob(profile?.dateOfBirth)) {
        if (!identityOnFile) {
          toast.error(
            t("identity.needSubmitBeforeFace", {
              fallback: "Cần bấm Gửi xác thực căn cước trước khi nộp ảnh khuôn mặt.",
            }),
          )
          setPhase("identity")
          return
        }
        setSkipProof(true)
        afterSeniorCccd()
        return
      }
      setPhase("benefit")
    })
  }

  const continueAsSenior = () => {
    setSkipProof(true)
    afterSeniorCccd()
  }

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

  const afterFace = () => {
    void listMyEntitlements()
      .then((rows) => {
        setLatestRows(rows)
        if (purchaseEntitlementGate(rows).action === "free") {
          setFreeEntitlement(activeFreeRow(rows))
          setPhase("free")
          return
        }
        setPhase("done")
      })
      .catch(() => setPhase("done"))
  }

  const backBar =
    onBack && phase !== "boot" ? (
      <div className="mb-3">
        <Button type="link" className="!px-0" onClick={onBack}>
          {t("home.backToChooser", { fallback: "← Quay lại lựa chọn" })}
        </Button>
      </div>
    ) : null

  if (phase === "boot") {
    return (
      <div className="flex justify-center rounded-2xl border border-border bg-surface p-10 shadow-card">
        <Spin />
      </div>
    )
  }

  if (phase === "seniorHold") {
    return (
      <div>
        {backBar}
        <div className="flex flex-col gap-4 rounded-2xl border border-border bg-surface p-5 shadow-card">
          <h2 className="m-0 text-xl font-bold text-text">
            {t("identity.seniorHeldTitle", { fallback: "Đã giữ căn cước vừa quét" })}
          </h2>
          <p className="m-0 text-lg leading-relaxed text-text">
            {t("identity.seniorHeldBody", {
              fallback:
                "Không cần quét lại. Ảnh căn cước đang chờ nhân viên kiểm tra, tối đa 1 đến 3 ngày làm việc. Không thu tiền.",
            })}
          </p>
          <SeniorWaitTip />
        </div>
      </div>
    )
  }

  if (phase === "free") {
    return (
      <div>
        {backBar}
        <FreeRideNotice entitlement={freeEntitlement} />
      </div>
    )
  }

  if (phase === "identity") {
    return (
      <div>
        {backBar}
        <TicketFlowCard steps={steps} current={phaseIndex.identity}>
          <PurchaseIdentityStep
            purpose="freeRegistration"
            skipEkycConsent={skipEkycConsent}
            onContinue={afterIdentity}
            prefill={seniorFromBuy ? carriedCccd : null}
            onPrefillSubmitted={seniorFromBuy ? afterSeniorCccd : undefined}
            onContinueSenior={continueAsSenior}
          />
        </TicketFlowCard>
      </div>
    )
  }

  if (phase === "benefit") {
    return (
      <div>
        {backBar}
        <TicketFlowCard steps={steps} current={phaseIndex.benefit}>
          <FreeEntitlementRegistrationStep identityApproved={identityApproved} onContinue={afterBenefit} />
        </TicketFlowCard>
      </div>
    )
  }

  if (phase === "face" && facePhotoApplicationId) {
    return (
      <div>
        {backBar}
        <TicketFlowCard steps={steps} current={phaseIndex.face}>
          {seniorFromBuy ? <div className="mb-4"><SeniorWaitTip text={t("identity.seniorReviewWait", { fallback: "Quý khách vui lòng chờ kiểm tra trong 1 đến 3 ngày làm việc. Trong lúc chờ, quý khách hãy dùng CCCD gắn chip hoặc VNeID để đi xe." })} /></div> : null}
          <PurchaseFaceStep
            passengerEntitlementId={facePhotoApplicationId}
            onContinue={afterFace}
            subtitle={
              seniorFromBuy
                ? t("home.freeFlow.seniorFaceHint", {
                    fallback: "Người cao tuổi chỉ nộp căn cước và ảnh khuôn mặt. Không cần tải giấy hộ nghèo hay giấy tờ khác.",
                  })
                : undefined
            }
          />
        </TicketFlowCard>
      </div>
    )
  }

  return (
    <div>
      {backBar}
      <TicketFlowCard steps={steps} current={phaseIndex.done}>
        <EntitlementRegistrationDone applications={latestRows} onRegisterAnother={() => setPhase("benefit")} />
      </TicketFlowCard>
    </div>
  )
}