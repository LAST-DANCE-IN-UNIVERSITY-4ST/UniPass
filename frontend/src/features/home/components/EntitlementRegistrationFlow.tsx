"use client"

import { useEffect, useMemo, useRef, useState } from "react"
import { Alert, App, Button, Spin } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { useNotificationStore } from "../../../stores/notificationStore"
import { getMyIdentityStatus, submitIdentityVerification } from "../../../services/identityService"
import { getMyProfile } from "../../../services/passengerProfileService"
import { listMyEntitlements, openSeniorFaceReview, submitEntitlementApplication, type SubmitEntitlementInput } from "../../../services/entitlementService"
import { uploadFacePhotos } from "../../../services/facePhotoService"
import { preparePhotoForUpload } from "../../../lib/images/preparePhotoForUpload"
import { PRIVACY_POLICY_VERSION } from "../../../lib/policy/privacyPolicy"
import { isSeniorEligibleFromDob, parseDateOfBirth } from "../../../lib/age/seniorEligibility"
import type { CarriedCccd } from "../../identity/lib/carriedCccd"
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

function isoDate(raw: string | undefined): string | undefined {
  const parsed = parseDateOfBirth(raw)
  if (!parsed) return raw
  const month = String(parsed.getMonth() + 1).padStart(2, "0")
  const day = String(parsed.getDate()).padStart(2, "0")
  return `${parsed.getFullYear()}-${month}-${day}`
}

