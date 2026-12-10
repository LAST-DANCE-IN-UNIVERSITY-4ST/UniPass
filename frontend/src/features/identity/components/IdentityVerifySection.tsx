"use client"

import { VerifiedIdentityPhotos } from "./VerifiedIdentityPhotos"
import { useCallback, useEffect, useRef, useState } from "react"
import { Alert, App, Button, Card, Form, Input, Modal, Progress, Spin, Tag, Typography } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import {
  BulbOutlined,
  CameraOutlined,
  CheckCircleFilled,
  CheckCircleOutlined,
  FormOutlined,
  IdcardOutlined,
  LockOutlined,
  QrcodeOutlined,
  SafetyCertificateOutlined,
  ScanOutlined,
  SendOutlined,
  FileSearchOutlined,
} from "@ant-design/icons"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getMyIdentityStatus, ocrCccdPhotos, submitIdentityVerification } from "../../../services/identityService"
import type { PassengerIdentityStatusDto } from "../../../types/identity"
import { isSeniorEligibleFromDob } from "../../../lib/age/seniorEligibility"
import { SeniorCccdToast, SeniorWaitTip } from "./SeniorCccdToast"
import { previewFromFile, revokePreviews } from "../lib/photoPreview"
import { PRIVACY_POLICY_VERSION } from "../../../lib/policy/privacyPolicy"
import { EkycConsentCheckbox, EkycTermsScroll } from "../../consent/components/EkycDataConsent"
import type { CarriedCccd } from "../lib/carriedCccd"
import { collectOcrLockedKeys, ocrLockedFieldProps } from "../lib/ocrLockedFieldProps"
import { CccdPhotoCard } from "./CccdPhotoCard"
import { VerifyStepper, type VerifyStepItem } from "./VerifyStepper"

/** Printed on most chip cards when the back is too blurred to read the issuing office. */
const DEFAULT_PLACE_OF_ISSUE = "Cục Cảnh sát quản lý hành chính về trật tự xã hội"

function placeOfIssueOrDefault(raw: string | null | undefined): string {
  const trimmed = raw?.trim()
  return trimmed ? trimmed : DEFAULT_PLACE_OF_ISSUE
}

const OCR_FIELD_KEYS: (keyof FormValues)[] = [
  "idNumber",
  "fullName",
  "dateOfBirth",
  "sex",
  "nationality",
  "placeOfOrigin",
  "placeOfResidence",
  "issueDate",
  "placeOfIssue",
  "expiryDate",
  "features",
]

type FormValues = {
  idNumber: string
  fullName?: string
  dateOfBirth?: string
  sex?: string
  nationality?: string
  placeOfOrigin?: string
  placeOfResidence?: string
  issueDate?: string
  placeOfIssue?: string
  expiryDate?: string
  features?: string
}

type Props = {
  onStatusChange?: (status: PassengerIdentityStatusDto) => void
  /** When true, show the CCCD form even if already verified (re-submit; old record kept on server). */
  forceResubmit?: boolean
  /** Bump to re-fetch status (e.g. after FMC approve via live notification). */
  refreshKey?: number
  /** Shows the four-step process bar on top: used by the stand-alone check, not inside the ticket flow that has its own bar. */
  stepper?: boolean
  /** Embedded trong mua vé / đăng ký miễn phí: ẩn biểu mẫu dài khi đang chờ nhân viên duyệt CCCD. */
  collapseWhenAwaitingReview?: boolean
  /** Buying a ticket: show a plain citizen-ID form, without the staff refusal banner (UNI-97 SPECS 4.17 Q120). */
  hideRejectNotice?: boolean
  pendingContinueHint?: string
  /** Home already showed eKYC terms — only photos and ID fields here. */
  skipEkycConsent?: boolean
  /** Buy-ticket page: a 60+ scan stops payment and offers only the priority-registration handoff. */
  interceptSeniorPurchase?: boolean
  onSeniorPurchaseBlock?: (blocked: boolean) => void
  onSwitchToFreePass?: (draft: CarriedCccd) => void
  /** CCCD already scanned on the buy page. Show it filled in and do not ask for another upload. */
  prefill?: CarriedCccd | null
  /** After the prefilled citizen ID is filed, leave this screen for the staff submission step. */
  onPrefillSubmitted?: () => void
  /** True when the card date of birth is 60 or older. Priority registration skips the paper step. */
  onSeniorChange?: (senior: boolean) => void
  /** Priority registration: keep the photos here and continue. The file is sent on the confirm screen. */
  holdUntilConfirm?: boolean
  onHoldContinue?: (draft: CarriedCccd) => void
  /** Photos already chosen on this registration. Shown again so the passenger can change them. */
  seedDraft?: CarriedCccd | null
}

