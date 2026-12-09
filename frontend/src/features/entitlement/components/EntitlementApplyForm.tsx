"use client"

import { useCallback, useEffect, useMemo, useRef, useState } from "react"
import { Alert, App, AutoComplete, Button, Card, Checkbox, Form, Input, Progress, Select, Spin } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import { BulbOutlined, CameraOutlined, CheckCircleOutlined, ScanOutlined } from "@ant-design/icons"
import { CccdPhotoCard } from "../../identity/components/CccdPhotoCard"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import {
  listEntitlementTypes,
  listMyEntitlements,
  ocrEntitlementEvidence,
  submitEntitlementApplication,
  type SubmitEntitlementInput,
} from "../../../services/entitlementService"
import { getMyProfile } from "../../../services/passengerProfileService"
import type { EntitlementApplicationDto, EntitlementTypeDto } from "../../../types/entitlement"
import type { PassengerProfileDto } from "../../../types/passengerProfile"
import { majorSuggestions } from "../data/vnMajors"
import { entitlementDisplayName } from "../lib/entitlementDisplayName"
import { PRIVACY_POLICY_VERSION } from "../../../lib/policy/privacyPolicy"
import { PrivacyConsent } from "../../consent/components/PrivacyConsent"
import { collectOcrLockedKeys, ocrLockedFieldProps } from "../../identity/lib/ocrLockedFieldProps"
import { isCccdPhotoFile, previewFromFile, revokePreviews } from "../../identity/lib/photoPreview"

const PROOF_MAX_BYTES = 5 * 1024 * 1024

/** VN mobile: 0xxxxxxxxx or +84xxxxxxxxx / 84xxxxxxxxx (9 digits after 0/+84). */
const VN_PHONE_RE = /^(?:\+?84|0)(?:3|5|7|8|9)\d{8}$/

/** Backend keeps an existing phone; multipart still requires a non-blank value. */
const PHONE_SENTINEL_WHEN_MASKED = "0900000000"

function hasText(value: unknown): boolean {
  return Boolean(String(value ?? "").trim())
}

type FormValues = {
  entitlementCode: string
  fullName: string
  dateOfBirth: string
  phoneNumber: string
  issuerName?: string
  issuerReference?: string
  facultyOrMajor?: string
  courseOrExpiry?: string
  householdAddress?: string
  certificateNumber?: string
  issuingAuthority?: string
  effectiveYear?: string
  disabilityLevel?: string
  meritCategory?: string
  companyOrZoneName?: string
  employeeCode?: string
  confirmationValidTo?: string
}

type Props = {
  /** When false, form stays locked until identity is COUNTER_VERIFIED / EKYC_ID (UNI-103 Q10 a). */
  verificationUnlocked?: boolean
  /** Chỉ hiện loại FREE hoặc PRIORITY (luồng Trang chủ / mua vé). */
  entitlementClassFilter?: "FREE" | "PRIORITY"
  /** Bỏ mã tự cấp theo tuổi (FREE_ELDERLY, …). */
  excludeEntitlementCodes?: ReadonlySet<string>
  /** Ít ghi chú, không bọc Card ngoài. */
  compactUi?: boolean
  /** Notifies parent (e.g. profile progress) when the passenger's entitlement list changes. */
  onApplicationsChange?: (rows: EntitlementApplicationDto[]) => void
  /** Parent opens the update form (after confirm modal); bumps to re-open. */
  openUpdateRequestKey?: number
  /** Bump to reload my entitlement history (e.g. after FMC approve via live notification). */
  refreshKey?: number
  /** Purchase flow: called once after a successful submit (parent routes to face photos when required). */
  onSubmitted?: (created: EntitlementApplicationDto) => void
  /** Name and date of birth read from the citizen ID on the previous step, before that file is sent. */
  identitySeed?: { fullName?: string; dateOfBirth?: string }
  /** Keep the proof locally. The parent sends it on the confirm screen. */
  onHoldContinue?: (input: SubmitEntitlementInput) => void
  /** Proof already chosen on this registration, shown again so it can be changed. */
  resumeDraft?: SubmitEntitlementInput | null
  /** Step back to the previous screen. The form stays filled. */
  onStepBack?: () => void
}

function isPdfFile(file: File): boolean {
  return file.type === "application/pdf" || file.name.toLowerCase().endsWith(".pdf")
}

function isProofFile(file: File): boolean {
  if (file.size <= 0 || file.size > PROOF_MAX_BYTES) return false
  return isPdfFile(file) || isCccdPhotoFile(file)
}

/** Map OCR dates (often dd/MM/yyyy on VN cards) to HTML date input yyyy-MM-dd. */
function toHtmlDate(raw: string | null | undefined): string | undefined {
  if (!raw) return undefined
  const s = raw.trim()
  if (/^\d{4}-\d{2}-\d{2}$/.test(s)) return s
  const slash = /^(\d{1,2})[/.-](\d{1,2})[/.-](\d{4})$/.exec(s)
  if (slash) {
    const day = slash[1].padStart(2, "0")
    const month = slash[2].padStart(2, "0")
    const year = slash[3]
    return `${year}-${month}-${day}`
  }
  return undefined
}

function normalizeVnPhone(raw: string): string {
  return raw.trim().replace(/[\s.\-()]/g, "")
}

type ProofSlots = {
  frontLabel: string
  frontHint: string
  backLabel: string
  backHint: string
}

