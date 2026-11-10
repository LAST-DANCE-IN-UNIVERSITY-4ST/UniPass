"use client"

import { useCallback, useEffect, useMemo, useRef, useState } from "react"
import { Alert, Button, Form, Input, Progress, Select, Spin, Upload, Typography } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import { EyeOutlined, UploadOutlined } from "@ant-design/icons"
import { EvidenceImageModal, type EvidenceImageItem } from "../../../components/review/EvidenceImageModal"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError, apiBasePath, ensureCsrfToken } from "../../../lib/api/apiClient"
import {
  listEntitlementTypes,
  listMyEntitlements,
  ocrEntitlementEvidence,
  submitEntitlementApplication,
} from "../../../services/entitlementService"
import type { EntitlementApplicationDto, EntitlementTypeDto } from "../../../types/entitlement"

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

export function EntitlementApplyForm({ verificationUnlocked = false }: Props) {
  const { t } = useTranslation()
  const [form] = Form.useForm<FormValues>()
  const [types, setTypes] = useState<EntitlementTypeDto[]>([])
  const [history, setHistory] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [ocrLoading, setOcrLoading] = useState(false)
  const [ocrProgress, setOcrProgress] = useState(0)
  const [evidenceList, setEvidenceList] = useState<UploadFile[]>([])
  const [extraList, setExtraList] = useState<UploadFile[]>([])
  const [message, setMessage] = useState<{ type: "success" | "error" | "info"; text: string } | null>(null)
  const [updateOpen, setUpdateOpen] = useState(false)
  const [previewImages, setPreviewImages] = useState<EvidenceImageItem[] | null>(null)
  const [previewTitle, setPreviewTitle] = useState("")
  const ocrKeyRef = useRef("")
  const progressTimerRef = useRef<ReturnType<typeof setInterval> | null>(null)

  const pendingRow = useMemo(
    () => history.find((row) => row.approvalStatus === "PENDING") ?? null,
    [history],
  )
  const approvedRow = useMemo(
    () => history.find((row) => row.approvalStatus === "APPROVED") ?? null,
    [history],
  )
  const showForm = verificationUnlocked && !pendingRow && (!approvedRow || updateOpen)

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
          setMessage({
            type: "error",
            text:
              err instanceof ApiError
                ? err.message
                : t("entitlement.loadError", { fallback: "Không tải được danh mục miễn giảm." }),
          })
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
      if (progressTimerRef.current) clearInterval(progressTimerRef.current)
    }
  }, [t])

  const runOcr = useCallback(
    async (code: string, primary: File, extra?: File) => {
      const key = `${code}:${primary.name}:${primary.size}:${primary.lastModified}:${extra?.name ?? ""}:${extra?.size ?? ""}:${extra?.lastModified ?? ""}`
      if (key === ocrKeyRef.current) return
      ocrKeyRef.current = key
      setOcrLoading(true)
      setOcrProgress(8)
      setMessage({
        type: "info",
        text: t("entitlement.ocrRunning", { fallback: "Đang đọc thông tin trên minh chứng…" }),
      })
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
          dateOfBirth: toHtmlDate(data.dateOfBirth),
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
        setMessage({
          type: "success",
          text: t("entitlement.ocrSuccess", {
            fallback: "Đã đọc minh chứng — kiểm tra và sửa nếu cần rồi nộp hồ sơ.",
          }),
        })
      } catch (err) {
        // Keep ocrKeyRef so the same file is not auto-retried (avoids infinite OCR loop).
        setMessage({
          type: "error",
          text:
            err instanceof ApiError
              ? err.message
              : t("entitlement.ocrError", { fallback: "Không đọc được thông tin minh chứng." }),
        })
      } finally {
        if (progressTimerRef.current) {
          clearInterval(progressTimerRef.current)
          progressTimerRef.current = null
        }
        setOcrLoading(false)
        setTimeout(() => setOcrProgress(0), 600)
      }
    },
    [form, t],
  )

  // Fire OCR only when the proof file / type changes — never when ocrLoading flips
  // (that + clearing the key on error caused an infinite retry loop).
  useEffect(() => {
    if (!showForm || !entitlementCode) return
    const primary = evidenceList[0]?.originFileObj as File | undefined
    if (!primary) return
    const extra = isPoor ? (extraList[0]?.originFileObj as File | undefined) : undefined
    void runOcr(entitlementCode, primary, extra)
  }, [evidenceList, extraList, entitlementCode, showForm, isPoor, runOcr])

  const openStoredEvidence = async (row: EntitlementApplicationDto) => {
    const files = row.evidenceFiles ?? []
    if (files.length === 0) return
    await ensureCsrfToken()
    setPreviewTitle(
      `${t(`entitlement.code.${row.entitlementCode}`, { fallback: row.entitlementCode })} — ${t(
        "entitlement.viewEvidence",
        { fallback: "Xem minh chứng" },
      )}`,
    )
    setPreviewImages(
      files.map((f, i) => ({
        url: `${apiBasePath()}/passengers/me/entitlements/${row.passengerEntitlementId}/evidence/${f.evidenceId}/download`,
        label: `${t("entitlement.evidence", { fallback: "Minh chứng" })} ${i + 1}`,
      })),
    )
  }

  const onFinish = async (values: FormValues) => {
    const photoEvidence = evidenceList[0]?.originFileObj
    if (!photoEvidence) {
      setMessage({
        type: "error",
        text: t("entitlement.fileRequired", {
          fallback: "Cần chọn ảnh minh chứng (JPEG/PNG).",
        }),
      })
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
      setMessage({
        type: "error",
        text: t("entitlement.issuerRequired", {
          fallback: "Cần nhập nơi cấp / trường / đơn vị cấp minh chứng.",
        }),
      })
      return
    }

    setSaving(true)
    setMessage(null)
    try {
      const created = await submitEntitlementApplication({
        entitlementCode: values.entitlementCode,
        fullName: values.fullName,
        dateOfBirth: values.dateOfBirth,
        phoneNumber: values.phoneNumber,
        issuerName,
        issuerReference,
        documentExpiry,
        photoEvidence: photoEvidence as File,
        photoExtra: isPoor ? (extraList[0]?.originFileObj as File | undefined) : undefined,
      })
      setHistory((prev) => [created, ...prev.filter((r) => r.passengerEntitlementId !== created.passengerEntitlementId)])
      form.resetFields()
      setEvidenceList([])
      setExtraList([])
      ocrKeyRef.current = ""
      setUpdateOpen(false)
      setMessage({
        type: "success",
        text: t("entitlement.submitSuccess", {
          fallback: "Đã nộp hồ sơ. Trạng thái chờ duyệt.",
        }),
      })
    } catch (err) {
      setMessage({
        type: "error",
        text:
          err instanceof ApiError
            ? err.message
            : t("entitlement.submitError", { fallback: "Không nộp được hồ sơ." }),
      })
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="space-y-4">
      <Typography.Paragraph className="!mb-0 text-sm text-text-muted">
        {t("entitlement.applyHint", {
          fallback:
            "Chọn đối tượng, tải ảnh minh chứng — hệ thống đọc và điền thông tin. Kiểm tra rồi nộp. Chỉ một hồ sơ chờ duyệt tại một thời điểm.",
        })}
      </Typography.Paragraph>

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
              {(pendingRow.evidenceFiles?.length ?? 0) > 0 ? (
                <Button size="small" icon={<EyeOutlined />} onClick={() => void openStoredEvidence(pendingRow)}>
                  {t("entitlement.viewEvidence", { fallback: "Xem minh chứng" })}
                </Button>
              ) : null}
            </div>
          }
        />
      ) : null}

      {verificationUnlocked && !pendingRow && approvedRow && !updateOpen ? (
        <div className="space-y-3 rounded-md border border-border bg-surface-muted p-4">
          <div className="flex flex-wrap items-center gap-2">
            <Typography.Text strong>
              {t("entitlement.approvedTitle", { fallback: "Hồ sơ đã được duyệt" })}
            </Typography.Text>
            <ReviewStatusTag status="APPROVED" />
          </div>
          <Typography.Paragraph className="!mb-0 text-sm text-text-muted">
            {t("entitlement.approvedHint", {
              code: t(`entitlement.code.${approvedRow.entitlementCode}`, {
                fallback: approvedRow.entitlementCode,
              }),
              fallback: "Đối tượng hiện tại: {{code}}. Bấm cập nhật nếu muốn đổi đối tượng hoặc minh chứng.",
            })}
          </Typography.Paragraph>
          <div className="flex flex-wrap items-center gap-2">
            {(approvedRow.evidenceFiles?.length ?? 0) > 0 ? (
              <Button icon={<EyeOutlined />} onClick={() => void openStoredEvidence(approvedRow)}>
                {t("entitlement.viewEvidence", { fallback: "Xem minh chứng" })}
              </Button>
            ) : null}
            <Button type="default" onClick={() => setUpdateOpen(true)}>
              {t("entitlement.updateAction", { fallback: "Cập nhật hồ sơ" })}
            </Button>
          </div>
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
                  extra={t("entitlement.evidenceHint", { fallback: "JPEG hoặc PNG, tối đa 5 MB." })}
                >
                  <div className="flex flex-wrap items-center gap-2">
                    <Upload
                      accept="image/jpeg,image/png,.jpg,.jpeg,.png"
                      maxCount={1}
                      fileList={evidenceList}
                      beforeUpload={() => false}
                      disabled={formLocked}
                      onChange={({ fileList: next }) => {
                        const nextList = next.slice(-1)
                        const prev = evidenceList[0]?.originFileObj as File | undefined
                        const cur = nextList[0]?.originFileObj as File | undefined
                        if (
                          !cur ||
                          !prev ||
                          cur.name !== prev.name ||
                          cur.size !== prev.size ||
                          cur.lastModified !== prev.lastModified
                        ) {
                          ocrKeyRef.current = ""
                        }
                        setEvidenceList(nextList)
                      }}
                      showUploadList={{ showRemoveIcon: true }}
                    >
                      <Button icon={<UploadOutlined />} size="small" disabled={formLocked}>
                        {t("entitlement.pickEvidence", { fallback: "Chọn ảnh" })}
                      </Button>
                    </Upload>
                  </div>
                </Form.Item>
                {isPoor ? (
                  <Form.Item
                    label={t("entitlement.evidenceExtra", { fallback: "Ảnh minh chứng thêm (tuỳ chọn)" })}
                  >
                    <Upload
                      accept="image/jpeg,image/png,.jpg,.jpeg,.png"
                      maxCount={1}
                      fileList={extraList}
                      beforeUpload={() => false}
                      disabled={formLocked}
                      onChange={({ fileList: next }) => {
                        const nextList = next.slice(-1)
                        const prev = extraList[0]?.originFileObj as File | undefined
                        const cur = nextList[0]?.originFileObj as File | undefined
                        if (
                          !cur ||
                          !prev ||
                          cur.name !== prev.name ||
                          cur.size !== prev.size ||
                          cur.lastModified !== prev.lastModified
                        ) {
                          ocrKeyRef.current = ""
                        }
                        setExtraList(nextList)
                      }}
                      showUploadList={{ showRemoveIcon: true }}
                    >
                      <Button icon={<UploadOutlined />} size="small" disabled={formLocked}>
                        {t("entitlement.pickEvidenceExtra", { fallback: "Chọn ảnh thêm" })}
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

      {message ? <Alert type={message.type} showIcon message={message.text} /> : null}

      {history.length > 0 && !pendingRow ? (
        <div className="space-y-2">
          <Typography.Text strong>
            {t("entitlement.history", { fallback: "Lịch sử hồ sơ của tôi" })}
          </Typography.Text>
          <ul className="list-none space-y-2 p-0 text-sm text-text">
            {history.map((row) => (
              <li
                key={row.passengerEntitlementId}
                className="flex flex-wrap items-center gap-2 rounded border border-border px-3 py-2"
              >
                <span className="inline-flex flex-wrap items-center gap-2">
                  {t(`entitlement.code.${row.entitlementCode}`, { fallback: row.entitlementCode })}
                  <ReviewStatusTag status={row.approvalStatus} />
                  {row.rejectReason ? (
                    <span className="text-text-muted">({row.rejectReason})</span>
                  ) : null}
                </span>
                {(row.evidenceFiles?.length ?? 0) > 0 ? (
                  <Button size="small" icon={<EyeOutlined />} onClick={() => void openStoredEvidence(row)}>
                    {t("entitlement.viewEvidence", { fallback: "Xem minh chứng" })}
                  </Button>
                ) : null}
              </li>
            ))}
          </ul>
        </div>
      ) : null}

      {previewImages?.length ? (
        <EvidenceImageModal
          open
          images={previewImages}
          title={previewTitle || t("entitlement.viewEvidence", { fallback: "Xem minh chứng" })}
          onClose={() => {
            setPreviewImages(null)
            setPreviewTitle("")
          }}
        />
      ) : null}
    </div>
  )
}
