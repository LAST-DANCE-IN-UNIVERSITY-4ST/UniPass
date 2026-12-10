"use client"

import { useEffect, useMemo, useRef, useState } from "react"
import { Alert, App, Button, Spin } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { useNotificationStore } from "../../../stores/notificationStore"
import { useAuthStore } from "../../../stores/authStore"
import { clearRegistrationDraft, loadRegistrationDraft, saveRegistrationDraft } from "../../../lib/storage/registrationDraft"
import { getMyIdentityStatus, submitIdentityVerification } from "../../../services/identityService"
import { getMyProfile } from "../../../services/passengerProfileService"
import { listMyEntitlements, openSeniorFaceReview, resubmitKeepingProof, submitEntitlementApplication, type SubmitEntitlementInput } from "../../../services/entitlementService"
import { uploadFacePhotos } from "../../../services/facePhotoService"
import { preparePhotoForUpload } from "../../../lib/images/preparePhotoForUpload"
import { PRIVACY_POLICY_VERSION } from "../../../lib/policy/privacyPolicy"
import { isSeniorEligibleFromDob, parseDateOfBirth } from "../../../lib/age/seniorEligibility"
import type { CarriedCccd } from "../../identity/lib/carriedCccd"
import { ApiError } from "../../../lib/api/apiClient"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { activeFreeRow, purchaseEntitlementGate, resolvePurchaseStepAfterBenefit } from "../../tickets/lib/purchaseEntitlementGate"
import { FreeRideNotice } from "../../tickets/components/FreeRideNotice"
import { PriorityApprovedNotice } from "../../tickets/components/PriorityApprovedNotice"
import { FreeEntitlementRegistrationStep } from "./FreeEntitlementRegistrationStep"
import { PurchaseFaceStep } from "../../tickets/components/PurchaseFaceStep"
import { PurchaseIdentityStep } from "../../tickets/components/PurchaseIdentityStep"
import { TicketFlowCard } from "../../tickets/components/TicketFlowCard"
import { EntitlementRegistrationDone } from "./EntitlementRegistrationDone"
import { entitlementDisplayName } from "../../entitlement/lib/entitlementDisplayName"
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

type Phase = "boot" | "identity" | "benefit" | "face" | "free" | "priority" | "done" | "seniorHold"

/** After staff rejected some parts: which parts are sent again, and the notes staff wrote (UNI-97 SPECS 4.18 Q129). */
type Resubmit = {
  from: EntitlementApplicationDto
  identity: boolean
  proof: boolean
  face: boolean
  proofNote: string | null
  faceNote: string | null
}

type Props = {
  onIdentityVerified?: () => void
  onBusyChange?: (busy: boolean) => void
  onBack?: () => void
  /** Approved priority: leave this screen and open the ticket shop. */
  onBuyTicket?: () => void
  skipEkycConsent?: boolean
  /** Buy ticket just scanned a 60+ CCCD and handed the file over. Do not ask for another scan. */
  seniorFromBuy?: boolean
  /** Photos and OCR fields from that scan. The identity step shows them filled in. */
  carriedCccd?: CarriedCccd | null
}