function proofSlots(code: string | undefined, t: (key: string, options?: { fallback: string }) => string): ProofSlots {
  switch (code) {
    case "PRIORITY_STUDENT":
      return {
        frontLabel: t("entitlement.slotStudentFront", { fallback: "Mặt trước thẻ HSSV" }),
        frontHint: t("entitlement.slotFormats", { fallback: "JPG, JPEG, PNG, WEBP, PDF · tối đa 5 MB" }),
        backLabel: t("entitlement.slotStudentBack", { fallback: "Mặt sau thẻ HSSV" }),
        backHint: t("entitlement.slotOneSided", { fallback: "Không bắt buộc nếu dùng giấy xác nhận một mặt" }),
      }
    case "PRIORITY_IZ_WORKER":
      return {
        frontLabel: t("entitlement.slotWorkerFront", { fallback: "Thẻ nhân viên hoặc giấy xác nhận đang làm việc tại khu công nghiệp" }),
        frontHint: t("entitlement.slotFormats", { fallback: "JPG, JPEG, PNG, WEBP, PDF · tối đa 5 MB" }),
        backLabel: t("entitlement.slotWorkerBack", { fallback: "Mặt sau thẻ" }),
        backHint: t("entitlement.slotWorkerBackHint", { fallback: "Không bắt buộc. Chỉ cần nếu hạn thẻ nằm ở mặt sau" }),
      }
    case "FREE_DISABLED":
      return {
        frontLabel: t("entitlement.slotDisabledFront", { fallback: "Mặt trước giấy xác nhận khuyết tật" }),
        frontHint: t("entitlement.slotFormats", { fallback: "JPG, JPEG, PNG, WEBP, PDF · tối đa 5 MB" }),
        backLabel: t("entitlement.slotInsideBack", { fallback: "Mặt trong hoặc mặt sau" }),
        backHint: t("entitlement.slotDisabledBackHint", { fallback: "Không bắt buộc nếu giấy một mặt. Nên có nếu mặt sau ghi mức độ khuyết tật" }),
      }
    case "FREE_MERIT":
      return {
        frontLabel: t("entitlement.slotMeritFront", { fallback: "Mặt trước giấy người có công hoặc thẻ thương bệnh binh" }),
        frontHint: t("entitlement.slotFormats", { fallback: "JPG, JPEG, PNG, WEBP, PDF · tối đa 5 MB" }),
        backLabel: t("entitlement.slotInsideBack", { fallback: "Mặt trong hoặc mặt sau" }),
        backHint: t("entitlement.slotOneSided", { fallback: "Không bắt buộc nếu dùng giấy xác nhận một mặt" }),
      }
    default:
      return {
        frontLabel: t("entitlement.slotPoorFront", { fallback: "Mặt trước sổ hộ nghèo hoặc giấy xác nhận" }),
        frontHint: t("entitlement.slotFormats", { fallback: "JPG, JPEG, PNG, WEBP, PDF · tối đa 5 MB" }),
        backLabel: t("entitlement.slotInsideBack", { fallback: "Mặt trong hoặc mặt sau" }),
        backHint: t("entitlement.slotOneSided", { fallback: "Không bắt buộc nếu dùng giấy xác nhận một mặt" }),
      }
  }
}

function evidenceHeading(code: string | undefined, t: (key: string, options?: { fallback: string }) => string): string {
  switch (code) {
    case "PRIORITY_STUDENT":
      return t("entitlement.evidenceStudent", { fallback: "Ảnh thẻ học sinh, sinh viên" })
    case "PRIORITY_IZ_WORKER":
      return t("entitlement.evidenceWorker", { fallback: "Ảnh giấy xác nhận công nhân KCN" })
    case "FREE_DISABLED":
      return t("entitlement.evidenceDisabled", { fallback: "Ảnh giấy xác nhận khuyết tật" })
    case "FREE_MERIT":
      return t("entitlement.evidenceMerit", { fallback: "Ảnh giấy chứng nhận người có công" })
    case "FREE_POOR":
      return t("entitlement.evidencePoor", { fallback: "Ảnh giấy chứng nhận / sổ hộ nghèo" })
    default:
      return t("entitlement.evidence", { fallback: "Ảnh minh chứng" })
  }
}