export function IdentityVerifySection({
  onStatusChange,
  forceResubmit = false,
  refreshKey = 0,
  stepper = false,
  collapseWhenAwaitingReview = false,
  hideRejectNotice = false,
  pendingContinueHint,
  skipEkycConsent = false,
  interceptSeniorPurchase = false,
  onSeniorPurchaseBlock,
  onSwitchToFreePass,
  prefill = null,
  onPrefillSubmitted,
  onSeniorChange,
  holdUntilConfirm = false,
  onHoldContinue,
  seedDraft = null,
}: Props) {
  const { t } = useTranslation()
  const { message: toast, modal } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [status, setStatus] = useState<PassengerIdentityStatusDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  // The privacy-policy box starts unticked and must be ticked to send (UNI-97 Q81).
  const [consent, setConsent] = useState(skipEkycConsent)
  const [seniorFromOcr, setSeniorFromOcr] = useState(false)
  const [seniorToastOpen, setSeniorToastOpen] = useState(false)
  const [seniorBlockOpen, setSeniorBlockOpen] = useState(false)
  const closeSeniorToast = useCallback(() => setSeniorToastOpen(false), [])
  const dismissSeniorBlock = useCallback(() => {
    setSeniorBlockOpen(false)
    onBlockRef.current?.(false)
  }, [])
  const interceptRef = useRef(interceptSeniorPurchase)
  const onBlockRef = useRef(onSeniorPurchaseBlock)
  const onSwitchRef = useRef(onSwitchToFreePass)
  const prefillRef = useRef(prefill)
  const onPrefillSubmittedRef = useRef(onPrefillSubmitted)
  interceptRef.current = interceptSeniorPurchase
  onBlockRef.current = onSeniorPurchaseBlock
  onSwitchRef.current = onSwitchToFreePass
  prefillRef.current = prefill
  onPrefillSubmittedRef.current = onPrefillSubmitted
  const watchedDob = Form.useWatch("dateOfBirth", form)

  useEffect(() => {
    if (typeof watchedDob === "string" && isSeniorEligibleFromDob(watchedDob)) {
      setSeniorFromOcr(true)
    }
  }, [watchedDob])
  useEffect(() => {
    if (skipEkycConsent) setConsent(true)
  }, [skipEkycConsent])

  useEffect(() => {
    const draft = prefillRef.current
    if (!draft) return
    let cancelled = false
    form.setFieldsValue({
      idNumber: draft.idNumber,
      fullName: draft.fullName,
      dateOfBirth: draft.dateOfBirth,
      sex: draft.sex,
      nationality: draft.nationality,
      placeOfOrigin: draft.placeOfOrigin,
      placeOfResidence: draft.placeOfResidence,
      issueDate: draft.issueDate,
      placeOfIssue: placeOfIssueOrDefault(draft.placeOfIssue),
      expiryDate: draft.expiryDate,
      features: draft.features,
    })
    setOcrLockedFields(
      collectOcrLockedKeys(
        {
          idNumber: draft.idNumber,
          fullName: draft.fullName,
          dateOfBirth: draft.dateOfBirth,
          sex: draft.sex,
          nationality: draft.nationality,
          placeOfOrigin: draft.placeOfOrigin,
          placeOfResidence: draft.placeOfResidence,
          issueDate: draft.issueDate,
          placeOfIssue: placeOfIssueOrDefault(draft.placeOfIssue),
          expiryDate: draft.expiryDate,
          features: draft.features,
        },
        OCR_FIELD_KEYS,
      ),
    )
    void (async () => {
      const [front, back] = await Promise.all([
        draft.photoFront ? previewFromFile(draft.photoFront) : Promise.resolve([]),
        draft.photoBack ? previewFromFile(draft.photoBack) : Promise.resolve([]),
      ])
      if (cancelled) {
        revokePreviews(front)
        revokePreviews(back)
        return
      }
      setFrontList(front)
      setBackList(back)
    })()
    return () => {
      cancelled = true
    }
  }, [form, prefill])

  useEffect(() => {
    if (!seedDraft || prefill) return
    if (form.getFieldValue("idNumber")) return
    let cancelled = false
    const placeOfIssue = placeOfIssueOrDefault(seedDraft.placeOfIssue)
    form.setFieldsValue({
      idNumber: seedDraft.idNumber,
      fullName: seedDraft.fullName,
      dateOfBirth: seedDraft.dateOfBirth,
      sex: seedDraft.sex,
      nationality: seedDraft.nationality,
      placeOfOrigin: seedDraft.placeOfOrigin,
      placeOfResidence: seedDraft.placeOfResidence,
      issueDate: seedDraft.issueDate,
      placeOfIssue,
      expiryDate: seedDraft.expiryDate,
      features: seedDraft.features,
    })
    void (async () => {
      const [front, back] = await Promise.all([
        seedDraft.photoFront ? previewFromFile(seedDraft.photoFront) : Promise.resolve([]),
        seedDraft.photoBack ? previewFromFile(seedDraft.photoBack) : Promise.resolve([]),
      ])
      if (cancelled) {
        revokePreviews(front)
        revokePreviews(back)
        return
      }
      setFrontList(front)
      setBackList(back)
      setOcrLockedFields(
        collectOcrLockedKeys(
          {
            idNumber: seedDraft.idNumber,
            fullName: seedDraft.fullName,
            dateOfBirth: seedDraft.dateOfBirth,
            sex: seedDraft.sex,
            nationality: seedDraft.nationality,
            placeOfOrigin: seedDraft.placeOfOrigin,
            placeOfResidence: seedDraft.placeOfResidence,
            issueDate: seedDraft.issueDate,
            placeOfIssue,
            expiryDate: seedDraft.expiryDate,
            features: seedDraft.features,
          },
          OCR_FIELD_KEYS,
        ),
      )
    })()
    return () => {
      cancelled = true
    }
  }, [form, prefill, seedDraft])
  const [ocrLoading, setOcrLoading] = useState(false)
  const [ocrProgress, setOcrProgress] = useState(0)
  const [frontList, setFrontList] = useState<UploadFile[]>([])
  const [backList, setBackList] = useState<UploadFile[]>([])
  const ocrKeyRef = useRef<string>("")
  const [ocrLockedFields, setOcrLockedFields] = useState<Set<string>>(() => new Set())
  const progressTimerRef = useRef<ReturnType<typeof setInterval> | null>(null)

  const showError = useCallback(
    (content: string) => {
      modal.error({
        title: t("identity.errorTitle", { fallback: "Không thể xác thực danh tính" }),
        content,
        centered: true,
        okText: t("common.close", { fallback: "Đóng" }),
      })
    },
    [modal, t],
  )

  const applyStatus = useCallback(
    (next: PassengerIdentityStatusDto) => {
      setStatus(next)
      onStatusChange?.(next)
    },
    [onStatusChange],
  )

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const data = await getMyIdentityStatus()
        if (!cancelled) applyStatus(data)
      } catch (err) {
        if (!cancelled && refreshKey === 0) {
          showError(
            err instanceof ApiError
              ? err.message
              : t("identity.loadError", { fallback: "Không tải được trạng thái xác thực." }),
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [applyStatus, showError, t, refreshKey])

  useEffect(() => {
    return () => {
      if (progressTimerRef.current) clearInterval(progressTimerRef.current)
      revokePreviews(frontList)
      revokePreviews(backList)
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps -- revoke only on unmount
  }, [])

  const runOcr = useCallback(
    async (photoFront: File, photoBack: File) => {
      const key = `${photoFront.name}:${photoFront.size}:${photoBack.name}:${photoBack.size}:${photoFront.lastModified}:${photoBack.lastModified}`
      if (key === ocrKeyRef.current) return
      ocrKeyRef.current = key

      setOcrLoading(true)
      setOcrProgress(8)
      if (progressTimerRef.current) clearInterval(progressTimerRef.current)
      progressTimerRef.current = setInterval(() => {
        setOcrProgress((p) => (p >= 90 ? p : p + 7))
      }, 400)

      try {
        const data = await ocrCccdPhotos({ photoFront, photoBack })
        const patch: FormValues = {
          idNumber: data.idNumber ?? "",
          fullName: data.fullName ?? undefined,
          dateOfBirth: data.dateOfBirth ?? undefined,
          sex: data.sex ?? undefined,
          nationality: data.nationality ?? undefined,
          placeOfOrigin: data.placeOfOrigin ?? undefined,
          placeOfResidence: data.placeOfResidence ?? undefined,
          issueDate: data.issueDate ?? undefined,
          placeOfIssue: placeOfIssueOrDefault(data.placeOfIssue),
          expiryDate: data.expiryDate ?? undefined,
          features: data.features ?? undefined,
        }
        form.setFieldsValue(patch)
        setOcrLockedFields(collectOcrLockedKeys(patch, OCR_FIELD_KEYS))
        setOcrProgress(100)
        const senior = isSeniorEligibleFromDob(patch.dateOfBirth)
        setSeniorFromOcr(senior)
        onSeniorChange?.(senior)
        if (senior && interceptRef.current) {
          setSeniorBlockOpen(true)
          onBlockRef.current?.(true)
        } else if (senior) {
          setSeniorToastOpen(true)
        }
        if (!(senior && interceptRef.current)) toast.success(
          t("identity.ocrSuccess", {
            fallback: "Đã đọc CCCD. Bạn có thể gửi xác thực.",
          }),
        )
      } catch (err) {
        // Keep ocrKeyRef so the same pair is not auto-retried (avoids infinite OCR loop).
        const fromApi = err instanceof ApiError ? err.message.trim() : ""
        showError(
          fromApi ||
            t("identity.ocrTimeoutOrNetwork", {
              fallback:
                "Đọc CCCD bị gián đoạn (mạng / Gemini chậm). Giữ nguyên ảnh và thử lại sau vài giây.",
            }),
        )
      } finally {
        if (progressTimerRef.current) {
          clearInterval(progressTimerRef.current)
          progressTimerRef.current = null
        }
        setOcrLoading(false)
        setTimeout(() => setOcrProgress(0), 600)
      }
    },
    [form, onSeniorChange, showError, t, toast],
  )

  // Fire OCR only when the photo pair changes — never when ocrLoading flips
  // (that + clearing the key on error caused an infinite retry loop).
  useEffect(() => {
    const front = frontList[0]?.originFileObj
    const back = backList[0]?.originFileObj
    if (!front || !back || status?.reviewStatus === "PENDING" || saving || prefillRef.current) return
    void runOcr(front, back)
  }, [frontList, backList, runOcr, saving, status?.reviewStatus])

  const carriedDraft = (): CarriedCccd => {
    const values = form.getFieldsValue()
    return {
      idNumber: values.idNumber ?? "",
      fullName: values.fullName,
      dateOfBirth: values.dateOfBirth,
      sex: values.sex,
      nationality: values.nationality,
      placeOfOrigin: values.placeOfOrigin,
      placeOfResidence: values.placeOfResidence,
      issueDate: values.issueDate,
      placeOfIssue: placeOfIssueOrDefault(values.placeOfIssue),
      expiryDate: values.expiryDate,
      features: values.features,
      photoFront: (frontList[0]?.originFileObj as File | undefined) ?? null,
      photoBack: (backList[0]?.originFileObj as File | undefined) ?? null,
    }
  }

  const onFinish = async (values: FormValues, leaveForFreePass = false) => {
    const identityOnFile =
      status?.passengerIdentityId != null &&
      (status.reviewStatus === "PENDING" ||
        status.reviewStatus === "APPROVED" ||
        status.verifiedEnoughForEntitlement)
    if (prefill && identityOnFile) {
      onPrefillSubmittedRef.current?.()
      return
    }
    const photoFront = frontList[0]?.originFileObj
    const photoBack = backList[0]?.originFileObj
    if (!photoFront || !photoBack) {
      showError(
        t("identity.photoRequired", {
          fallback: "Cần chọn đủ ảnh mặt trước và mặt sau CCCD (JPG, PNG hoặc WEBP).",
        }),
      )
      return
    }
    if (holdUntilConfirm) {
      onHoldContinue?.(carriedDraft())
      return
    }
    setSaving(true)
    try {
      const next = await submitIdentityVerification({
        idNumber: values.idNumber,
        photoFront,
        photoBack,
        policyVersion: PRIVACY_POLICY_VERSION,
      })
      applyStatus(next)
      if (leaveForFreePass) {
        onSwitchRef.current?.(carriedDraft())
        return
      }
      if (prefill) {
        onPrefillSubmittedRef.current?.()
        return
      }
      toast.success(
        next.verifiedEnoughForEntitlement
          ? t("identity.autoVerified", { fallback: "Căn cước đã được xác thực." })
          : t("identity.submitSuccess", { fallback: "Đã nộp ảnh. Hồ sơ chờ nhân viên kiểm tra." }),
      )
    } catch (err) {
      if (prefill && err instanceof ApiError && err.status === 409) {
        const latest = await getMyIdentityStatus().catch(() => null)
        if (latest?.passengerIdentityId != null) {
          onPrefillSubmittedRef.current?.()
          return
        }
      }
      if (leaveForFreePass && err instanceof ApiError && err.status === 409) {
        onSwitchRef.current?.(carriedDraft())
        return
      }
      showError(
        err instanceof ApiError
          ? err.message
          : t("identity.submitError", { fallback: "Không nộp được hồ sơ xác thực." }),
      )
    } finally {
      setSaving(false)
    }
  }

  // The four steps of the check, shown by the process bar (UNI-90).
  const stepItems: readonly VerifyStepItem[] = [
    { key: "photos", title: t("identity.flow.step1Title", { fallback: "Chụp 2 mặt căn cước" }), hint: t("identity.flow.step1Hint", { fallback: "Mặt trước và mặt sau" }), icon: <CameraOutlined aria-hidden /> },
    { key: "read", title: t("identity.flow.step2Title", { fallback: "Đọc thông tin" }), hint: t("identity.flow.step2Hint", { fallback: "Hệ thống tự đọc" }), icon: <ScanOutlined aria-hidden /> },
    { key: "confirm", title: t("identity.flow.step3Title", { fallback: "Kiểm tra và xác nhận" }), hint: t("identity.flow.step3Hint", { fallback: "Soát lại thông tin" }), icon: <FileSearchOutlined aria-hidden /> },
    { key: "qr", title: t("identity.flow.step4Title", { fallback: "Nhận mã QR" }), hint: t("identity.flow.step4Hint", { fallback: "Đi xe bằng số dư ví" }), icon: <QrcodeOutlined aria-hidden /> },
  ]

  if (loading) {
    return <Typography.Text type="secondary">{t("common.loading", { fallback: "Đang tải..." })}</Typography.Text>
  }

  if (
    status?.verifiedEnoughForEntitlement &&
    status.passengerIdentityId != null &&
    !forceResubmit &&
    !prefill
  ) {
    return (
      <div className="mx-auto flex w-full max-w-3xl flex-col gap-6">
        {stepper ? <VerifyStepper items={stepItems} current={stepItems.length} /> : null}
      <div className="mx-auto flex w-full max-w-2xl flex-col items-center gap-3 rounded-2xl border border-success bg-success-soft px-6 py-8 text-center">
        <SafetyCertificateOutlined className="text-5xl text-success" aria-hidden />
        <h3 className="m-0 text-lg font-bold text-text">
          {t("identity.verifiedTitle", { fallback: "Danh tính đã xác thực" })}
        </h3>
        <p className="m-0 max-w-md text-sm text-text-muted">
          {t("identity.verifiedHint", { fallback: "Thông tin căn cước đã được duyệt. Bạn có thể tiếp tục." })}
        </p>
        <div className="flex flex-wrap items-center justify-center gap-2 text-sm">
          <Tag color="green" className="m-0">
            {status.verificationLevel}
          </Tag>
          {status.idNumberLast4 ? (
            <span className="font-mono text-text">
              {t("identity.last4", { fallback: "CCCD ····" })}
              {status.idNumberLast4}
            </span>
          ) : null}
        </div>
        <VerifiedIdentityPhotos passengerIdentityId={status.passengerIdentityId} />
      </div>
      </div>
    )
  }

  const pending = status?.reviewStatus === "PENDING"
  const showSeniorOcrNotice =
    !prefill &&
    !interceptSeniorPurchase &&
    !pending &&
    (seniorFromOcr || isSeniorEligibleFromDob(typeof watchedDob === "string" ? watchedDob : undefined))
  const rejected = status?.reviewStatus === "REJECTED"
  if (pending && !rejected && !prefill) {
    if (collapseWhenAwaitingReview) {
      return (
        <Alert
          type="info"
          showIcon
          icon={<IdcardOutlined />}
          message={
            <span className="inline-flex flex-wrap items-center gap-2 font-semibold">
              {t("identity.pendingTitle", { fallback: "Đang chờ duyệt căn cước" })}
              <ReviewStatusTag status="PENDING" />
            </span>
          }
          description={
            pendingContinueHint ??
            t("identity.pendingFlowHint", {
              fallback: "Bấm Tiếp tục để sang bước tiếp theo.",
            })
          }
        />
      )
    }
    return (
      <Alert
        type="info"
        showIcon
        title={t("identity.qrPendingTitle", { fallback: "Căn cước đã nộp" })}
        description={t("identity.seniorReviewWait", {
          fallback:
            "Quý khách vui lòng chờ kiểm tra trong 1 đến 3 ngày làm việc. Trong lúc chờ, quý khách hãy dùng CCCD gắn chip hoặc VNeID để đi xe.",
        })}
      />
    )
  }
  const formLocked = !prefill && (loading || pending || saving || ocrLoading)
  const uploadLocked = Boolean(prefill) || pending || ocrLoading || saving
  const ocrTip = t("identity.ocrRunning", { fallback: "Đang đọc thông tin trên CCCD…" })

  const hasPhotos = frontList.length > 0 && backList.length > 0
  const ocrProps = (name: keyof FormValues) => ocrLockedFieldProps(ocrLockedFields.has(name))
  // 0 photos, 1 reading the card, 2 check and confirm (also while sending or waiting for staff).
  const stage = ocrLoading ? 1 : hasPhotos || pending ? 2 : 0

  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-5">
      <SeniorCccdToast open={seniorToastOpen && !interceptSeniorPurchase} onClose={closeSeniorToast} />
      <Modal
        open={seniorBlockOpen}
        centered
        width={420}
        mask={{ closable: true }}
        keyboard
        onCancel={dismissSeniorBlock}
        footer={null}
        title={t("identity.seniorBlockTitle", { fallback: "Quý khách không cần mua vé" })}
        styles={{ header: { textAlign: "center", marginBottom: 0 }, body: { paddingTop: 8 } }}
      >
        <div className="flex flex-col items-center gap-4 pb-1 text-center">
          <span className="flex h-16 w-16 items-center justify-center rounded-full bg-success-soft text-4xl text-success">
            <CheckCircleFilled aria-hidden />
          </span>
          <p className="m-0 w-full rounded-2xl bg-primary-soft px-4 py-4 text-2xl font-bold leading-normal text-primary">
            {t("identity.seniorBlockHero", { fallback: "Miễn phí 100%" })}
          </p>
          <div className="flex w-full flex-col gap-2 text-left">
            <p className="m-0 text-lg leading-normal text-text">
              {t("identity.seniorBlockLine1", { fallback: "Căn cước cho thấy quý khách từ đủ 60 tuổi." })}
            </p>
            <p className="m-0 text-lg leading-normal text-text">
              {t("identity.seniorBlockLine2", { fallback: "Xe buýt và Metro không tính tiền." })}
            </p>
          </div>
          <Button
            type="primary"
            size="large"
            block
            loading={saving}
            className="h-12 rounded-full text-base font-semibold"
            onClick={() => {
              onSwitchRef.current?.(carriedDraft())
            }}
          >
            {t("identity.seniorBlockAction", { fallback: "Chuyển sang đăng ký đối tượng ưu tiên" })}
          </Button>
        </div>
      </Modal>
      {prefill ? (
        <SeniorWaitTip
          text={t("identity.seniorReviewWait", {
            fallback:
              "Quý khách vui lòng chờ kiểm tra trong 1 đến 3 ngày làm việc. Trong lúc chờ, quý khách hãy dùng CCCD gắn chip hoặc VNeID để đi xe.",
          })}
        />
      ) : null}

      {stepper ? (
        <div className="rounded-2xl border border-border bg-surface px-3 py-5 shadow-card sm:px-6">
          <VerifyStepper items={stepItems} current={stage} busy={ocrLoading || saving} />
        </div>
      ) : null}

      {showSeniorOcrNotice ? (
        <>
          <Alert
            type="success"
            showIcon
            message={t("identity.ocrSeniorTitle", { fallback: "Hồ sơ đã tiếp nhận" })}
            description={t("identity.ocrSeniorSummary", {
              fallback: "Đang đối chiếu ảnh chân dung và căn cước. Tối đa 1 đến 3 ngày làm việc.",
            })}
          />
          <SeniorWaitTip />
        </>
      ) : null}

      {pending && !prefill ? (
        <Alert
          type="info"
          showIcon
          icon={<IdcardOutlined />}
          message={
            <span className="inline-flex flex-wrap items-center gap-2 font-semibold">
              {t("identity.pendingTitle", { fallback: "Đang chờ duyệt" })}
              <ReviewStatusTag status="PENDING" />
            </span>
          }
          description={
            status?.idNumberLast4
              ? `${t("identity.last4", { fallback: "CCCD ····" })}${status.idNumberLast4}`
              : undefined
          }
        />
      ) : null}

      {rejected && !hideRejectNotice ? (
        <Alert
          type="warning"
          showIcon
          message={
            <span className="inline-flex flex-wrap items-center gap-2 font-semibold">
              {t("identity.rejectedTitle", { fallback: "Hồ sơ bị từ chối — nộp lại" })}
              <ReviewStatusTag status="REJECTED" />
            </span>
          }
          description={status?.rejectReason ?? undefined}
        />
      ) : null}

      <Spin
        spinning={ocrLoading}
        tip={
          <div className="flex w-56 flex-col gap-2 text-left">
            <span>{ocrTip}</span>
            <Progress percent={ocrProgress} status="active" size="small" />
          </div>
        }
      >
        <Form
          form={form}
          layout="vertical"
          onFinish={(v) => void onFinish(v)}
          disabled={formLocked}
          aria-busy={ocrLoading}
          className="flex flex-col gap-5"
        >
          {!skipEkycConsent ? (
            <section className="rounded-2xl border border-border bg-surface p-4 shadow-card sm:p-6">
              <h3 className="m-0 mb-3 inline-flex items-center gap-2 text-base font-bold text-text">
                <SafetyCertificateOutlined className="text-primary" aria-hidden />
                {t("privacy.ekycTitle", { fallback: "Thông báo xác thực tài khoản" })}
              </h3>
              <EkycTermsScroll scrollId="identity-ekyc-terms" maxHeightClass="max-h-48" />
            </section>
          ) : null}

          <section className="rounded-2xl border border-border bg-surface p-4 shadow-card sm:p-6">
            <h3 className="m-0 mb-4 inline-flex items-center gap-2 text-base font-bold text-text">
              <CameraOutlined className="text-primary" aria-hidden />
              {t("identity.sectionPhotos", { fallback: "Ảnh căn cước công dân" })}
            </h3>
            <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
              <CccdPhotoCard
                step={1}
                side="front"
                label={t("identity.photoFront", { fallback: "Ảnh CCCD mặt trước" })}
                hint={t("identity.photoFrontHint", { fallback: "Mặt trước, JPG, PNG hoặc WEBP, tối đa 5 MB." })}
                fileList={frontList}
                disabled={uploadLocked}
                onChange={(next) => {
                  ocrKeyRef.current = ""
                  setOcrLockedFields(new Set())
                  setFrontList(next)
                }}
              />
              <CccdPhotoCard
                step={2}
                side="back"
                label={t("identity.photoBack", { fallback: "Ảnh CCCD mặt sau" })}
                hint={t("identity.photoBackHint", { fallback: "Mặt sau, JPG, PNG hoặc WEBP, tối đa 5 MB." })}
                fileList={backList}
                disabled={uploadLocked}
                onChange={(next) => {
                  ocrKeyRef.current = ""
                  setOcrLockedFields(new Set())
                  setBackList(next)
                }}
              />
            </div>
            <ul className="m-0 mt-5 grid list-none grid-cols-1 gap-2 p-0 sm:grid-cols-3">
              {[
                { icon: <BulbOutlined aria-hidden />, text: t("identity.flow.tipLight", { fallback: "Đủ sáng, không bị lóa" }) },
                { icon: <ScanOutlined aria-hidden />, text: t("identity.flow.tipCorners", { fallback: "Thấy rõ bốn góc thẻ" }) },
                { icon: <CheckCircleOutlined aria-hidden />, text: t("identity.flow.tipValid", { fallback: "Căn cước còn hạn sử dụng" }) },
              ].map((tip) => (
                <li key={tip.text} className="flex items-center gap-2 rounded-xl bg-primary-soft px-3 py-2 text-xs font-semibold text-text">
                  <span className="text-base text-primary">{tip.icon}</span>
                  {tip.text}
                </li>
              ))}
            </ul>
          </section>

          <Card
            size="small"
            className={`rounded-2xl border-border shadow-card ${hasPhotos || pending || prefill ? "" : "hidden"}`}
            title={
              <span className="inline-flex items-center gap-2 font-semibold text-text">
                <FormOutlined className="text-primary" aria-hidden />
                {t("identity.sectionInfo", { fallback: "Thông tin trên căn cước" })}
              </span>
            }
          >
            <div className="grid grid-cols-1 gap-x-4 md:grid-cols-2">
              <Form.Item
                name="idNumber"
                label={t("identity.idNumber", { fallback: "Số CCCD" })}
                rules={[{ required: true, message: t("identity.idNumberRequired", { fallback: "Nhập số CCCD" }) }]}
              >
                <Input maxLength={12} placeholder="012345678901" {...ocrProps("idNumber")} />
              </Form.Item>
              <Form.Item name="fullName" label={t("identity.fullName", { fallback: "Họ và tên" })}>
                <Input maxLength={150} {...ocrProps("fullName")} />
              </Form.Item>
              <Form.Item name="dateOfBirth" label={t("identity.dateOfBirth", { fallback: "Ngày sinh" })}>
                <Input placeholder="dd/MM/yyyy" {...ocrProps("dateOfBirth")} />
              </Form.Item>
              <Form.Item name="sex" label={t("identity.sex", { fallback: "Giới tính" })}>
                <Input {...ocrProps("sex")} />
              </Form.Item>
              <Form.Item name="nationality" label={t("identity.nationality", { fallback: "Quốc tịch" })}>
                <Input {...ocrProps("nationality")} />
              </Form.Item>
              <Form.Item name="issueDate" label={t("identity.issueDate", { fallback: "Ngày cấp" })}>
                <Input {...ocrProps("issueDate")} />
              </Form.Item>
              <Form.Item name="placeOfIssue" label={t("identity.placeOfIssue", { fallback: "Nơi cấp" })}>
                <Input maxLength={200} {...ocrLockedFieldProps(true)} />
              </Form.Item>
              <Form.Item name="expiryDate" label={t("identity.expiryDate", { fallback: "Có giá trị đến" })}>
                <Input {...ocrProps("expiryDate")} />
              </Form.Item>
              <Form.Item name="placeOfOrigin" label={t("identity.placeOfOrigin", { fallback: "Quê quán" })}>
                <Input {...ocrProps("placeOfOrigin")} />
              </Form.Item>
              <Form.Item
                name="placeOfResidence"
                label={t("identity.placeOfResidence", { fallback: "Nơi thường trú" })}
                className="md:col-span-2"
              >
                <Input.TextArea rows={2} {...ocrProps("placeOfResidence")} />
              </Form.Item>
              <Form.Item
                name="features"
                label={t("identity.features", { fallback: "Đặc điểm nhận dạng" })}
                className="md:col-span-2"
              >
                <Input.TextArea rows={2} {...ocrProps("features")} />
              </Form.Item>
            </div>
          </Card>

          <div className="flex flex-col items-center gap-3">
            {!skipEkycConsent ? (
              <div className="w-full max-w-lg rounded-xl border border-border bg-surface-muted p-3">
                <EkycConsentCheckbox
                  checked={consent}
                  onChange={setConsent}
                  disabled={pending || saving}
                  termsScrollId="identity-ekyc-terms"
                />
              </div>
            ) : null}
            {seniorBlockOpen ? null : (
            <Button
              type="primary"
              size="large"
              htmlType="submit"
              icon={holdUntilConfirm ? undefined : <SendOutlined aria-hidden />}
              loading={saving}
              disabled={(!prefill && pending && !holdUntilConfirm) || ocrLoading || !hasPhotos || !consent}
              className="h-12 w-full max-w-sm rounded-full font-semibold"
            >
              {holdUntilConfirm
                ? t("ticket.purchase.continue", { fallback: "Tiếp tục" })
                : prefill
                  ? t("entitlement.submit", { fallback: "Nộp hồ sơ" })
                  : t("identity.submit", { fallback: "Gửi xác thực" })}
            </Button>
            )}
            <p className="m-0 inline-flex items-center gap-1.5 text-xs text-text-muted">
              <LockOutlined aria-hidden />
              {t("identity.flow.privacy", { fallback: "Ảnh chỉ dùng để xác thực danh tính của bạn." })}
            </p>
          </div>
        </Form>
      </Spin>
    </div>
  )
}
