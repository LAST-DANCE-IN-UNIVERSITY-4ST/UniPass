"use client"

import { useCallback, useEffect, useMemo, useRef, useState } from "react"
import { Alert, App, Button, Card, Form, Input, Progress, Select, Spin, Upload } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import { UploadOutlined } from "@ant-design/icons"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import {
  listEntitlementTypes,
  listMyEntitlements,
  ocrEntitlementEvidence,
  submitEntitlementApplication,
} from "../../../services/entitlementService"
import type {
  EntitlementApplicationDto,
  EntitlementOcrDto,
  EntitlementTypeDto,
} from "../../../types/entitlement"

const IMAGE_ACCEPT = "image/jpeg,image/jpg,image/png,.jpg,.jpeg,.png"
const MAX_EVIDENCE_PHOTOS = 5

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

export function EntitlementApplyForm({
  verificationUnlocked = false,
  onApplicationsChange,
  openUpdateRequestKey = 0,
}: Props) {
  const { t } = useTranslation()
  const { message: toast, modal } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [types, setTypes] = useState<EntitlementTypeDto[]>([])
  const [history, setHistory] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [ocrLoading, setOcrLoading] = useState(false)
  const [ocrProgress, setOcrProgress] = useState(0)
  const [evidenceList, setEvidenceList] = useState<UploadFile[]>([])
  const [extraList, setExtraList] = useState<UploadFile[]>([])
  const [updateOpen, setUpdateOpen] = useState(false)
  const ocrKeyRef = useRef("")
  const progressTimerRef = useRef<ReturnType<typeof setInterval> | null>(null)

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
  const isStudent = entitlementCode === "PRIORITY_STUDENT"
  const isPoor = entitlementCode === "FREE_POOR"
  const isDisabled = entitlementCode === "FREE_DISABLED"
  const isMerit = entitlementCode === "FREE_MERIT"
  const isWorker = entitlementCode === "PRIORITY_IZ_WORKER"
  const evidenceMeta = evidenceLabelKey(entitlementCode)
  const formLocked = loading || saving || ocrLoading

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
    }
  }, [showError, t])

  const mergeOcrIntoForm = useCallback(
    (data: EntitlementOcrDto) => {
      const cur = form.getFieldsValue()
      const keep = (prev: string | undefined, next: string | null | undefined) => {
        if (next == null || next.trim() === "") return prev
        if (prev == null || prev.trim() === "") return next
        return prev
      }
      form.setFieldsValue({
        fullName: keep(cur.fullName, data.fullName),
        dateOfBirth: keep(cur.dateOfBirth, toHtmlDate(data.dateOfBirth)),
        issuerName: keep(
          cur.issuerName,
          data.issuerName ?? data.issuingAuthority ?? data.companyOrZoneName,
        ),
        issuerReference: keep(
          cur.issuerReference,
          data.issuerReference ?? data.certificateNumber ?? data.employeeCode,
        ),
        facultyOrMajor: keep(cur.facultyOrMajor, data.facultyOrMajor),
        courseOrExpiry: keep(cur.courseOrExpiry, data.courseOrExpiry),
        householdAddress: keep(cur.householdAddress, data.householdAddress),
        certificateNumber: keep(cur.certificateNumber, data.certificateNumber),
        issuingAuthority: keep(cur.issuingAuthority, data.issuingAuthority),
        effectiveYear: keep(cur.effectiveYear, data.effectiveYear),
        disabilityLevel: keep(cur.disabilityLevel, data.disabilityLevel),
        meritCategory: keep(cur.meritCategory, data.meritCategory),
        companyOrZoneName: keep(cur.companyOrZoneName, data.companyOrZoneName),
        employeeCode: keep(cur.employeeCode, data.employeeCode),
        confirmationValidTo: keep(cur.confirmationValidTo, data.confirmationValidTo),
      })
    },
    [form],
  )

  /** OCR each image one-by-one; valid fills empty fields; invalid images are skipped (no blocking modal). */
  const runOcr = useCallback(
    async (code: string, files: File[]) => {
      if (files.length === 0) return
      const key = `${code}:${files.map((f) => `${f.name}:${f.size}:${f.lastModified}`).join("|")}`
      if (key === ocrKeyRef.current) return
      ocrKeyRef.current = key
      setOcrLoading(true)
      setOcrProgress(5)
      let okCount = 0
      let skipCount = 0
      try {
        for (let i = 0; i < files.length; i++) {
          setOcrProgress(Math.min(95, Math.round(((i + 1) / files.length) * 90)))
          try {
            const data = await ocrEntitlementEvidence({
              entitlementCode: code,
              photoEvidence: files[i],
            })
            mergeOcrIntoForm(data)
            okCount += 1
          } catch {
            skipCount += 1
          }
        }
        setOcrProgress(100)
        if (okCount > 0) {
          toast.success(
            t("entitlement.ocrSuccessPartial", {
              fallback: "Đã đọc {{ok}} ảnh hợp lệ{{skip}} — kiểm tra rồi nộp hồ sơ.",
              ok: okCount,
              skip:
                skipCount > 0
                  ? t("entitlement.ocrSkippedSuffix", {
                      fallback: ` (bỏ qua ${skipCount} ảnh không hợp lệ)`,
                      count: skipCount,
                    })
                  : "",
            }),
          )
        } else {
          toast.warning(
            t("entitlement.ocrAllSkipped", {
              fallback: "Không ảnh nào đọc được — thử ảnh đúng loại giấy tờ đã chọn.",
            }),
          )
        }
      } finally {
        setOcrLoading(false)
        setTimeout(() => setOcrProgress(0), 600)
      }
    },
    [mergeOcrIntoForm, t, toast],
  )

  // Fire OCR when the proof file set / type changes — never when ocrLoading flips.
  useEffect(() => {
    if (!showForm || !entitlementCode) return
    const primaries = evidenceList
      .map((f) => f.originFileObj as File | undefined)
      .filter((f): f is File => Boolean(f))
    const extras = isPoor
      ? extraList.map((f) => f.originFileObj as File | undefined).filter((f): f is File => Boolean(f))
      : []
    const all = [...primaries, ...extras]
    if (all.length === 0) return
    void runOcr(entitlementCode, all)
  }, [evidenceList, extraList, entitlementCode, showForm, isPoor, runOcr])

  const onFinish = async (values: FormValues) => {
    const photoEvidence = evidenceList
      .map((f) => f.originFileObj as File | undefined)
      .filter((f): f is File => Boolean(f))
    if (photoEvidence.length === 0) {
      showError(
        t("entitlement.fileRequired", {
          fallback: "Cần chọn ít nhất 1 ảnh minh chứng (JPG/JPEG/PNG).",
        }),
      )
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

    if (!issuerName) {
      showError(
        t("entitlement.issuerRequired", {
          fallback: "Cần nhập nơi cấp / trường / đơn vị cấp minh chứng.",
        }),
      )
      return
    }

    setSaving(true)
    try {
      const created = await submitEntitlementApplication({
        entitlementCode: values.entitlementCode,
        fullName: values.fullName,
        dateOfBirth: values.dateOfBirth,
        phoneNumber: values.phoneNumber,
        issuerName,
        issuerReference,
        documentExpiry,
        photoEvidence,
        photoExtra: isPoor
          ? extraList
              .map((f) => f.originFileObj as File | undefined)
              .filter((f): f is File => Boolean(f))
          : undefined,
      })
      setHistory((prev) => [created, ...prev.filter((r) => r.passengerEntitlementId !== created.passengerEntitlementId)])
      // Keep photos + form values so the passenger can still review what was submitted.
      setUpdateOpen(false)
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

  // Hide the empty white card when already approved and user hasn't opened "Cập nhật hồ sơ".
  const hasVisibleContent = !verificationUnlocked || Boolean(pendingRow) || showForm

  if (!hasVisibleContent) return null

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
                    "Đối tượng: {{code}}. Form đã khóa — không nộp thêm cho đến khi được duyệt hoặc từ chối.",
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
              <span>{t("entitlement.ocrRunning", { fallback: "Đang đọc từng ảnh minh chứng…" })}</span>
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
                  setEvidenceList([])
                  setExtraList([])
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
                <Form.Item
                  label={t(evidenceMeta.key, { fallback: evidenceMeta.fallback })}
                  required
                  extra={t("entitlement.evidenceHint", {
                    fallback: "JPG / JPEG / PNG, tối đa 5 ảnh, mỗi ảnh ≤ 5 MB. AI đọc từng ảnh — ảnh sai loại sẽ bỏ qua.",
                  })}
                >
                  <div className="flex flex-wrap items-center gap-2">
                    <Upload
                      accept={IMAGE_ACCEPT}
                      maxCount={MAX_EVIDENCE_PHOTOS}
                      multiple
                      fileList={evidenceList}
                      beforeUpload={() => false}
                      disabled={formLocked}
                      onChange={({ fileList: next }) => {
                        ocrKeyRef.current = ""
                        setEvidenceList(next.slice(0, MAX_EVIDENCE_PHOTOS))
                      }}
                      showUploadList={{ showRemoveIcon: true }}
                    >
                      <Button icon={<UploadOutlined />} size="small" disabled={formLocked}>
                        {t("entitlement.pickEvidence", { fallback: "Chọn ảnh (tối đa 5)" })}
                      </Button>
                    </Upload>
                  </div>
                </Form.Item>
                {isPoor ? (
                  <Form.Item
                    label={t("entitlement.evidenceExtra", { fallback: "Ảnh minh chứng thêm (tuỳ chọn)" })}
                    extra={t("entitlement.evidenceExtraHint", {
                      fallback: "JPG / JPEG / PNG, tối đa 5 ảnh thêm.",
                    })}
                  >
                    <Upload
                      accept={IMAGE_ACCEPT}
                      maxCount={MAX_EVIDENCE_PHOTOS}
                      multiple
                      fileList={extraList}
                      beforeUpload={() => false}
                      disabled={formLocked}
                      onChange={({ fileList: next }) => {
                        ocrKeyRef.current = ""
                        setExtraList(next.slice(0, MAX_EVIDENCE_PHOTOS))
                      }}
                      showUploadList={{ showRemoveIcon: true }}
                    >
                      <Button icon={<UploadOutlined />} size="small" disabled={formLocked}>
                        {t("entitlement.pickEvidenceExtra", { fallback: "Chọn ảnh thêm (tối đa 5)" })}
                      </Button>
                    </Upload>
                  </Form.Item>
                ) : null}
              </>
            ) : null}

            <Form.Item
              name="fullName"
              label={t("entitlement.fullName", { fallback: "Họ và tên" })}
              rules={[{ required: true }]}
            >
              <Input maxLength={150} />
            </Form.Item>
            <Form.Item
              name="dateOfBirth"
              label={t("entitlement.dateOfBirth", { fallback: "Ngày sinh" })}
              rules={[{ required: true }]}
              extra={t("entitlement.dobHint", {
                fallback: "Dùng để cấp miễn giảm theo tuổi (≥60, dưới 6). Định dạng yyyy-MM-dd.",
              })}
            >
              <Input type="date" />
            </Form.Item>
            <Form.Item
              name="phoneNumber"
              label={t("entitlement.phone", { fallback: "Số điện thoại liên hệ" })}
              rules={[{ required: true }]}
            >
              <Input maxLength={20} />
            </Form.Item>

            {isStudent ? (
              <>
                <Form.Item
                  name="issuerName"
                  label={t("entitlement.schoolName", { fallback: "Tên trường" })}
                  rules={[{ required: true }]}
                >
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item name="issuerReference" label={t("entitlement.studentId", { fallback: "Mã sinh viên" })}>
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item name="facultyOrMajor" label={t("entitlement.facultyOrMajor", { fallback: "Khoa / ngành" })}>
                  <Input maxLength={150} />
                </Form.Item>
                <Form.Item
                  name="courseOrExpiry"
                  label={t("entitlement.documentExpiry", { fallback: "Hạn giấy tờ" })}
                  extra={t("entitlement.documentExpiryHint", {
                    fallback: "Hạn in trên thẻ / giấy (OCR). Khác hiệu lực ưu đãi UniPass.",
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
                  rules={[{ required: true }]}
                >
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item
                  name="certificateNumber"
                  label={t("entitlement.certificateNumber", { fallback: "Số giấy / sổ" })}
                >
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item
                  name="householdAddress"
                  label={t("entitlement.householdAddress", { fallback: "Địa chỉ hộ" })}
                >
                  <Input.TextArea rows={2} maxLength={300} />
                </Form.Item>
                <Form.Item name="effectiveYear" label={t("entitlement.effectiveYear", { fallback: "Năm hiệu lực" })}>
                  <Input maxLength={10} />
                </Form.Item>
              </>
            ) : null}

            {isDisabled ? (
              <>
                <Form.Item
                  name="issuingAuthority"
                  label={t("entitlement.issuingAuthority", { fallback: "Cơ quan cấp" })}
                  rules={[{ required: true }]}
                >
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item
                  name="certificateNumber"
                  label={t("entitlement.certificateNumber", { fallback: "Số giấy" })}
                >
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item
                  name="disabilityLevel"
                  label={t("entitlement.disabilityLevel", { fallback: "Mức độ khuyết tật" })}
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
                  rules={[{ required: true }]}
                >
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item
                  name="certificateNumber"
                  label={t("entitlement.certificateNumber", { fallback: "Số giấy" })}
                >
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item name="meritCategory" label={t("entitlement.meritCategory", { fallback: "Loại đối tượng" })}>
                  <Input maxLength={120} />
                </Form.Item>
              </>
            ) : null}

            {isWorker ? (
              <>
                <Form.Item
                  name="companyOrZoneName"
                  label={t("entitlement.companyOrZoneName", { fallback: "Doanh nghiệp / KCN" })}
                  rules={[{ required: true }]}
                >
                  <Input maxLength={200} />
                </Form.Item>
                <Form.Item name="employeeCode" label={t("entitlement.employeeCode", { fallback: "Mã nhân viên" })}>
                  <Input maxLength={60} />
                </Form.Item>
                <Form.Item
                  name="confirmationValidTo"
                  label={t("entitlement.confirmationValidTo", { fallback: "Hạn xác nhận" })}
                >
                  <Input maxLength={40} />
                </Form.Item>
              </>
            ) : null}

            <div className="flex flex-wrap gap-2">
              <Button type="primary" htmlType="submit" loading={saving} disabled={ocrLoading}>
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
                    setEvidenceList([])
                    setExtraList([])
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