export function EntitlementApplyForm({
  verificationUnlocked = false,
  entitlementClassFilter,
  excludeEntitlementCodes,
  compactUi = false,
  onApplicationsChange,
  openUpdateRequestKey = 0,
  refreshKey = 0,
  onSubmitted,
  identitySeed,
  onHoldContinue,
  resumeDraft = null,
  onStepBack,
}: Props) {
  const { t } = useTranslation()
  const { message: toast, modal } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [types, setTypes] = useState<EntitlementTypeDto[]>([])
  const [history, setHistory] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  // Home / buy-ticket already ticked eKYC at the door (compactUi). Profile wizard still shows the box (UNI-97 Q81).
  const [consent, setConsent] = useState(compactUi)
  const [submitTermsAccepted, setSubmitTermsAccepted] = useState(false)
  const [ocrLoading, setOcrLoading] = useState(false)
  const [ocrProgress, setOcrProgress] = useState(0)
  const [evidenceList, setEvidenceList] = useState<UploadFile[]>([])
  const [evidenceBack, setEvidenceBack] = useState<UploadFile[]>([])
  const [updateOpen, setUpdateOpen] = useState(false)
  const [majorOptions, setMajorOptions] = useState<{ value: string }[]>(() =>
    majorSuggestions("").map((m) => ({ value: m })),
  )
  const [profile, setProfile] = useState<PassengerProfileDto | null>(null)
  const ocrKeyRef = useRef("")
  const progressTimerRef = useRef<ReturnType<typeof setInterval> | null>(null)
  const [ocrLockedFields, setOcrLockedFields] = useState<Set<string>>(() => new Set())

  const ocrProps = (name: keyof FormValues) => ocrLockedFieldProps(ocrLockedFields.has(name))

  const requiredRule = useCallback(
    (fallback: string) => [
      {
        required: true,
        whitespace: true,
        message: t("entitlement.fieldRequired", { fallback }),
      },
    ],
    [t],
  )

  const showError = useCallback(
    (content: string) => {
      modal.error({
        title: t("entitlement.errorTitle", { fallback: "Không thể nộp minh chứng" }),
        content,
        centered: true,
        okText: t("common.close", { fallback: "Đóng" }),
      })
    },
    [modal, t],
  )

  const scopedHistory = useMemo(() => {
    if (!entitlementClassFilter) return history
    return history.filter((row) => row.entitlementClass === entitlementClassFilter)
  }, [history, entitlementClassFilter])

  const pendingRow = useMemo(
    () => scopedHistory.find((row) => row.approvalStatus === "PENDING") ?? null,
    [scopedHistory],
  )
  const approvedRow = useMemo(
    () => scopedHistory.find((row) => row.approvalStatus === "APPROVED") ?? null,
    [scopedHistory],
  )
  const rejectedNotice = useMemo(() => {
    const rejected = scopedHistory.filter((row) => row.approvalStatus === "REJECTED")
    return rejected.find((row) => {
      const replaced = scopedHistory.some(
        (other) =>
          other.passengerEntitlementId !== row.passengerEntitlementId &&
          other.entitlementCode === row.entitlementCode &&
          (other.approvalStatus === "PENDING" || other.approvalStatus === "APPROVED"),
      )
      return !replaced
    }) ?? null
  }, [scopedHistory])
  const showForm = verificationUnlocked && !pendingRow && (!approvedRow || updateOpen)

  useEffect(() => {
    onApplicationsChange?.(history)
  }, [history, onApplicationsChange])

  useEffect(() => {
    if (openUpdateRequestKey > 0) {
      setUpdateOpen(true)
    }
  }, [openUpdateRequestKey])

  const entitlementCode = Form.useWatch("entitlementCode", form)
  /** Chỉ ẩn ngày sinh — đã có trên CCCD đã duyệt; các trường minh chứng vẫn hiển thị đầy đủ. */
  const hideDobFromCccd =
    verificationUnlocked && (hasText(profile?.dateOfBirth) || hasText(identitySeed?.dateOfBirth))
  const phoneOnFile = Boolean(profile?.phoneMasked?.trim())
  const isStudent = entitlementCode === "PRIORITY_STUDENT"
  const isPoor = entitlementCode === "FREE_POOR"
  const isDisabled = entitlementCode === "FREE_DISABLED"
  const isMerit = entitlementCode === "FREE_MERIT"
  const isWorker = entitlementCode === "PRIORITY_IZ_WORKER"
  const formLocked = loading || saving || ocrLoading

  useEffect(() => {
    if (!verificationUnlocked) return
    let cancelled = false
    void getMyProfile()
      .then((loaded) => {
        if (cancelled) return
        setProfile(loaded)
        form.setFieldsValue({
          fullName: loaded.fullName,
          dateOfBirth: loaded.dateOfBirth || identitySeed?.dateOfBirth,
          phoneNumber: loaded.phoneMasked ? PHONE_SENTINEL_WHEN_MASKED : undefined,
        })
      })
      .catch(() => {
        if (!cancelled) setProfile(null)
      })
    return () => {
      cancelled = true
    }
  }, [form, verificationUnlocked, identitySeed?.dateOfBirth])

  useEffect(() => {
    if (!resumeDraft) return
    let cancelled = false
    form.setFieldsValue({
      entitlementCode: resumeDraft.entitlementCode,
      fullName: resumeDraft.fullName,
      dateOfBirth: resumeDraft.dateOfBirth,
      phoneNumber: resumeDraft.phoneNumber,
      issuerName: resumeDraft.issuerName,
      issuingAuthority: resumeDraft.issuerName,
      companyOrZoneName: resumeDraft.issuerName,
      issuerReference: resumeDraft.issuerReference,
      certificateNumber: resumeDraft.issuerReference,
      employeeCode: resumeDraft.issuerReference,
      courseOrExpiry: resumeDraft.documentExpiry,
      effectiveYear: resumeDraft.documentExpiry,
      confirmationValidTo: resumeDraft.documentExpiry,
    })
    void (async () => {
      const [front, back] = await Promise.all([
        previewFromFile(resumeDraft.photoEvidence),
        resumeDraft.photoExtra ? previewFromFile(resumeDraft.photoExtra) : Promise.resolve([]),
      ])
      if (cancelled) {
        revokePreviews(front)
        revokePreviews(back)
        return
      }
      setEvidenceList(front)
      setEvidenceBack(back)
    })()
    return () => {
      cancelled = true
    }
  }, [form, resumeDraft])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const [catalog, mine] = await Promise.all([listEntitlementTypes(), listMyEntitlements()])
        if (!cancelled) {
          let filtered = catalog
          if (entitlementClassFilter) {
            filtered = filtered.filter((row) => row.entitlementClass === entitlementClassFilter)
          }
          if (excludeEntitlementCodes?.size) {
            filtered = filtered.filter((row) => !excludeEntitlementCodes.has(row.entitlementCode))
          }
          setTypes(filtered)
          setHistory(mine)
        }
      } catch (err) {
        if (!cancelled) {
          showError(
            err instanceof ApiError
              ? err.message
              : t("entitlement.loadError", { fallback: "Không tải được danh mục miễn giảm." }),
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
      if (progressTimerRef.current) clearInterval(progressTimerRef.current)
      revokePreviews(evidenceList)
    }
    // Only on unmount / dependency showError+t — lists cleaned in their own setters.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [entitlementClassFilter, excludeEntitlementCodes, showError, t])

  // Live refresh after FMC approve/reject (parent bumps refreshKey from notification SSE).
  useEffect(() => {
    if (refreshKey <= 0) return
    let cancelled = false
    ;(async () => {
      try {
        const mine = await listMyEntitlements()
        if (!cancelled) setHistory(mine)
      } catch {
        // Keep current rows if the live reload fails.
      }
    })()
    return () => {
      cancelled = true
    }
  }, [refreshKey])

  const runOcr = useCallback(
    async (code: string, primary: File, extra?: File) => {
      const key = `${code}:${primary.name}:${primary.size}:${primary.lastModified}:${extra?.name ?? ""}:${extra?.size ?? ""}:${extra?.lastModified ?? ""}`
      if (key === ocrKeyRef.current) return
      ocrKeyRef.current = key
      setOcrLoading(true)
      setOcrProgress(8)
      if (progressTimerRef.current) clearInterval(progressTimerRef.current)
      progressTimerRef.current = setInterval(() => {
        setOcrProgress((p) => (p >= 90 ? p : p + 7))
      }, 400)
      try {
        const data = await ocrEntitlementEvidence({
          entitlementCode: code,
          photoEvidence: primary,
          photoExtra: extra,
        })
        const patch: Partial<FormValues> = {
          fullName: data.fullName ?? undefined,
          ...(hideDobFromCccd ? {} : { dateOfBirth: toHtmlDate(data.dateOfBirth) }),
          issuerName: data.issuerName ?? data.issuingAuthority ?? data.companyOrZoneName ?? undefined,
          issuerReference: data.issuerReference ?? data.certificateNumber ?? data.employeeCode ?? undefined,
          facultyOrMajor: data.facultyOrMajor ?? undefined,
          courseOrExpiry: data.courseOrExpiry ?? undefined,
          householdAddress: data.householdAddress ?? undefined,
          certificateNumber: data.certificateNumber ?? undefined,
          issuingAuthority: data.issuingAuthority ?? undefined,
          effectiveYear: data.effectiveYear ?? undefined,
          disabilityLevel: data.disabilityLevel ?? undefined,
          meritCategory: data.meritCategory ?? undefined,
          companyOrZoneName: data.companyOrZoneName ?? undefined,
          employeeCode: data.employeeCode ?? undefined,
          confirmationValidTo: data.confirmationValidTo ?? undefined,
        }
        form.setFieldsValue(patch)
        setOcrLockedFields(
          collectOcrLockedKeys(patch as Record<string, string | undefined | null>, Object.keys(patch)),
        )
        setOcrProgress(100)
        toast.success(
          t("entitlement.ocrSuccess", {
            fallback: "Đã đọc minh chứng — ô màu bạc đã khóa. Sai thì tải lại ảnh minh chứng.",
          }),
        )
      } catch (err) {
        // Keep ocrKeyRef so the same file is not auto-retried (avoids infinite OCR loop).
        const fromApi = err instanceof ApiError ? err.message.trim() : ""
        showError(
          fromApi ||
            t("entitlement.ocrTimeoutOrNetwork", {
              fallback:
                "Đọc minh chứng bị gián đoạn (mạng / Gemini chậm). Giữ nguyên ảnh và thử lại sau vài giây.",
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
    [form, hideDobFromCccd, showError, t, toast],
  )

  // Fire OCR only when the proof file / type changes — never when ocrLoading flips
  // (that + clearing the key on error caused an infinite retry loop).
  useEffect(() => {
    if (!showForm || !entitlementCode) return
    const primary = evidenceList[0]?.originFileObj as File | undefined
    if (!primary || isPdfFile(primary)) return
    void runOcr(entitlementCode, primary)
  }, [evidenceList, entitlementCode, showForm, runOcr])

  const onFinish = async (values: FormValues) => {
    const photoEvidence = evidenceList[0]?.originFileObj as File | undefined
    const photoExtra = evidenceBack[0]?.originFileObj as File | undefined
    if (!photoEvidence || !isProofFile(photoEvidence)) {
      showError(
        t("entitlement.fileRequired", {
          fallback: "Cần tệp mặt trước (JPG, PNG, WEBP hoặc PDF, tối đa 5 MB).",
        }),
      )
      return
    }
    if (photoExtra && !isProofFile(photoExtra)) {
      showError(t("entitlement.proofFileInvalid", { fallback: "Mỗi tệp tối đa 5 MB. Chỉ nhận JPG, PNG, WEBP hoặc PDF." }))
      return
    }
    let issuerName = values.issuerName?.trim()
    if (isPoor || isDisabled || isMerit) issuerName = values.issuingAuthority?.trim() || issuerName
    if (isWorker) issuerName = values.companyOrZoneName?.trim() || issuerName

    let issuerReference = values.issuerReference?.trim()
    if (isPoor) issuerReference = values.certificateNumber?.trim() || issuerReference
    if (isDisabled || isMerit) issuerReference = values.certificateNumber?.trim() || issuerReference
    if (isWorker) issuerReference = values.employeeCode?.trim() || issuerReference

    let documentExpiry: string | undefined
    if (isStudent) documentExpiry = values.courseOrExpiry?.trim() || undefined
    if (isPoor) documentExpiry = values.effectiveYear?.trim() || undefined
    if (isWorker) documentExpiry = values.confirmationValidTo?.trim() || undefined

    if (!issuerName || !issuerReference) {
      showError(
        t("entitlement.issuerRequired", {
          fallback: "Điền đủ nơi cấp và mã / số giấy tờ theo đối tượng.",
        }),
      )
      return
    }

    const phoneForSubmit = phoneOnFile
      ? PHONE_SENTINEL_WHEN_MASKED
      : normalizeVnPhone(values.phoneNumber ?? "")

    const payload: SubmitEntitlementInput = {
      entitlementCode: values.entitlementCode,
      fullName: values.fullName.trim(),
      dateOfBirth: values.dateOfBirth,
      phoneNumber: phoneForSubmit,
      issuerName,
      issuerReference,
      documentExpiry,
      photoEvidence,
      photoExtra,
      policyVersion: PRIVACY_POLICY_VERSION,
    }
    if (onHoldContinue) {
      onHoldContinue(payload)
      return
    }

    setSaving(true)
    try {
      const created = await submitEntitlementApplication(payload)
      setHistory((prev) => [created, ...prev.filter((r) => r.passengerEntitlementId !== created.passengerEntitlementId)])
      setUpdateOpen(false)
      onSubmitted?.(created)
      toast.success(
        t("entitlement.submitSuccess", {
          fallback: "Đã nộp hồ sơ. Trạng thái chờ duyệt.",
        }),
      )
    } catch (err) {
      showError(
        err instanceof ApiError
          ? err.message
          : t("entitlement.submitError", { fallback: "Không nộp được hồ sơ." }),
      )
    } finally {
      setSaving(false)
    }
  }

  const showCurrent = Boolean(verificationUnlocked && approvedRow && !updateOpen && !pendingRow)
  const hasVisibleContent = !verificationUnlocked || Boolean(pendingRow) || showForm || showCurrent

  if (!hasVisibleContent) return null

  const slots = proofSlots(entitlementCode, t)

  const formBody = (
    <>
      {!verificationUnlocked && !compactUi ? (
        <Alert
          type="warning"
          showIcon
          message={t("entitlement.lockedTitle", {
            fallback: "Cần xác thực danh tính trước",
          })}
          description={t("entitlement.lockedHint", {
            fallback: "Hoàn tất xác thực CCCD (phần phía trên) và chờ duyệt rồi mới nộp miễn giảm.",
          })}
        />
      ) : null}

      {verificationUnlocked && rejectedNotice && !pendingRow ? (
        <Alert
          type="error"
          showIcon
          message={t("entitlement.rejectedNotice", {
            subject: entitlementDisplayName(rejectedNotice.entitlementCode, t),
            fallback: "Hồ sơ {{subject}} bị từ chối",
          })}
          description={
            rejectedNotice.rejectReason
              ? t("entitlement.rejectedReason", {
                  reason: rejectedNotice.rejectReason,
                  fallback: "Lý do: {{reason}}. Kiểm tra lại giấy tờ rồi nộp hồ sơ mới.",
                })
              : t("entitlement.rejectedResubmit", {
                  fallback: "Nhân viên từ chối hồ sơ. Kiểm tra lại giấy tờ rồi nộp hồ sơ mới.",
                })
          }
        />
      ) : null}

      {verificationUnlocked && pendingRow && !compactUi ? (
        <Alert
          type="info"
          showIcon
          message={
            <span className="inline-flex flex-wrap items-center gap-2">
              {t("entitlement.pendingLockTitle", { fallback: "Đang chờ duyệt hồ sơ" })}
              <ReviewStatusTag status="PENDING" />
            </span>
          }
          description={
            <div className="space-y-2">
              <div>
                {t("entitlement.pendingLockHint", {
                  code: entitlementDisplayName(pendingRow.entitlementCode, t),
                  fallback:
                    "Đối tượng: {{code}}. Biểu mẫu đã khóa, chưa nộp thêm được cho đến khi hồ sơ được duyệt hoặc từ chối.",
                })}
              </div>
            </div>
          }
        />
      ) : null}

      {showCurrent && approvedRow ? (
        <div className="mx-auto flex w-full max-w-3xl flex-col gap-4">
          <Alert
            type="success"
            showIcon
            message={t("entitlement.upgrade.current", {
              subject: entitlementDisplayName(approvedRow.entitlementCode, t),
              fallback: "Đang dùng: {{subject}}",
            })}
            description={
              approvedRow.entitlementClass === "PRIORITY"
                ? t("entitlement.upgrade.currentHint", {
                    fallback: "Vé tháng đang giảm giá vẫn dùng được. Có thể nộp thêm hồ sơ miễn vé.",
                  })
                : t("entitlement.upgrade.freeHint", {
                    fallback: "Bạn đã được miễn vé. Không cần nộp thêm để đi xe.",
                  })
            }
          />
          {approvedRow.entitlementClass === "PRIORITY" ? (
            <Button type="primary" className="h-12 rounded-full font-semibold" onClick={() => setUpdateOpen(true)}>
              {t("entitlement.upgrade.action", { fallback: "Nộp hồ sơ miễn vé" })}
            </Button>
          ) : null}
        </div>
      ) : null}

      {showForm ? (
        <Spin
          spinning={ocrLoading}
          tip={
            <div className="flex w-56 flex-col gap-2 text-left">
              <span>{t("entitlement.ocrRunning", { fallback: "Đang đọc thông tin trên minh chứng…" })}</span>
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
            className="mx-auto w-full max-w-3xl"
          >
            {hideDobFromCccd && !compactUi ? (
              <Alert
                type="info"
                showIcon
                className="mb-4"
                message={t("entitlement.dobFromCccdTitle", {
                  fallback: "Ngày sinh lấy từ CCCD đã duyệt",
                })}
                description={t("entitlement.dobFromCccdHint", {
                  fallback: "Không cần nhập lại ngày sinh. Kiểm tra các trường đọc từ ảnh minh chứng rồi nộp.",
                })}
              />
            ) : null}

            <Form.Item
              name="entitlementCode"
              label={t("entitlement.type", { fallback: "Đối tượng" })}
              rules={[{ required: true, message: t("entitlement.typeRequired", { fallback: "Chọn đối tượng" }) }]}
            >
              <Select
                placeholder={t("entitlement.typePlaceholder", { fallback: "Chọn đối tượng" })}
                options={types
                  .filter((row) => !approvedRow || row.entitlementCode !== approvedRow.entitlementCode)
                  .map((row) => ({
                  value: row.entitlementCode,
                  label: t(`entitlement.code.${row.entitlementCode}`, {
                    fallback: row.entitlementName,
                  }),
                }))}
                onChange={(code: string) => {
                  const next = types.find((row) => row.entitlementCode === code)
                  if (approvedRow?.entitlementClass === "PRIORITY" && next?.entitlementClass === "FREE") {
                    modal.confirm({
                      title: t("entitlement.upgrade.confirmTitle", { fallback: "Nộp hồ sơ miễn vé" }),
                      content: t("entitlement.upgrade.confirmBody", {
                        fallback: "Vé tháng đang có vẫn dùng được trong 1 đến 3 ngày chờ duyệt. Hồ sơ sinh viên không bị hủy.",
                      }),
                      okText: t("entitlement.upgrade.confirmOk", { fallback: "Tiếp tục nộp giấy tờ" }),
                      cancelText: t("common.cancel", { fallback: "Hủy" }),
                      centered: true,
                      onCancel: () => form.setFieldValue("entitlementCode", undefined),
                    })
                  }
                  ocrKeyRef.current = ""
                  setOcrLockedFields(new Set())
                  revokePreviews(evidenceList)
                  revokePreviews(evidenceBack)
                  setEvidenceList([])
                  setEvidenceBack([])
                  form.setFieldsValue({
                    issuerName: undefined,
                    issuerReference: undefined,
                    facultyOrMajor: undefined,
                    courseOrExpiry: undefined,
                    householdAddress: undefined,
                    certificateNumber: undefined,
                    issuingAuthority: undefined,
                    effectiveYear: undefined,
                    disabilityLevel: undefined,
                    meritCategory: undefined,
                    companyOrZoneName: undefined,
                    employeeCode: undefined,
                    confirmationValidTo: undefined,
                  })
                }}
              />
            </Form.Item>

            {entitlementCode && history.some(
              (row) =>
                row.approvalStatus !== "REJECTED" &&
                (row.evidenceFiles ?? []).some((file) => file.documentType === "FACE_PHOTO"),
            ) ? (
              <p className="mb-4 text-sm text-text-muted">
                {t("entitlement.upgrade.faceKept", {
                  fallback: "Ảnh khuôn mặt đã có ở hồ sơ trước, không cần nộp lại.",
                })}
              </p>
            ) : null}

            {entitlementCode ? (
              <section className="mb-4 w-full rounded-2xl border border-border bg-surface p-4 shadow-card sm:p-6">
                <h3 className="m-0 mb-4 flex items-center justify-center gap-2 text-base font-bold text-text">
                  <CameraOutlined className="text-primary" aria-hidden />
                  {evidenceHeading(entitlementCode, t)}
                </h3>
                <div className="mx-auto grid w-full grid-cols-1 gap-5 md:grid-cols-2">
                  <CccdPhotoCard
                    step={1}
                    side="front"
                    allowPdf
                    required
                    showPickText={false}
                    label={slots.frontLabel}
                    hint={slots.frontHint}
                    fileList={evidenceList}
                    disabled={formLocked}
                    onChange={(next) => {
                      ocrKeyRef.current = ""
                      setOcrLockedFields(new Set())
                      setEvidenceList(next)
                    }}
                  />
                  <CccdPhotoCard
                    step={2}
                    side="back"
                    allowPdf
                    label={slots.backLabel}
                    hint={slots.backHint}
                    fileList={evidenceBack}
                    disabled={formLocked}
                    onChange={(next) => setEvidenceBack(next)}
                  />
                </div>
                <ul className="m-0 mt-5 grid list-none grid-cols-1 gap-2 p-0 sm:grid-cols-3">
                  {[
                    {
                      icon: <BulbOutlined aria-hidden />,
                      text: t("identity.flow.tipLight", { fallback: "Đủ sáng, không bị lóa" }),
                    },
                    {
                      icon: <ScanOutlined aria-hidden />,
                      text: t("identity.flow.tipCorners", { fallback: "Thấy rõ bốn góc thẻ" }),
                    },
                    {
                      icon: <CheckCircleOutlined aria-hidden />,
                      text: t("entitlement.flow.tipValid", { fallback: "Giấy tờ còn hạn sử dụng" }),
                    },
                  ].map((tip) => (
                    <li
                      key={tip.text}
                      className="flex items-center gap-2 rounded-xl bg-primary-soft px-3 py-2 text-xs font-semibold text-text"
                    >
                      <span className="text-base text-primary">{tip.icon}</span>
                      {tip.text}
                    </li>
                  ))}
                </ul>
              </section>
            ) : null}

            <Form.Item
              name="fullName"
              label={t("entitlement.fullName", { fallback: "Họ và tên" })}
              rules={requiredRule("Nhập họ và tên.")}
            >
              <Input maxLength={150} {...ocrProps("fullName")} />
            </Form.Item>
            {hideDobFromCccd ? (
              <Form.Item name="dateOfBirth" hidden rules={requiredRule("Chọn ngày sinh.")}>
                <Input type="date" />
              </Form.Item>
            ) : (
              <Form.Item
                name="dateOfBirth"
                label={t("entitlement.dateOfBirth", { fallback: "Ngày sinh" })}
                rules={requiredRule("Chọn ngày sinh.")}
                extra={t("entitlement.dobHint", {
                  fallback: "Dùng để cấp miễn giảm theo tuổi (≥60, dưới 6). Định dạng yyyy-MM-dd.",
                })}
              >
                <Input type="date" {...ocrProps("dateOfBirth")} />
              </Form.Item>
            )}

            {phoneOnFile ? (
              <>
                <Alert
                  type="info"
                  showIcon
                  className="mb-2"
                  message={t("entitlement.phoneOnFile", {
                    phone: profile?.phoneMasked ?? "",
                    fallback: "Liên hệ: {{phone}} (đã lưu trong tài khoản).",
                  })}
                />
                <Form.Item name="phoneNumber" hidden initialValue={PHONE_SENTINEL_WHEN_MASKED}>
                  <Input />
                </Form.Item>
              </>
            ) : (
              <Form.Item
                name="phoneNumber"
                label={t("entitlement.phone", { fallback: "Số điện thoại liên hệ" })}
                rules={[
                  {
                    required: true,
                    whitespace: true,
                    message: t("entitlement.phoneRequired", { fallback: "Nhập số điện thoại." }),
                  },
                  {
                    validator: (_, value) => {
                      const normalized = normalizeVnPhone(String(value ?? ""))
                      if (!normalized) return Promise.resolve()
                      if (!VN_PHONE_RE.test(normalized)) {
                        return Promise.reject(
                          new Error(
                            t("entitlement.phoneInvalid", {
                              fallback:
                                "Số điện thoại Việt Nam không hợp lệ (vd: 0912345678 hoặc +84912345678).",
                            }),
                          ),
                        )
                      }
                      return Promise.resolve()
                    },
                  },
                ]}
                extra={t("entitlement.phoneHint", {
                  fallback: "10 số bắt đầu bằng 0, hoặc +84…",
                })}
              >
                <Input maxLength={16} inputMode="tel" placeholder="0912345678" />
              </Form.Item>
            )}

            {isStudent ? (
              <>
                <Form.Item
                  name="issuerName"
                  label={t("entitlement.schoolName", { fallback: "Tên trường" })}
                  rules={requiredRule("Nhập tên trường.")}
                >
                  <Input maxLength={200} {...ocrProps("issuerName")} />
                </Form.Item>
                <Form.Item
                  name="issuerReference"
                  label={t("entitlement.studentId", { fallback: "Mã sinh viên" })}
                  rules={requiredRule("Nhập mã sinh viên.")}
                >
                  <Input maxLength={60} {...ocrProps("issuerReference")} />
                </Form.Item>
                <Form.Item
                  name="facultyOrMajor"
                  label={t("entitlement.facultyOrMajor", { fallback: "Khoa / ngành" })}
                  rules={requiredRule("Nhập khoa / ngành.")}
                  extra={t("entitlement.majorHint", {
                    fallback: "Gõ để tìm ngành gợi ý, hoặc nhập tay nếu không có trong danh sách.",
                  })}
                >
                  {ocrLockedFields.has("facultyOrMajor") ? (
                    <Input maxLength={150} {...ocrProps("facultyOrMajor")} />
                  ) : (
                    <AutoComplete
                      options={majorOptions}
                      onSearch={(text) =>
                        setMajorOptions(majorSuggestions(text).map((m) => ({ value: m })))
                      }
                      onFocus={() =>
                        setMajorOptions(majorSuggestions("").map((m) => ({ value: m })))
                      }
                      filterOption={false}
                      allowClear
                      maxLength={150}
                    >
                      <Input
                        maxLength={150}
                        placeholder={t("entitlement.majorPlaceholder", {
                          fallback: "VD: Công nghệ thông tin",
                        })}
                      />
                    </AutoComplete>
                  )}
                </Form.Item>
                <Form.Item
                  name="courseOrExpiry"
                  label={t("entitlement.documentExpiry", { fallback: "Hạn giấy tờ" })}
                  rules={requiredRule("Nhập hạn giấy tờ.")}
                  extra={t("entitlement.documentExpiryHint", {
                    fallback: "Hạn in trên thẻ / giấy (OCR). Khác hiệu lực miễn giảm UniPass.",
                  })}
                >
                  <Input maxLength={80} {...ocrProps("courseOrExpiry")} />
                </Form.Item>
              </>
            ) : null}

            {isPoor ? (
              <>
                <Form.Item
                  name="issuingAuthority"
                  label={t("entitlement.issuingAuthority", { fallback: "UBND cấp giấy" })}
                  rules={requiredRule("Nhập UBND cấp giấy.")}
                >
                  <Input maxLength={200} {...ocrProps("issuingAuthority")} />
                </Form.Item>
                <Form.Item
                  name="certificateNumber"
                  label={t("entitlement.certificateNumber", { fallback: "Số giấy / sổ" })}
                  rules={requiredRule("Nhập số giấy / sổ.")}
                >
                  <Input maxLength={60} {...ocrProps("certificateNumber")} />
                </Form.Item>
                <Form.Item
                  name="householdAddress"
                  label={t("entitlement.householdAddress", { fallback: "Địa chỉ hộ" })}
                  rules={requiredRule("Nhập địa chỉ hộ.")}
                >
                  <Input.TextArea rows={2} maxLength={300} {...ocrProps("householdAddress")} />
                </Form.Item>
                <Form.Item
                  name="effectiveYear"
                  label={t("entitlement.effectiveYear", { fallback: "Năm hiệu lực" })}
                  rules={requiredRule("Nhập năm hiệu lực.")}
                >
                  <Input maxLength={10} {...ocrProps("effectiveYear")} />
                </Form.Item>
              </>
            ) : null}

            {isDisabled ? (
              <>
                <Form.Item
                  name="issuingAuthority"
                  label={t("entitlement.issuingAuthority", { fallback: "Cơ quan cấp" })}
                  rules={requiredRule("Nhập cơ quan cấp.")}
                >
                  <Input maxLength={200} {...ocrProps("issuingAuthority")} />
                </Form.Item>
                <Form.Item
                  name="certificateNumber"
                  label={t("entitlement.certificateNumber", { fallback: "Số giấy" })}
                  rules={requiredRule("Nhập số giấy.")}
                >
                  <Input maxLength={60} {...ocrProps("certificateNumber")} />
                </Form.Item>
                <Form.Item
                  name="disabilityLevel"
                  label={t("entitlement.disabilityLevel", { fallback: "Mức độ khuyết tật" })}
                  rules={requiredRule("Nhập mức độ khuyết tật.")}
                >
                  <Input maxLength={80} {...ocrProps("disabilityLevel")} />
                </Form.Item>
              </>
            ) : null}

            {isMerit ? (
              <>
                <Form.Item
                  name="issuingAuthority"
                  label={t("entitlement.issuingAuthority", { fallback: "Cơ quan cấp" })}
                  rules={requiredRule("Nhập cơ quan cấp.")}
                >
                  <Input maxLength={200} {...ocrProps("issuingAuthority")} />
                </Form.Item>
                <Form.Item
                  name="certificateNumber"
                  label={t("entitlement.certificateNumber", { fallback: "Số giấy" })}
                  rules={requiredRule("Nhập số giấy.")}
                >
                  <Input maxLength={60} {...ocrProps("certificateNumber")} />
                </Form.Item>
                <Form.Item
                  name="meritCategory"
                  label={t("entitlement.meritCategory", { fallback: "Loại đối tượng" })}
                  rules={requiredRule("Nhập loại đối tượng.")}
                >
                  <Input maxLength={120} {...ocrProps("meritCategory")} />
                </Form.Item>
              </>
            ) : null}

            {isWorker ? (
              <>
                <Form.Item
                  name="companyOrZoneName"
                  label={t("entitlement.companyOrZoneName", { fallback: "Doanh nghiệp / KCN" })}
                  rules={requiredRule("Nhập doanh nghiệp / KCN.")}
                >
                  <Input maxLength={200} {...ocrProps("companyOrZoneName")} />
                </Form.Item>
                <Form.Item
                  name="employeeCode"
                  label={t("entitlement.employeeCode", { fallback: "Mã nhân viên" })}
                  rules={requiredRule("Nhập mã nhân viên.")}
                >
                  <Input maxLength={60} {...ocrProps("employeeCode")} />
                </Form.Item>
                <Form.Item
                  name="confirmationValidTo"
                  label={t("entitlement.confirmationValidTo", { fallback: "Hạn xác nhận" })}
                  rules={requiredRule("Nhập hạn xác nhận.")}
                >
                  <Input maxLength={40} {...ocrProps("confirmationValidTo")} />
                </Form.Item>
              </>
            ) : null}

            {compactUi ? null : (
              <div className="mb-3">
                <PrivacyConsent checked={consent} onChange={setConsent} disabled={saving} />
              </div>
            )}
            {approvedRow || onHoldContinue ? null : (
              <div className="mb-3 rounded-xl border border-border bg-surface-muted p-3">
                <Checkbox
                  checked={submitTermsAccepted}
                  disabled={saving}
                  onChange={(event) => setSubmitTermsAccepted(event.target.checked)}
                >
                  <span className="text-sm text-text">
                    {t("entitlement.submitTermsConsent", {
                      fallback:
                        "Tôi đã đọc và đồng ý: Sau khi nộp, bạn không tự hủy được hồ sơ. Bạn cần chờ nhân viên duyệt xong (tối đa 03 ngày làm việc) mới nộp được hồ sơ khác. Hãy kiểm tra kỹ thông tin và giấy tờ trước khi nộp.",
                    })}
                  </span>
                </Checkbox>
              </div>
            )}
            <div className="flex flex-wrap gap-2">
              {onStepBack ? (
                <Button type="default" htmlType="button" disabled={saving} onClick={onStepBack}>
                  {t("common.back", { fallback: "Quay lại" })}
                </Button>
              ) : null}
              <Button
                type="primary"
                htmlType="submit"
                loading={saving}
                disabled={ocrLoading || !consent || (!approvedRow && !onHoldContinue && !submitTermsAccepted)}
              >
                {approvedRow
                  ? t("entitlement.submitUpdate", { fallback: "Gửi cập nhật" })
                  : onHoldContinue
                    ? t("ticket.purchase.continue", { fallback: "Tiếp tục" })
                    : t("entitlement.submit", { fallback: "Nộp hồ sơ" })}
              </Button>
              {approvedRow && updateOpen ? (
                <Button
                  type="default"
                  onClick={() => {
                    setUpdateOpen(false)
                    form.resetFields()
                    revokePreviews(evidenceList)
                    revokePreviews(evidenceBack)
                    setEvidenceList([])
                    setEvidenceBack([])
                    ocrKeyRef.current = ""
                  }}
                >
                  {t("common.cancel", { fallback: "Hủy" })}
                </Button>
              ) : null}
            </div>
          </Form>
        </Spin>
      ) : null}
    </>
  )

  if (compactUi) {
    return <div className="w-full space-y-4">{formBody}</div>
  }

  return (
    <Card className="rounded-lg border-border bg-surface w-full">
      <div className="space-y-4">{formBody}</div>
    </Card>
  )
}