function hasFacePhoto(rows: EntitlementApplicationDto[]): boolean {
  return rows.some(
    (row) =>
      row.approvalStatus !== "REJECTED" &&
      (row.evidenceFiles ?? []).some((file) => file.documentType === "FACE_PHOTO"),
  )
}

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
  const liveTick = useNotificationStore((s) => s.liveTick)
  const [phase, setPhase] = useState<Phase>(carriedCccd ? "identity" : "boot")
  const phaseRef = useRef(phase)
  phaseRef.current = phase
  const [identityApproved, setIdentityApproved] = useState(false)
  const [facePhotoApplicationId, setFacePhotoApplicationId] = useState<string | null>(null)
  const [freeEntitlement, setFreeEntitlement] = useState<EntitlementApplicationDto | null>(null)
  const [latestRows, setLatestRows] = useState<EntitlementApplicationDto[]>([])
  const [skipProof, setSkipProof] = useState(seniorFromBuy)
  const [includeFace, setIncludeFace] = useState<boolean | null>(null)
  const [identityDraft, setIdentityDraft] = useState<CarriedCccd | null>(carriedCccd)
  const [entitlementDraft, setEntitlementDraft] = useState<SubmitEntitlementInput | null>(null)
  const [faceDraft, setFaceDraft] = useState<File[]>([])
  const [awaitingFile, setAwaitingFile] = useState(false)
  const [filing, setFiling] = useState(false)
  const [submitted, setSubmitted] = useState(false)
  /** Filed already: the stepper shows every step done, and the screen is the status notice. */
  const [flowComplete, setFlowComplete] = useState(false)

  const showFaceStep = flowComplete || (includeFace ?? true)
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
    if (liveTick <= 0 || (phase !== "done" && phase !== "benefit")) return
    let cancelled = false
    void listMyEntitlements()
      .then((rows) => {
        if (!cancelled) setLatestRows(rows)
      })
      .catch(() => {})
    return () => {
      cancelled = true
    }
  }, [liveTick, phase])

  useEffect(() => {
    let cancelled = false
    void Promise.all([getMyIdentityStatus(), listMyEntitlements()])
      .then(([status, rows]) => {
        if (cancelled) return
        setLatestRows(rows)
        setIncludeFace((current) => current ?? !hasFacePhoto(rows))
        if (phaseRef.current !== "boot" && phaseRef.current !== "identity") return
        const gate = purchaseEntitlementGate(rows)
        if (gate.action === "free") {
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
        // Already filed: do not open the wizard or the submit button again.
        const pendingFiled = rows.find((row) => row.approvalStatus === "PENDING")
        if (pendingFiled) {
          if (pendingFiled.entitlementCode === "FREE_ELDERLY") setSkipProof(true)
          setAwaitingFile(false)
          setFlowComplete(true)
          setPhase("done")
          return
        }
        // A finished registration (already approved, face on file) is not started again.
        if (gate.action === "confirm") {
          const filed = rows.find((row) => row.approvalStatus === "PENDING" || row.approvalStatus === "APPROVED")
          if (filed?.entitlementCode === "FREE_ELDERLY") setSkipProof(true)
          setAwaitingFile(false)
          setFlowComplete(true)
          setPhase("done")
          return
        }
        if (gate.action === "face") {
          setFacePhotoApplicationId(gate.passengerEntitlementId)
          setIncludeFace(true)
          setPhase("face")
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
      setIncludeFace(true)
      setPhase("face")
      return
    }
    setAwaitingFile(false)
    setPhase("done")
  }

  const openFace = () => {
    setIncludeFace(true)
    setPhase("face")
  }

  const openConfirm = () => {
    setAwaitingFile(true)
    setPhase("done")
  }

  const holdIdentity = (draft: CarriedCccd) => {
    setIdentityDraft(draft)
    setIdentityApproved(true)
    if (isSeniorEligibleFromDob(draft.dateOfBirth)) {
      setSkipProof(true)
      openFace()
      return
    }
    setPhase("benefit")
  }

  const afterIdentity = () => {
    setIdentityApproved(true)
    onIdentityVerified?.()
    void getMyProfile()
      .then((profile) => {
        if (isSeniorEligibleFromDob(profile?.dateOfBirth)) {
          setSkipProof(true)
          openFace()
          return
        }
        setPhase("benefit")
      })
      .catch(() => setPhase("benefit"))
  }

  const continueAsSenior = () => {
    setSkipProof(true)
    openFace()
  }

  const holdEntitlement = (input: SubmitEntitlementInput) => {
    setEntitlementDraft({
      ...input,
      dateOfBirth: isoDate(input.dateOfBirth) ?? input.dateOfBirth,
    })
    openFace()
  }

  const afterBenefit = (justSubmittedEntitlementId?: string) => {
    if (justSubmittedEntitlementId) {
      setFacePhotoApplicationId(justSubmittedEntitlementId)
      openFace()
      return
    }
    void listMyEntitlements()
      .then(goAfterBenefit)
      .catch(() => setPhase("benefit"))
  }

  const fileApplication = async () => {
    setFiling(true)
    try {
      const status = await getMyIdentityStatus()
      const identityOnFile =
        status.passengerIdentityId != null &&
        (status.reviewStatus === "PENDING" || status.reviewStatus === "APPROVED" || status.verifiedEnoughForEntitlement)
      if (!identityOnFile) {
        if (!identityDraft?.photoFront || !identityDraft.photoBack || !identityDraft.idNumber) {
          toast.error(t("identity.photoRequired", { fallback: "Cần chọn đủ ảnh mặt trước và mặt sau CCCD (JPG, PNG hoặc WEBP)." }))
          setPhase("identity")
          return
        }
        await submitIdentityVerification({
          idNumber: identityDraft.idNumber,
          photoFront: identityDraft.photoFront,
          photoBack: identityDraft.photoBack,
          policyVersion: PRIVACY_POLICY_VERSION,
        })
      }
      let applicationId = facePhotoApplicationId
      if (entitlementDraft) {
        const created = await submitEntitlementApplication(entitlementDraft)
        applicationId = created.passengerEntitlementId
      } else if (skipProof) {
        const created = await openSeniorFaceReview()
        applicationId = created.passengerEntitlementId
      }
      if (faceDraft.length > 0 && applicationId) {
        const prepared = await Promise.all(faceDraft.map((file) => preparePhotoForUpload(file)))
        await uploadFacePhotos(applicationId, prepared)
      }
      const rows = await listMyEntitlements()
      setLatestRows(rows)
      setAwaitingFile(false)
      setFlowComplete(true)
      setSubmitted(true)
      if (purchaseEntitlementGate(rows).action === "free") {
        setFreeEntitlement(activeFreeRow(rows))
        toast.success(t("home.freeFlow.confirmFree", { fallback: "Mở mã QR để lên xe. Không cần mua vé." }))
      } else {
        toast.success(t("entitlement.submitSuccess", { fallback: "Đã nộp hồ sơ. Trạng thái chờ duyệt." }))
      }
    } catch (err) {
      toast.error(
        err instanceof ApiError && err.message
          ? err.message
          : t("entitlement.submitError", { fallback: "Không nộp được hồ sơ." }),
      )
    } finally {
      setFiling(false)
    }
  }

  const localProof = useMemo(
    () => [
      ...(identityDraft?.photoFront
        ? [{ label: t("entitlement.proofCccdFront", { fallback: "Căn cước mặt trước" }), file: identityDraft.photoFront }]
        : []),
      ...(identityDraft?.photoBack
        ? [{ label: t("entitlement.proofCccdBack", { fallback: "Căn cước mặt sau" }), file: identityDraft.photoBack }]
        : []),
      ...(entitlementDraft
        ? [{ label: t("entitlement.proofFront", { fallback: "Mặt trước giấy tờ" }), file: entitlementDraft.photoEvidence }]
        : []),
      ...(entitlementDraft?.photoExtra
        ? [{ label: t("entitlement.proofBack", { fallback: "Mặt sau giấy tờ" }), file: entitlementDraft.photoExtra }]
        : []),
      ...faceDraft.map((file, index) => ({
        label: t("entitlement.proofFace", { fallback: "Ảnh khuôn mặt" }) + (faceDraft.length > 1 ? ` ${index + 1}` : ""),
        file,
      })),
    ],
    [entitlementDraft, faceDraft, identityDraft, t],
  )

  const goBackOneStep = () => {
    if (phase === "face") {
      setPhase(skipProof ? "identity" : "benefit")
      return
    }
    if (phase === "benefit") {
      setPhase("identity")
      return
    }
    if (phase === "done" && awaitingFile) {
      if (showFaceStep) setPhase("face")
      else if (!skipProof) setPhase("benefit")
      else setPhase("identity")
      return
    }
    onBack?.()
  }

  const steppingBack = !submitted && (phase === "face" || phase === "benefit" || (phase === "done" && awaitingFile))

  const backBar =
    onBack && phase !== "boot" ? (
      <div className="mb-3">
        <Button type="link" className="!px-0" onClick={steppingBack ? goBackOneStep : onBack}>
          {steppingBack
            ? t("common.back", { fallback: "← Quay lại" })
            : t("home.backToChooser", { fallback: "← Quay lại lựa chọn" })}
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

  if (phase !== "identity" && phase !== "benefit" && phase !== "face" && phase !== "done") {
    return null
  }

  return (
    <div>
      {backBar}
      <TicketFlowCard steps={steps} current={flowComplete ? steps.length : phaseIndex[phase]}>
        {/* Keep each step mounted so photos and fields stay when the passenger steps back. */}
        <div hidden={phase !== "identity"}>
          <PurchaseIdentityStep
            purpose="freeRegistration"
            skipEkycConsent={skipEkycConsent}
            holdUntilConfirm
            onHoldContinue={holdIdentity}
            seedDraft={seniorFromBuy ? null : identityDraft}
            onContinue={afterIdentity}
            prefill={seniorFromBuy ? carriedCccd : null}
            onPrefillSubmitted={seniorFromBuy ? openFace : undefined}
            onContinueSenior={continueAsSenior}
          />
        </div>
        {skipProof ? null : (
          <div hidden={phase !== "benefit"}>
            <FreeEntitlementRegistrationStep
              identityApproved={identityApproved}
              onContinue={afterBenefit}
              identitySeed={{
                fullName: identityDraft?.fullName,
                dateOfBirth: isoDate(identityDraft?.dateOfBirth),
              }}
              onHoldContinue={holdEntitlement}
              resumeDraft={entitlementDraft}
              refreshKey={liveTick}
              onStepBack={() => setPhase("identity")}
            />
          </div>
        )}
        {showFaceStep ? (
          <div hidden={phase !== "face"}>
            {seniorFromBuy ? <div className="mb-4"><SeniorWaitTip text={t("identity.seniorReviewWait", { fallback: "Quý khách vui lòng chờ kiểm tra trong 1 đến 3 ngày làm việc. Trong lúc chờ, quý khách hãy dùng CCCD gắn chip hoặc VNeID để đi xe." })} /></div> : null}
            <PurchaseFaceStep
              passengerEntitlementId={facePhotoApplicationId}
              onHoldFiles={setFaceDraft}
              initialFiles={faceDraft}
              onContinue={openConfirm}
              onBack={() => setPhase(skipProof ? "identity" : "benefit")}
              subtitle={
                seniorFromBuy
                  ? t("home.freeFlow.seniorFaceHint", {
                      fallback: "Người cao tuổi chỉ nộp căn cước và ảnh khuôn mặt. Không cần tải giấy hộ nghèo hay giấy tờ khác.",
                    })
                  : undefined
              }
            />
          </div>
        ) : null}
        <div hidden={phase !== "done"}>
          <EntitlementRegistrationDone
            applications={latestRows}
            onRegisterAnother={() => {
              setFlowComplete(false)
              setPhase("benefit")
            }}
            awaitingFile={awaitingFile}
            filing={filing}
            onFile={() => void fileApplication()}
            onBack={goBackOneStep}
            submitted={submitted}
            onLeave={onBack}
            localProof={localProof}
            entitlementCode={entitlementDraft?.entitlementCode}
          />
        </div>
      </TicketFlowCard>
    </div>
  )
}