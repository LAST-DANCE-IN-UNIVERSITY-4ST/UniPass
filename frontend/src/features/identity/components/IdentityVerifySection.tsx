"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { Alert, App, Button, Form, Input, Progress, Spin, Tag, Typography, Upload } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import { DeleteOutlined, InboxOutlined, IdcardOutlined, ReloadOutlined } from "@ant-design/icons"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { compressImageForUpload } from "../../../lib/images/compressImage"
import { getMyIdentityStatus, ocrCccdPhotos, submitIdentityVerification } from "../../../services/identityService"
import type { PassengerIdentityStatusDto } from "../../../types/identity"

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

type CccdPhotoFieldProps = {
  label: string
  hint: string
  fileList: UploadFile[]
  disabled?: boolean
  onChange: (next: UploadFile[]) => void
  replaceLabel: string
  removeLabel: string
}

function CccdPhotoField({
  label,
  hint,
  fileList,
  disabled,
  onChange,
  replaceLabel,
  removeLabel,
}: CccdPhotoFieldProps) {
  const preview = fileList[0]?.preview || fileList[0]?.thumbUrl
  const fileName = fileList[0]?.name

  return (
    <Form.Item label={label} required>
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
              accept="image/jpeg,image/png,.jpg,.jpeg,.png"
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
          accept="image/jpeg,image/png,.jpg,.jpeg,.png"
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

type FormValues = {
  idNumber: string
  fullName?: string
  dateOfBirth?: string
  sex?: string
  nationality?: string
  placeOfOrigin?: string
  placeOfResidence?: string
  issueDate?: string
  expiryDate?: string
  features?: string
}

type Props = {
  onStatusChange?: (status: PassengerIdentityStatusDto) => void
  /** When true, show the CCCD form even if already verified (re-submit; old record kept on server). */
  forceResubmit?: boolean
  /** Bump to re-fetch status (e.g. after FMC approve via live notification). */
  refreshKey?: number
}

export function IdentityVerifySection({ onStatusChange, forceResubmit = false, refreshKey = 0 }: Props) {
  const { t } = useTranslation()
  const { message: toast, modal } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [status, setStatus] = useState<PassengerIdentityStatusDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [ocrLoading, setOcrLoading] = useState(false)
  const [ocrProgress, setOcrProgress] = useState(0)
  const [frontList, setFrontList] = useState<UploadFile[]>([])
  const [backList, setBackList] = useState<UploadFile[]>([])
  const ocrKeyRef = useRef<string>("")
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
        form.setFieldsValue({
          idNumber: data.idNumber ?? undefined,
          fullName: data.fullName ?? undefined,
          dateOfBirth: data.dateOfBirth ?? undefined,
          sex: data.sex ?? undefined,
          nationality: data.nationality ?? undefined,
          placeOfOrigin: data.placeOfOrigin ?? undefined,
          placeOfResidence: data.placeOfResidence ?? undefined,
          issueDate: data.issueDate ?? undefined,
          expiryDate: data.expiryDate ?? undefined,
          features: data.features ?? undefined,
        })
        setOcrProgress(100)
        toast.success(
          t("identity.ocrSuccess", {
            fallback: "Đã đọc CCCD — kiểm tra và sửa nếu cần rồi gửi xác thực.",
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
    [form, showError, t, toast],
  )

  // Fire OCR only when the photo pair changes — never when ocrLoading flips
  // (that + clearing the key on error caused an infinite retry loop).
  useEffect(() => {
    const front = frontList[0]?.originFileObj
    const back = backList[0]?.originFileObj
    if (!front || !back || status?.reviewStatus === "PENDING" || saving) return
    void runOcr(front, back)
  }, [frontList, backList, runOcr, saving, status?.reviewStatus])

  const onFinish = async (values: FormValues) => {
    const photoFront = frontList[0]?.originFileObj
    const photoBack = backList[0]?.originFileObj
    if (!photoFront || !photoBack) {
      showError(
        t("identity.photoRequired", {
          fallback: "Cần chọn đủ ảnh mặt trước và mặt sau CCCD (JPEG/PNG).",
        }),
      )
      return
    }
    setSaving(true)
    try {
      const next = await submitIdentityVerification({
        idNumber: values.idNumber,
        photoFront,
        photoBack,
      })
      applyStatus(next)
      // Keep photos + form values so the passenger can still review what was submitted.
      toast.success(t("identity.submitSuccess", { fallback: "Đã nộp ảnh. Chờ nhân viên duyệt." }))
    } catch (err) {
      showError(
        err instanceof ApiError
          ? err.message
          : t("identity.submitError", { fallback: "Không nộp được hồ sơ xác thực." }),
      )
    } finally {
      setSaving(false)
    }
  }

  if (loading) {
    return <Typography.Text type="secondary">{t("common.loading", { fallback: "Đang tải..." })}</Typography.Text>
  }

  if (status?.verifiedEnoughForEntitlement && !forceResubmit) {
    return (
      <div className="space-y-2">
        <Alert
          type="success"
          showIcon
          message={t("identity.verifiedTitle", { fallback: "Danh tính đã xác thực" })}
          description={t("identity.verifiedHint", {
            fallback: "Bạn có thể nộp hồ sơ miễn giảm bên dưới.",
          })}
        />
        <div className="flex flex-wrap gap-2 items-center text-sm">
          <Tag color="green">{status.verificationLevel}</Tag>
          {status.idNumberLast4 ? (
            <span className="text-text-muted">
              {t("identity.last4", { fallback: "CCCD ····" })}
              {status.idNumberLast4}
            </span>
          ) : null}
        </div>
      </div>
    )
  }

  const pending = status?.reviewStatus === "PENDING"
  const rejected = status?.reviewStatus === "REJECTED"
  const formLocked = loading || pending || saving || ocrLoading
  const uploadLocked = pending || ocrLoading || saving
  const ocrTip = t("identity.ocrRunning", { fallback: "Đang đọc thông tin trên CCCD…" })

  return (
    <div className="space-y-4">
      <Typography.Paragraph className="!mb-0 text-sm text-text-muted">
        {t("identity.applyHint", {
          fallback:
            "Tải đúng 1 ảnh mặt trước và 1 ảnh mặt sau CCCD (đúng ô). Ảnh khác hoặc đổi chỗ mặt sẽ bị từ chối. Hệ thống tự đọc và điền thông tin.",
        })}
      </Typography.Paragraph>

      {pending ? (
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

      {rejected ? (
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
          className="max-w-xl"
        >
          <CccdPhotoField
            label={t("identity.photoFront", { fallback: "Ảnh CCCD mặt trước" })}
            hint={t("identity.photoFrontHint", { fallback: "JPEG hoặc PNG, tối đa 5 MB — mặt trước." })}
            fileList={frontList}
            disabled={uploadLocked}
            replaceLabel={t("identity.replacePhoto", { fallback: "Đổi ảnh" })}
            removeLabel={t("common.delete", { fallback: "Xóa" })}
            onChange={(next) => {
              ocrKeyRef.current = ""
              setFrontList(next)
            }}
          />
          <CccdPhotoField
            label={t("identity.photoBack", { fallback: "Ảnh CCCD mặt sau" })}
            hint={t("identity.photoBackHint", { fallback: "JPEG hoặc PNG, tối đa 5 MB — mặt sau." })}
            fileList={backList}
            disabled={uploadLocked}
            replaceLabel={t("identity.replacePhoto", { fallback: "Đổi ảnh" })}
            removeLabel={t("common.delete", { fallback: "Xóa" })}
            onChange={(next) => {
              ocrKeyRef.current = ""
              setBackList(next)
            }}
          />

          <Form.Item
            name="idNumber"
            label={t("identity.idNumber", { fallback: "Số CCCD" })}
            rules={[{ required: true, message: t("identity.idNumberRequired", { fallback: "Nhập số CCCD" }) }]}
          >
            <Input maxLength={12} placeholder="012345678901" />
          </Form.Item>
          <Form.Item name="fullName" label={t("identity.fullName", { fallback: "Họ và tên" })}>
            <Input maxLength={150} />
          </Form.Item>
          <Form.Item name="dateOfBirth" label={t("identity.dateOfBirth", { fallback: "Ngày sinh" })}>
            <Input placeholder="dd/MM/yyyy" />
          </Form.Item>
          <Form.Item name="sex" label={t("identity.sex", { fallback: "Giới tính" })}>
            <Input />
          </Form.Item>
          <Form.Item name="nationality" label={t("identity.nationality", { fallback: "Quốc tịch" })}>
            <Input />
          </Form.Item>
          <Form.Item name="placeOfOrigin" label={t("identity.placeOfOrigin", { fallback: "Quê quán" })}>
            <Input />
          </Form.Item>
          <Form.Item name="placeOfResidence" label={t("identity.placeOfResidence", { fallback: "Thường trú" })}>
            <Input.TextArea rows={2} />
          </Form.Item>
          <Form.Item name="issueDate" label={t("identity.issueDate", { fallback: "Ngày cấp" })}>
            <Input />
          </Form.Item>
          <Form.Item name="expiryDate" label={t("identity.expiryDate", { fallback: "Có giá trị đến" })}>
            <Input />
          </Form.Item>
          <Form.Item name="features" label={t("identity.features", { fallback: "Đặc điểm nhận dạng" })}>
            <Input.TextArea rows={2} />
          </Form.Item>

          <Button type="primary" htmlType="submit" loading={saving} disabled={pending || ocrLoading}>
            {t("identity.submit", { fallback: "Gửi xác thực" })}
          </Button>
        </Form>
      </Spin>
    </div>
  )
}