/** Luồng đăng ký quyền lợi: căn cước → hồ sơ → ảnh mặt → hoàn tất (không chọn vé). */
export function EntitlementRegistrationFlow({ onIdentityVerified, onBusyChange, onBack, onBuyTicket, skipEkycConsent = false, seniorFromBuy = false, carriedCccd = null }: Props) {
  const { t } = useTranslation()
  const { message: toast } = App.useApp()
  const liveTick = useNotificationStore((s) => s.liveTick)
  const userAccountId = useAuthStore((s) => s.user?.userAccountId ?? null)
  const [phase, setPhase] = useState<Phase>(carriedCccd ? "identity" : "boot")
  const phaseRef = useRef(phase)
  phaseRef.current = phase
  const [identityApproved, setIdentityApproved] = useState(false)
  const [facePhotoApplicationId, setFacePhotoApplicationId] = useState<string | null>(null)
  const [freeEntitlement, setFreeEntitlement] = useState<EntitlementApplicationDto | null>(null)
  const [priorityEntitlement, setPriorityEntitlement] = useState<EntitlementApplicationDto | null>(null)
  const [latestRows, setLatestRows] = useState<EntitlementApplicationDto[]>([])
  const [skipProof, setSkipProof] = useState(seniorFromBuy)
  const [includeFace, setIncludeFace] = useState<boolean | null>(null)
  const [identityDraft, setIdentityDraft] = useState<CarriedCccd | null>(carriedCccd)
  const [entitlementDraft, setEntitlementDraft] = useState<SubmitEntitlementInput | null>(null)
  const [faceDraft, setFaceDraft] = useState<File[]>([])
  /** Staff turned the last application down: the passenger starts again from the citizen ID and sees the reason. */
  const [rejectedApplication, setRejectedApplication] = useState<EntitlementApplicationDto | null>(null)
  const [resubmit, setResubmit] = useState<Resubmit | null>(null)
  /** The application exists on the server but its face photo did not arrive: only the photo is sent (review R2). */
  const [recoverFaceFor, setRecoverFaceFor] = useState<string | null>(null)
  const [awaitingFile, setAwaitingFile] = useState(false)
  const [filing, setFiling] = useState(false)
  const [submitted, setSubmitted] = useState(false)
  /** Filed already: the stepper shows every step done, and the screen is the status notice. */
  const [flowComplete, setFlowComplete] = useState(false)

  const showFaceStep = flowComplete || (includeFace ?? true)
  // Sending again only the rejected parts: a citizen ID that passed is not asked for again.
  const skipIdentity = resubmit !== null && !resubmit.identity
  // Keep what was entered once the confirm screen is reached, so leaving and coming back lands there again (SPECS 4.16 Q109).
  useEffect(() => {
    if (!userAccountId || seniorFromBuy || !awaitingFile || submitted || resubmit) return
    void saveRegistrationDraft(userAccountId, {
      identity: identityDraft,
      entitlement: entitlementDraft,
      face: faceDraft,
      skipProof,
      includeFace: showFaceStep,
    })
  }, [userAccountId, seniorFromBuy, awaitingFile, submitted, resubmit, identityDraft, entitlementDraft, faceDraft, skipProof, showFaceStep])

  const steps = [
    ...(skipIdentity ? [] : [{ label: t("ticket.purchase.stepIdentity", { fallback: "Căn cước" }) }]),
    ...(skipProof ? [] : [{ label: t("home.freeFlow.stepProof", { fallback: "Minh chứng" }) }]),
    ...(showFaceStep ? [{ label: t("ticket.purchase.stepFace", { fallback: "Ảnh mặt" }) }] : []),
    { label: t("home.freeFlow.stepConfirm", { fallback: "Xác nhận" }) },
  ]
  let stepCursor = -1
  const identityIndex = skipIdentity ? 0 : ++stepCursor
  const benefitIndex = skipProof ? Math.max(stepCursor, 0) : ++stepCursor
  const faceIndex = showFaceStep ? ++stepCursor : Math.max(stepCursor, 0)
  const doneIndex = ++stepCursor
  const phaseIndex: Record<Exclude<Phase, "boot" | "free" | "priority" | "seniorHold">, number> = {
    identity: identityIndex,
    benefit: benefitIndex,
    face: faceIndex,
    done: doneIndex,
  }

  useEffect(() => {
    onBusyChange?.(phase !== "done" && phase !== "free" && phase !== "priority")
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
    void Promise.all([
      getMyIdentityStatus(),
      listMyEntitlements(),
      userAccountId && !seniorFromBuy ? loadRegistrationDraft(userAccountId) : Promise.resolve(null),
    ])
      .then(([status, rows, draft]) => {
        if (cancelled) return
        setLatestRows(rows)
        setIncludeFace((current) => current ?? !hasFacePhoto(rows))
        if (phaseRef.current !== "boot" && phaseRef.current !== "identity") return
        const gate = purchaseEntitlementGate(rows)
        if (gate.action === "free") {
          if (userAccountId) void clearRegistrationDraft(userAccountId)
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
        // Filed, but the face photo never arrived (the upload failed after the application was created): send only the photo,
        // otherwise staff can neither approve nor reject it (REVIEW R2).
        if (gate.action === "face" && !seniorFromBuy) {
          setFacePhotoApplicationId(gate.passengerEntitlementId)
          setRecoverFaceFor(gate.passengerEntitlementId)
          setIncludeFace(true)
          setSkipProof(true)
          setPhase("face")
          return
        }
        // Already filed: do not open the wizard or the submit button again.
        const pendingFiled = rows.find((row) => row.approvalStatus === "PENDING")
        if (pendingFiled) {
          // The server already holds the application, so a draft on this device is stale (SPECS 4.16 Q112).
          if (userAccountId) void clearRegistrationDraft(userAccountId)
          if (pendingFiled.entitlementCode === "FREE_ELDERLY") setSkipProof(true)
          setAwaitingFile(false)
          setFlowComplete(true)
          setPhase("done")
          return
        }
        // Approved priority uses the same confirmation card as an approved free ride: status, validity, and the eye.
        if (gate.action === "confirm") {
          if (userAccountId) void clearRegistrationDraft(userAccountId)
          const now = Date.now()
          const approvedPriority = rows.find(
            (row) =>
              row.entitlementClass === "PRIORITY" &&
              row.approvalStatus === "APPROVED" &&
              (row.validTo == null || new Date(row.validTo).getTime() > now),
          )
          if (approvedPriority) {
            setPriorityEntitlement(approvedPriority)
            setPhase("priority")
            return
          }
          const filed = rows.find((row) => row.approvalStatus === "PENDING" || row.approvalStatus === "APPROVED")
          if (filed?.entitlementCode === "FREE_ELDERLY") setSkipProof(true)
          setAwaitingFile(false)
          setFlowComplete(true)
          setPhase("done")
          return
        }
        // Back after leaving at the confirm screen: open it again with everything the passenger entered (SPECS 4.16 Q109).
        if (draft && (draft.entitlement || draft.skipProof)) {
          setIdentityDraft(draft.identity)
          setEntitlementDraft(draft.entitlement)
          setFaceDraft(draft.face)
          setSkipProof(draft.skipProof)
          setIncludeFace(draft.includeFace ?? true)
          setAwaitingFile(true)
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
        if (identityOk) onIdentityVerified?.()
        // Only the newest decision counts: an old rejection must not come back after a later approval expired.
        const newest = [...rows].sort((x, y) => (y.reviewedAt ?? y.validFrom ?? "").localeCompare(x.reviewedAt ?? x.validFrom ?? ""))[0]
        const rejected = newest?.approvalStatus === "REJECTED" ? newest : null
        if (rejected && !seniorFromBuy) {
          // Staff judged each part: open only the parts that failed, each with its note (SPECS 4.18 Q129).
          const files = rejected.evidenceFiles ?? []
          // A citizen ID rejected on its own screen also counts: the files were not judged, so only the citizen ID is sent again (Q123).
          if (files.some((file) => file.reviewStatus != null) || status.reviewStatus === "REJECTED") {
            const proofBad = files.find((file) => file.documentType !== "FACE_PHOTO" && file.reviewStatus === "REJECTED") ?? null
            const faceBad = files.find((file) => file.documentType === "FACE_PHOTO" && file.reviewStatus === "REJECTED") ?? null
            const identityBad = status.reviewStatus === "REJECTED"
            if (identityBad || proofBad || faceBad) {
              setResubmit({
                from: rejected,
                identity: identityBad,
                proof: proofBad !== null,
                face: faceBad !== null,
                proofNote: proofBad?.rejectReason ?? null,
                faceNote: faceBad?.rejectReason ?? null,
              })
              setSkipProof(proofBad === null)
              setIncludeFace(faceBad !== null)
              setPhase(identityBad ? "identity" : proofBad ? "benefit" : "face")
              return
            }
          }
          // A rejected citizen ID already shows its own reason on the form below, so the gold card would repeat it (SPECS 4.17 Q120).
          if (status.reviewStatus !== "REJECTED") setRejectedApplication(rejected)
          setPhase("identity")
          return
        }
        setPhase(identityOk ? "benefit" : "identity")
      })
      .catch(() => {
        if (!cancelled) setPhase("identity")
      })
    return () => {
      cancelled = true
    }
  }, [onIdentityVerified, seniorFromBuy, carriedCccd, userAccountId])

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

  // The next rejected part to send again, then the confirm screen (SPECS 4.18 Q129).
  const nextRejectedPart = (from: "identity" | "benefit") => {
    if (from === "identity" && resubmit?.proof) {
      setPhase("benefit")
      return
    }
    if (resubmit?.face) {
      openFace()
      return
    }
    openConfirm()
  }

  const holdIdentity = (draft: CarriedCccd) => {
    setIdentityDraft(draft)
    if (resubmit) {
      nextRejectedPart("identity")
      return
    }
    if (isSeniorEligibleFromDob(draft.dateOfBirth)) {
      setSkipProof(true)
      openFace()
      return
    }
    setPhase("benefit")
  }

  const afterIdentity = () => {
    // A citizen ID that staff have not reviewed yet is on file, not verified (SPECS 4.16, owner's review 10/12/2026).
    void getMyIdentityStatus()
      .then((status) => {
        const reviewed = status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED"
        setIdentityApproved(reviewed)
        if (reviewed) onIdentityVerified?.()
      })
      .catch(() => {})
    if (resubmit) {
      nextRejectedPart("identity")
      return
    }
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
    if (resubmit) {
      nextRejectedPart("benefit")
      return
    }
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

  // The face photo of an application that already exists is sent alone, then the filed notice shows (REVIEW R2).
  const finishFaceRecovery = () => {
    void listMyEntitlements()
      .then((rows) => {
        setLatestRows(rows)
        setRecoverFaceFor(null)
        setAwaitingFile(false)
        setFlowComplete(true)
        setPhase("done")
      })
      .catch(() => setPhase("face"))
  }

  const fileApplication = async () => {
    setFiling(true)
    let createdId: string | null = null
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
      if (resubmit) {
        // Only the rejected parts are sent; the server copies the parts that passed (SPECS 4.18 Q129).
        const reuseFromEntitlementId = resubmit.from.passengerEntitlementId
        const created =
          resubmit.from.entitlementCode === "FREE_ELDERLY"
            ? await openSeniorFaceReview()
            : entitlementDraft
              ? await submitEntitlementApplication({ ...entitlementDraft, reuseFromEntitlementId })
              : await resubmitKeepingProof({
                  entitlementCode: resubmit.from.entitlementCode,
                  reuseFromEntitlementId,
                  policyVersion: PRIVACY_POLICY_VERSION,
                })
        applicationId = created.passengerEntitlementId
        createdId = applicationId
      } else if (entitlementDraft) {
        const created = await submitEntitlementApplication(entitlementDraft)
        applicationId = created.passengerEntitlementId
        createdId = applicationId
      } else if (skipProof) {
        const created = await openSeniorFaceReview()
        applicationId = created.passengerEntitlementId
        createdId = applicationId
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
      if (userAccountId) void clearRegistrationDraft(userAccountId)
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
      // The application is already on the server: a second submit would be refused, so only the photo is asked for again.
      if (createdId) {
        if (userAccountId) void clearRegistrationDraft(userAccountId)
        setFacePhotoApplicationId(createdId)
        setRecoverFaceFor(createdId)
        setAwaitingFile(false)
        setPhase("face")
      }
    } finally {
      setFiling(false)
    }
  }

  const localProof = useMemo(
    () => [
      ...(identityDraft?.photoFront
        ? [{ label: t("entitlement.proofCccdFront", { fallback: "Căn cước mặt trước" }), file: identityDraft.photoFront, group: "identity" as const }]
        : []),
      ...(identityDraft?.photoBack
        ? [{ label: t("entitlement.proofCccdBack", { fallback: "Căn cước mặt sau" }), file: identityDraft.photoBack, group: "identity" as const }]
        : []),
      ...(entitlementDraft
        ? [{ label: t("entitlement.proofFront", { fallback: "Mặt trước giấy tờ" }), file: entitlementDraft.photoEvidence, group: "proof" as const }]
        : []),
      ...(entitlementDraft?.photoExtra
        ? [{ label: t("entitlement.proofBack", { fallback: "Mặt sau giấy tờ" }), file: entitlementDraft.photoExtra, group: "proof" as const }]
        : []),
      ...faceDraft.map((file, index) => ({
        label: t("entitlement.proofFace", { fallback: "Ảnh khuôn mặt" }) + (faceDraft.length > 1 ? ` ${index + 1}` : ""),
        file,
        group: "face" as const,
      })),
    ],
    [entitlementDraft, faceDraft, identityDraft, t],
  )

  const confirmDetails = useMemo(() => {
    const day = (raw: string | undefined) => {
      const parsed = parseDateOfBirth(raw)
      if (!parsed) return raw
      return `${String(parsed.getDate()).padStart(2, "0")}/${String(parsed.getMonth() + 1).padStart(2, "0")}/${parsed.getFullYear()}`
    }
    return {
      identity: [
        { label: t("identity.idNumber", { fallback: "Số CCCD" }), value: identityDraft?.idNumber },
        { label: t("identity.fullName", { fallback: "Họ và tên" }), value: identityDraft?.fullName },
        { label: t("identity.dateOfBirth", { fallback: "Ngày sinh" }), value: day(identityDraft?.dateOfBirth) },
      ],
      proof: [
        { label: t("entitlement.fullName", { fallback: "Họ và tên" }), value: entitlementDraft?.fullName },
        { label: t("entitlement.dateOfBirth", { fallback: "Ngày sinh" }), value: day(entitlementDraft?.dateOfBirth) },
        { label: t("entitlement.phone", { fallback: "Số điện thoại liên hệ" }), value: entitlementDraft?.phoneNumber },
        { label: t("entitlement.issuingAuthority", { fallback: "Cơ quan cấp" }), value: entitlementDraft?.issuerName },
        { label: t("entitlement.issuerReference", { fallback: "Mã / số giấy tờ" }), value: entitlementDraft?.issuerReference },
        { label: t("entitlement.documentExpiry", { fallback: "Hạn giấy tờ" }), value: day(entitlementDraft?.documentExpiry) },
      ],
    }
  }, [entitlementDraft, identityDraft, t])

  const goBackOneStep = () => {
    if (phase === "face" && (!skipProof || !skipIdentity)) {
      setPhase(skipProof ? "identity" : "benefit")
      return
    }
    if (phase === "benefit" && !skipIdentity) {
      setPhase("identity")
      return
    }
    if (phase === "done" && awaitingFile) {
      if (showFaceStep) setPhase("face")
      else if (!skipProof) setPhase("benefit")
      else if (!skipIdentity) setPhase("identity")
      else onBack?.()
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

  if (phase === "priority") {
    return (
      <div>
        {backBar}
        <PriorityApprovedNotice entitlement={priorityEntitlement} onBuyTicket={onBuyTicket} />
      </div>
    )
  }

  if (phase !== "identity" && phase !== "benefit" && phase !== "face" && phase !== "done") {
    return null
  }

  return (
    <div>
      {backBar}
      <TicketFlowCard steps={steps} current={flowComplete ? steps.length : phaseIndex[phase]} hideStepper={flowComplete}>
        {/* Keep each step mounted so photos and fields stay when the passenger steps back. */}
        <div hidden={phase !== "identity"}>
          {rejectedApplication ? (
            <Alert
              type="warning"
              showIcon
              className="mb-4"
              message={t("entitlement.rejectedNotice", {
                subject: entitlementDisplayName(rejectedApplication.entitlementCode, t),
                fallback: "Hồ sơ {{subject}} bị từ chối",
              })}
              description={
                rejectedApplication.rejectReason
                  ? t("entitlement.rejectedReason", {
                      reason: rejectedApplication.rejectReason,
                      fallback: "Lý do: {{reason}}. Kiểm tra lại giấy tờ rồi nộp hồ sơ mới.",
                    })
                  : t("entitlement.rejectedResubmit", {
                      fallback: "Nhân viên từ chối hồ sơ. Kiểm tra lại giấy tờ rồi nộp hồ sơ mới.",
                    })
              }
            />
          ) : null}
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
            {resubmit?.proof ? <PartRejectedNote reason={resubmit.proofNote} /> : null}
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
              onStepBack={skipIdentity ? () => onBack?.() : () => setPhase("identity")}
            />
          </div>
        )}
        {showFaceStep ? (
          <div hidden={phase !== "face"}>
            {resubmit?.face ? <PartRejectedNote reason={resubmit.faceNote} /> : null}
            {seniorFromBuy ? <div className="mb-4"><SeniorWaitTip text={t("identity.seniorReviewWait", { fallback: "Quý khách vui lòng chờ kiểm tra trong 1 đến 3 ngày làm việc. Trong lúc chờ, quý khách hãy dùng CCCD gắn chip hoặc VNeID để đi xe." })} /></div> : null}
            <PurchaseFaceStep
              passengerEntitlementId={facePhotoApplicationId}
              onHoldFiles={recoverFaceFor ? undefined : setFaceDraft}
              initialFiles={recoverFaceFor ? undefined : faceDraft}
              onContinue={recoverFaceFor ? finishFaceRecovery : openConfirm}
              onBack={recoverFaceFor ? undefined : goBackOneStep}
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
              setSubmitted(false)
              setPhase("benefit")
            }}
            awaitingFile={awaitingFile}
            filing={filing}
            onFile={() => void fileApplication()}
            onBack={goBackOneStep}
            onLeave={onBack}
            localProof={localProof}
            details={confirmDetails}
            onEdit={(target) => setPhase(target === "proof" ? "benefit" : target)}
            keptParts={
              resubmit
                ? [
                    ...(resubmit.identity ? [] : (["identity"] as const)),
                    ...(resubmit.proof || resubmit.from.entitlementCode === "FREE_ELDERLY" ? [] : (["proof"] as const)),
                    ...(resubmit.face ? [] : (["face"] as const)),
                  ]
                : []
            }
            entitlementCode={entitlementDraft?.entitlementCode ?? resubmit?.from.entitlementCode}
          />
        </div>
      </TicketFlowCard>
    </div>
  )
}

/** The note staff wrote on the part the passenger is sending again (UNI-97 SPECS 4.18 Q129). */
function PartRejectedNote({ reason }: { reason: string | null }) {
  const { t } = useTranslation()
  return (
    <Alert
      type="warning"
      showIcon
      className="mb-4"
      message={t("home.freeFlow.partRejectedTitle", { fallback: "Nhân viên yêu cầu nộp lại phần này" })}
      description={reason ?? undefined}
    />
  )
}
