"use client"

import { useCallback, useEffect, useMemo, useRef, useState } from "react"
import { Alert, App, AutoComplete, Button, Card, Form, Input, Progress, Select, Spin, Upload } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import { DeleteOutlined, InboxOutlined, ReloadOutlined } from "@ant-design/icons"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { compressImageForUpload } from "../../../lib/images/compressImage"
import {
  listEntitlementTypes,
  listMyEntitlements,
  ocrEntitlementEvidence,
  submitEntitlementApplication,
} from "../../../services/entitlementService"
import { getMyProfile } from "../../../services/passengerProfileService"
import type { EntitlementApplicationDto, EntitlementTypeDto } from "../../../types/entitlement"
import type { PassengerProfileDto } from "../../../types/passengerProfile"
import { majorSuggestions } from "../data/vnMajors"
import { PRIVACY_POLICY_VERSION } from "../../../lib/policy/privacyPolicy"
import { PhotoPrivacyNote, PrivacyConsent } from "../../consent/components/PrivacyConsent"
import { isCccdPhotoFile, isPhotoWithinLimit } from "../../identity/lib/photoPreview"

const IMAGE_ACCEPT = "image/jpeg,image/jpg,image/png,image/webp,.jpg,.jpeg,.png,.webp"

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
  /** Notifies parent (e.g. profile progress) when the passenger's entitlement list changes. */
  onApplicationsChange?: (rows: EntitlementApplicationDto[]) => void
  /** Parent opens the update form (after confirm modal); bumps to re-open. */
  openUpdateRequestKey?: number
  /** Bump to reload my entitlement history (e.g. after FMC approve via live notification). */
  refreshKey?: number
  /** Purchase flow: called once after a successful submit (parent routes to face photos when required). */
  onSubmitted?: (created: EntitlementApplicationDto) => void
}

async function withPreview(files: UploadFile[]): Promise<UploadFile[]> {
  const file = files.slice(-1)[0]
  if (!file?.originFileObj) return files.slice(-1)
  const compressed = await compressImageForUpload(file.originFileObj as File)
  const url = URL.createObjectURL(compressed)
  return [
    {
      ...file,
      name: compressed.name,
      type: compressed.type,
      size: compressed.size,
      originFileObj: compressed as UploadFile["originFileObj"],
      preview: url,
      thumbUrl: url,
    },
  ]
}

function revokePreviews(files: UploadFile[]) {
  for (const file of files) {
    const url = typeof file.preview === "string" ? file.preview : file.thumbUrl
    if (typeof url === "string" && url.startsWith("blob:")) {
      URL.revokeObjectURL(url)
    }
  }
}

