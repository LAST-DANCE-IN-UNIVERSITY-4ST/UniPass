"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Button, Form, Input, Modal, Select, Upload, Typography } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import { EyeOutlined, UploadOutlined } from "@ant-design/icons"
import { EvidenceImageModal } from "../../../components/review/EvidenceImageModal"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError, apiBasePath, ensureCsrfToken } from "../../../lib/api/apiClient"
import {
  listEntitlementTypes,
  listMyEntitlements,
  submitEntitlementApplication,
} from "../../../services/entitlementService"
import type { EntitlementApplicationDto, EntitlementTypeDto } from "../../../types/entitlement"
import { VN_UNIVERSITY_PROVINCES } from "../data/vnUniversities"

type FormValues = {
  entitlementCode: string
  fullName: string
  dateOfBirth: string
  phoneNumber: string
  provinceCode?: string
  universityId?: string
  issuerReference?: string
}

type Props = {
  /** When false, form stays locked until identity is COUNTER_VERIFIED / EKYC_ID (UNI-103 Q10 a). */
  verificationUnlocked?: boolean
}

export function EntitlementApplyForm({ verificationUnlocked = false }: Props) {
  const { t } = useTranslation()
  const [form] = Form.useForm<FormValues>()
  const [types, setTypes] = useState<EntitlementTypeDto[]>([])
  const [history, setHistory] = useState<EntitlementApplicationDto[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [fileList, setFileList] = useState<UploadFile[]>([])
  const [message, setMessage] = useState<{ type: "success" | "error"; text: string } | null>(null)
  const [updateOpen, setUpdateOpen] = useState(false)
  const [localPreviewUrl, setLocalPreviewUrl] = useState<string | null>(null)
  const [localPreviewTitle, setLocalPreviewTitle] = useState("")
  const [remotePreviewUrl, setRemotePreviewUrl] = useState<string | null>(null)
  const [remotePreviewTitle, setRemotePreviewTitle] = useState("")

  const pendingRow = useMemo(
    () => history.find((row) => row.approvalStatus === "PENDING") ?? null,
    [history],
  )
  const approvedRow = useMemo(
    () => history.find((row) => row.approvalStatus === "APPROVED") ?? null,
    [history],
  )
  const showForm =
    verificationUnlocked && !pendingRow && (!approvedRow || updateOpen)

  const entitlementCode = Form.useWatch("entitlementCode", form)
  const provinceCode = Form.useWatch("provinceCode", form)
  const isStudent = entitlementCode === "PRIORITY_STUDENT"
  const universities =
    VN_UNIVERSITY_PROVINCES.find((p) => p.code === provinceCode)?.universities ?? []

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
    }
  }, [t])

  useEffect(() => {
    return () => {
      if (localPreviewUrl?.startsWith("blob:")) URL.revokeObjectURL(localPreviewUrl)
    }
  }, [localPreviewUrl])

  const openLocalPreview = () => {
    const file = fileList[0]?.originFileObj
    if (!file) return
    if (localPreviewUrl?.startsWith("blob:")) URL.revokeObjectURL(localPreviewUrl)
    setLocalPreviewTitle(file.name)
    setLocalPreviewUrl(URL.createObjectURL(file))
  }

  const openStoredEvidence = async (row: EntitlementApplicationDto) => {
    const evidence = row.evidenceFiles?.[0]
    if (!evidence) return
    await ensureCsrfToken()
    setRemotePreviewTitle(
      t(`entitlement.code.${row.entitlementCode}`, { fallback: row.entitlementCode }),
    )
    setRemotePreviewUrl(
      `${apiBasePath()}/passengers/me/entitlements/${row.passengerEntitlementId}/evidence/${evidence.evidenceId}/download`,
    )
  }

  const onFinish = async (values: FormValues) => {
    const file = fileList[0]?.originFileObj
    if (!file) {
      setMessage({
        type: "error",
        text: t("entitlement.fileRequired", { fallback: "Cần chọn một ảnh minh chứng (JPEG/PNG)." }),
      })
      return
    }
    let issuerName: string | undefined
    if (isStudent) {
      issuerName = universities.find((u) => u.id === values.universityId)?.name
      if (!issuerName) {
        setMessage({
          type: "error",
          text: t("entitlement.universityRequired", { fallback: "Chọn tỉnh và trường đại học." }),
        })
        return
      }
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
        issuerReference: values.issuerReference,
        file,
      })
      setHistory((prev) => [created, ...prev.filter((r) => r.passengerEntitlementId !== created.passengerEntitlementId)])
      form.resetFields()
      setFileList([])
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
            "Một đối tượng mỗi lần nộp. Nhập ngày sinh trên form này (dùng cho miễn giảm theo tuổi). Chỉ một hồ sơ chờ duyệt tại một thời điểm.",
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
              {pendingRow.evidenceFiles?.[0] ? (
                <Button size="small" icon={<EyeOutlined />} onClick={() => void openStoredEvidence(pendingRow)}>
                  {t("entitlement.viewEvidence", { fallback: "Xem ảnh" })}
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
            {approvedRow.evidenceFiles?.[0] ? (
              <Button icon={<EyeOutlined />} onClick={() => void openStoredEvidence(approvedRow)}>
                {t("entitlement.viewEvidence", { fallback: "Xem ảnh" })}
              </Button>
            ) : null}
            <Button type="default" onClick={() => setUpdateOpen(true)}>
              {t("entitlement.updateAction", { fallback: "Cập nhật hồ sơ" })}
            </Button>
          </div>
        </div>
      ) : null}

      {showForm ? (
        <Form
          form={form}
          layout="vertical"
          onFinish={(v) => void onFinish(v)}
          disabled={loading}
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
                form.setFieldsValue({ provinceCode: undefined, universityId: undefined })
              }}
            />
          </Form.Item>

          {isStudent ? (
            <>
              <Form.Item
                name="provinceCode"
                label={t("entitlement.province", { fallback: "Tỉnh / thành phố" })}
                rules={[{ required: true }]}
              >
                <Select
                  options={VN_UNIVERSITY_PROVINCES.map((p) => ({ value: p.code, label: p.name }))}
                  onChange={() => form.setFieldsValue({ universityId: undefined })}
                />
              </Form.Item>
              <Form.Item
                name="universityId"
                label={t("entitlement.university", { fallback: "Trường đại học" })}
                rules={[{ required: true }]}
              >
                <Select
                  disabled={!provinceCode}
                  options={universities.map((u) => ({ value: u.id, label: u.name }))}
                />
              </Form.Item>
              <Form.Item
                name="issuerReference"
                label={t("entitlement.studentId", { fallback: "Mã sinh viên (tuỳ chọn)" })}
              >
                <Input maxLength={60} />
              </Form.Item>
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
              fallback: "Dùng để cấp miễn giảm theo tuổi (≥60, dưới 6).",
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

          <Form.Item
            label={t("entitlement.evidence", { fallback: "Ảnh minh chứng" })}
            required
            extra={t("entitlement.evidenceHint", { fallback: "JPEG hoặc PNG, tối đa 5 MB, một ảnh." })}
          >
            <div className="flex flex-wrap items-center gap-2">
              <Upload
                accept="image/jpeg,image/png,.jpg,.jpeg,.png"
                maxCount={1}
                fileList={fileList}
                beforeUpload={() => false}
                onChange={({ fileList: next }) => setFileList(next.slice(-1))}
                showUploadList={{ showRemoveIcon: true }}
              >
                <Button icon={<UploadOutlined />} size="small">
                  {t("entitlement.pickEvidence", { fallback: "Chọn ảnh" })}
                </Button>
              </Upload>
              <Button
                size="small"
                icon={<EyeOutlined />}
                disabled={!fileList[0]?.originFileObj}
                onClick={openLocalPreview}
              >
                {t("entitlement.viewEvidence", { fallback: "Xem ảnh" })}
              </Button>
            </div>
          </Form.Item>

          <div className="flex flex-wrap gap-2">
            <Button type="primary" htmlType="submit" loading={saving}>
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
                  setFileList([])
                }}
              >
                {t("common.cancel", { fallback: "Hủy" })}
              </Button>
            ) : null}
          </div>
        </Form>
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
                {row.evidenceFiles?.[0] ? (
                  <Button size="small" icon={<EyeOutlined />} onClick={() => void openStoredEvidence(row)}>
                    {t("entitlement.viewEvidence", { fallback: "Xem ảnh" })}
                  </Button>
                ) : null}
              </li>
            ))}
          </ul>
        </div>
      ) : null}

      <Modal
        open={Boolean(localPreviewUrl)}
        title={localPreviewTitle || t("entitlement.viewEvidence", { fallback: "Xem ảnh" })}
        footer={null}
        onCancel={() => {
          if (localPreviewUrl?.startsWith("blob:")) URL.revokeObjectURL(localPreviewUrl)
          setLocalPreviewUrl(null)
        }}
        width={640}
      >
        {localPreviewUrl ? (
          // eslint-disable-next-line @next/next/no-img-element
          <img
            src={localPreviewUrl}
            alt={localPreviewTitle}
            className="max-h-[70vh] w-full object-contain"
          />
        ) : null}
      </Modal>
      <EvidenceImageModal
        open={Boolean(remotePreviewUrl)}
        imageUrl={remotePreviewUrl}
        title={remotePreviewTitle || t("entitlement.viewEvidence", { fallback: "Xem ảnh" })}
        onClose={() => {
          setRemotePreviewUrl(null)
          setRemotePreviewTitle("")
        }}
      />
    </div>
  )
}