function evidenceLabelKey(code: string | undefined): { key: string; fallback: string } {
  switch (code) {
    case "PRIORITY_STUDENT":
      return { key: "entitlement.evidenceStudent", fallback: "Ảnh thẻ sinh viên" }
    case "FREE_POOR":
      return { key: "entitlement.evidencePoor", fallback: "Ảnh giấy chứng nhận / sổ hộ nghèo" }
    case "FREE_DISABLED":
      return { key: "entitlement.evidenceDisabled", fallback: "Ảnh giấy xác nhận khuyết tật" }
    case "FREE_MERIT":
      return { key: "entitlement.evidenceMerit", fallback: "Ảnh giấy chứng nhận người có công" }
    case "PRIORITY_IZ_WORKER":
      return { key: "entitlement.evidenceWorker", fallback: "Ảnh giấy xác nhận công nhân KCN" }
    default:
      return { key: "entitlement.evidence", fallback: "Ảnh minh chứng" }
  }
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

type EvidencePhotoFieldProps = {
  label: string
  hint: string
  fileList: UploadFile[]
  disabled?: boolean
  required?: boolean
  onChange: (next: UploadFile[]) => void
  replaceLabel: string
  removeLabel: string
}

function EvidencePhotoField({
  label,
  hint,
  fileList,
  disabled,
  required,
  onChange,
  replaceLabel,
  removeLabel,
}: EvidencePhotoFieldProps) {
  const preview = fileList[0]?.preview || fileList[0]?.thumbUrl
  const fileName = fileList[0]?.name

  return (
    <Form.Item label={label} required={required} extra={!preview ? hint : undefined}>
      {preview ? (
        <div className="space-y-2">
          <div className="overflow-hidden rounded-md border border-border bg-surface-muted">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src={preview}
              alt={fileName || label}
              className="max-h-56 w-full object-contain bg-white"
            />
          </div>
          <div className="flex flex-wrap items-center gap-2 text-sm text-text-muted">
            <span className="truncate max-w-[220px]">{fileName}</span>
            <Upload
              accept={IMAGE_ACCEPT}
              maxCount={1}
              showUploadList={false}
              beforeUpload={() => false}
              disabled={disabled}
              onChange={({ fileList: next }) => {
                revokePreviews(fileList)
                void withPreview(next).then(onChange)
              }}
            >
              <Button size="small" icon={<ReloadOutlined />} disabled={disabled}>
                {replaceLabel}
              </Button>
            </Upload>
            <Button
              size="small"
              danger
              icon={<DeleteOutlined />}
              disabled={disabled}
              onClick={() => {
                revokePreviews(fileList)
                onChange([])
              }}
            >
              {removeLabel}
            </Button>
          </div>
        </div>
      ) : (
        <Upload.Dragger
          accept={IMAGE_ACCEPT}
          maxCount={1}
          fileList={fileList}
          showUploadList={false}
          beforeUpload={() => false}
          disabled={disabled}
          onChange={({ fileList: next }) => {
            void withPreview(next).then(onChange)
          }}
        >
          <p className="ant-upload-drag-icon">
            <InboxOutlined />
          </p>
          <p className="ant-upload-text">{hint}</p>
        </Upload.Dragger>
      )}
    </Form.Item>
  )
}

export function EntitlementApplyForm({
  verificationUnlocked = false,
  onApplicationsChange,
  openUpdateRequestKey = 0,
  refreshKey = 0,
  onSubmitted,
}: Props) {
  const { t } = useTranslation()
  const { message: toast, modal } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [types, setTypes] = useState<EntitlementTypeDto[]>([])
  const [history, setHistory] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  // The privacy-policy box starts unticked and must be ticked to send (UNI-97 Q81).
  const [consent, setConsent] = useState(false)
  const [ocrLoading, setOcrLoading] = useState(false)
  const [ocrProgress, setOcrProgress] = useState(0)
  const [evidenceList, setEvidenceList] = useState<UploadFile[]>([])
  const [updateOpen, setUpdateOpen] = useState(false)
  const [majorOptions, setMajorOptions] = useState<{ value: string }[]>(() =>
    majorSuggestions("").map((m) => ({ value: m })),
  )
  const [profile, setProfile] = useState<PassengerProfileDto | null>(null)
  const ocrKeyRef = useRef("")
  const progressTimerRef = useRef<ReturnType<typeof setInterval> | null>(null)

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

  const pendingRow = useMemo(
    () => history.find((row) => row.approvalStatus === "PENDING") ?? null,
    [history],
  )
  const approvedRow = useMemo(
    () => history.find((row) => row.approvalStatus === "APPROVED") ?? null,
    [history],
  )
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
    verificationUnlocked && profile != null && hasText(profile.dateOfBirth)
  const phoneOnFile = Boolean(profile?.phoneMasked?.trim())
  const isStudent = entitlementCode === "PRIORITY_STUDENT"
  const isPoor = entitlementCode === "FREE_POOR"
  const isDisabled = entitlementCode === "FREE_DISABLED"
  const isMerit = entitlementCode === "FREE_MERIT"
  const isWorker = entitlementCode === "PRIORITY_IZ_WORKER"
  const evidenceMeta = evidenceLabelKey(entitlementCode)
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
          dateOfBirth: loaded.dateOfBirth ?? undefined,
          phoneNumber: loaded.phoneMasked ? PHONE_SENTINEL_WHEN_MASKED : undefined,
        })
      })
      .catch(() => {
        if (!cancelled) setProfile(null)
      })
    return () => {
      cancelled = true
    }
  }, [form, verificationUnlocked])

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const [catalog, mine] = await Promise.all([listEntitlementTypes(), listMyEntitlements()])
        if (!cancelled) {
          setTypes(catalog)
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
  }, [showError, t])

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
        form.setFieldsValue({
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
        })
        setOcrProgress(100)
        toast.success(
          t("entitlement.ocrSuccess", {
            fallback: "Đã đọc minh chứng. Bạn kiểm tra, sửa nếu cần rồi nộp hồ sơ.",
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
    if (!primary) return
    void runOcr(entitlementCode, primary)
  }, [evidenceList, entitlementCode, showForm, runOcr])

  const onFinish = async (values: FormValues) => {
    const photoEvidence = evidenceList[0]?.originFileObj
    if (!photoEvidence) {
      showError(
        t("entitlement.fileRequired", {
          fallback: "Cần chọn ảnh minh chứng (JPG, PNG hoặc WEBP, tối đa 5 MB).",
        }),
      )
      return
    }
    if (!isCccdPhotoFile(photoEvidence as File) || !isPhotoWithinLimit(photoEvidence as File)) {
      showError(t("privacy.photoTooBig", { fallback: "Ảnh lớn hơn 5 MB. Hãy chọn ảnh nhỏ hơn." }))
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

    setSaving(true)
    try {
      const created = await submitEntitlementApplication({
        entitlementCode: values.entitlementCode,
        fullName: values.fullName.trim(),
        dateOfBirth: values.dateOfBirth,
        phoneNumber: phoneForSubmit,
        issuerName,
        issuerReference,
        documentExpiry,
        photoEvidence: photoEvidence as File,
        policyVersion: PRIVACY_POLICY_VERSION,
      })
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

  const hasVisibleContent = !verificationUnlocked || Boolean(pendingRow) || showForm

  if (!hasVisibleContent) return null

  const replaceLabel = t("entitlement.replacePhoto", { fallback: "Đổi ảnh" })
  const removeLabel = t("common.delete", { fallback: "Xóa" })
  const evidenceHint = isPoor
    ? t("entitlement.evidencePoorSingleHint", {
        fallback: "Chỉ cần 1 ảnh (giấy chứng nhận hoặc sổ hộ nghèo). JPG / JPEG / PNG, tối đa 5 MB.",
      })
    : t("entitlement.evidenceHint", {
        fallback: "JPG / JPEG / PNG, tối đa 5 MB. AI đọc thông tin sau khi chọn ảnh.",
      })

  return (
    <Card className="rounded-lg border-border bg-surface w-full">
      <div className="space-y-4">
      {!verificationUnlocked ? (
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

      {verificationUnlocked && pendingRow ? (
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
                  code: t(`entitlement.code.${pendingRow.entitlementCode}`, {
                    fallback: pendingRow.entitlementCode,
                  }),
                  fallback:
                    "Đối tượng: {{code}}. Biểu mẫu đã khóa, chưa nộp thêm được cho đến khi hồ sơ được duyệt hoặc từ chối.",
                })}
              </div>
            </div>
          }
        />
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
            className="max-w-xl"
          >
            {hideDobFromCccd ? (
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
                options={types.map((row) => ({
                  value: row.entitlementCode,
                  label: t(`entitlement.code.${row.entitlementCode}`, {
                    fallback: row.entitlementName,
                  }),
                }))}
                onChange={() => {
                  ocrKeyRef.current = ""
                  revokePreviews(evidenceList)
                  setEvidenceList([])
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

            {entitlementCode ? (
              <>
                <EvidencePhotoField
                  label={t(evidenceMeta.key, { fallback: evidenceMeta.fallback })}
                  hint={evidenceHint}
                  fileList={evidenceList}
                  disabled={formLocked}
                  required
                  replaceLabel={replaceLabel}
                  removeLabel={removeLabel}
                  onChange={(next) => {
                    ocrKeyRef.current = ""
                    setEvidenceList(next)
                  }}
                />
              </>
            ) : null}

            <Form.Item
              name="fullName"
              label={t("entitlement.fullName", { fallback: "Họ và tên" })}
              rules={requiredRule("Nhập họ và tên.")}
            >
              <Input maxLength={150} />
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
                <Input type="date" />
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
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item
                  name="issuerReference"
                  label={t("entitlement.studentId", { fallback: "Mã sinh viên" })}
                  rules={requiredRule("Nhập mã sinh viên.")}
                >
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item
                  name="facultyOrMajor"
                  label={t("entitlement.facultyOrMajor", { fallback: "Khoa / ngành" })}
                  rules={requiredRule("Nhập khoa / ngành.")}
                  extra={t("entitlement.majorHint", {
                    fallback: "Gõ để tìm ngành gợi ý, hoặc nhập tay nếu không có trong danh sách.",
                  })}
                >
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
                </Form.Item>
                <Form.Item
                  name="courseOrExpiry"
                  label={t("entitlement.documentExpiry", { fallback: "Hạn giấy tờ" })}
                  rules={requiredRule("Nhập hạn giấy tờ.")}
                  extra={t("entitlement.documentExpiryHint", {
                    fallback: "Hạn in trên thẻ / giấy (OCR). Khác hiệu lực miễn giảm UniPass.",
                  })}
                >
                  <Input maxLength={80} />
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
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item
                  name="certificateNumber"
                  label={t("entitlement.certificateNumber", { fallback: "Số giấy / sổ" })}
                  rules={requiredRule("Nhập số giấy / sổ.")}
                >
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item
                  name="householdAddress"
                  label={t("entitlement.householdAddress", { fallback: "Địa chỉ hộ" })}
                  rules={requiredRule("Nhập địa chỉ hộ.")}
                >
                  <Input.TextArea rows={2} maxLength={300} />
                </Form.Item>
                <Form.Item
                  name="effectiveYear"
                  label={t("entitlement.effectiveYear", { fallback: "Năm hiệu lực" })}
                  rules={requiredRule("Nhập năm hiệu lực.")}
                >
                  <Input maxLength={10} />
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
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item
                  name="certificateNumber"
                  label={t("entitlement.certificateNumber", { fallback: "Số giấy" })}
                  rules={requiredRule("Nhập số giấy.")}
                >
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item
                  name="disabilityLevel"
                  label={t("entitlement.disabilityLevel", { fallback: "Mức độ khuyết tật" })}
                  rules={requiredRule("Nhập mức độ khuyết tật.")}
                >
                  <Input maxLength={80} />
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
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item
                  name="certificateNumber"
                  label={t("entitlement.certificateNumber", { fallback: "Số giấy" })}
                  rules={requiredRule("Nhập số giấy.")}
                >
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item
                  name="meritCategory"
                  label={t("entitlement.meritCategory", { fallback: "Loại đối tượng" })}
                  rules={requiredRule("Nhập loại đối tượng.")}
                >
                  <Input maxLength={120} />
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
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item
                  name="employeeCode"
                  label={t("entitlement.employeeCode", { fallback: "Mã nhân viên" })}
                  rules={requiredRule("Nhập mã nhân viên.")}
                >
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item
                  name="confirmationValidTo"
                  label={t("entitlement.confirmationValidTo", { fallback: "Hạn xác nhận" })}
                  rules={requiredRule("Nhập hạn xác nhận.")}
                >
                  <Input maxLength={40} />
                </Form.Item>
              </>
            ) : null}

            <div className="mb-3 flex flex-col gap-2">
              <PhotoPrivacyNote />
              <PrivacyConsent checked={consent} onChange={setConsent} disabled={saving} />
            </div>
            <div className="flex flex-wrap gap-2">
              <Button type="primary" htmlType="submit" loading={saving} disabled={ocrLoading || !consent}>
                {approvedRow
                  ? t("entitlement.submitUpdate", { fallback: "Gửi cập nhật" })
                  : t("entitlement.submit", { fallback: "Nộp hồ sơ" })}
              </Button>
              {approvedRow && updateOpen ? (
                <Button
                  type="default"
                  onClick={() => {
                    setUpdateOpen(false)
                    form.resetFields()
                    revokePreviews(evidenceList)
                    setEvidenceList([])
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
      </div>
    </Card>
  )
}
