"use client"

import { useCallback, useEffect, useState } from "react"
import { Alert, Button, Form, Input, Tag, Typography, Upload } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import { InboxOutlined, IdcardOutlined } from "@ant-design/icons"
import { ReviewStatusTag } from "../../../components/review/ReviewStatusTag"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getMyIdentityStatus, submitIdentityVerification } from "../../../services/identityService"
import type { PassengerIdentityStatusDto } from "../../../types/identity"

type FormValues = { idNumber: string }

type Props = {
  onStatusChange?: (status: PassengerIdentityStatusDto) => void
}

export function IdentityVerifySection({ onStatusChange }: Props) {
  const { t } = useTranslation()
  const [form] = Form.useForm<FormValues>()
  const [status, setStatus] = useState<PassengerIdentityStatusDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [fileList, setFileList] = useState<UploadFile[]>([])
  const [message, setMessage] = useState<{ type: "success" | "error"; text: string } | null>(null)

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
        if (!cancelled) {
          setMessage({
            type: "error",
            text:
              err instanceof ApiError
                ? err.message
                : t("identity.loadError", { fallback: "Không tải được trạng thái xác thực." }),
          })
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [applyStatus, t])

  const onFinish = async (values: FormValues) => {
    const file = fileList[0]?.originFileObj
    if (!file) {
      setMessage({
        type: "error",
        text: t("identity.photoRequired", { fallback: "Cần chọn một ảnh CCCD (JPEG/PNG)." }),
      })
      return
    }
    setSaving(true)
    setMessage(null)
    try {
      const next = await submitIdentityVerification({ idNumber: values.idNumber, file })
      applyStatus(next)
      form.resetFields()
      setFileList([])
      setMessage({
        type: "success",
        text: t("identity.submitSuccess", { fallback: "Đã nộp ảnh. Chờ nhân viên duyệt." }),
      })
    } catch (err) {
      setMessage({
        type: "error",
        text:
          err instanceof ApiError
            ? err.message
            : t("identity.submitError", { fallback: "Không nộp được hồ sơ xác thực." }),
      })
    } finally {
      setSaving(false)
    }
  }

  if (loading) {
    return <Typography.Text type="secondary">{t("common.loading", { fallback: "Đang tải..." })}</Typography.Text>
  }

  if (status?.verifiedEnoughForEntitlement) {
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

  return (
    <div className="space-y-4">
      <Typography.Paragraph className="!mb-0 text-sm text-text-muted">
        {t("identity.applyHint", {
          fallback:
            "Tải ảnh CCCD và nhập số giấy tờ. Nhân viên/admin duyệt xong mới mở form miễn giảm.",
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

      <Form
        form={form}
        layout="vertical"
        onFinish={(v) => void onFinish(v)}
        disabled={loading || pending || saving}
        className="max-w-xl"
      >
        <Form.Item
          name="idNumber"
          label={t("identity.idNumber", { fallback: "Số CCCD" })}
          rules={[{ required: true, message: t("identity.idNumberRequired", { fallback: "Nhập số CCCD" }) }]}
        >
          <Input maxLength={12} placeholder="012345678901" />
        </Form.Item>
        <Form.Item label={t("identity.photo", { fallback: "Ảnh CCCD" })} required>
          <Upload.Dragger
            accept="image/jpeg,image/png,.jpg,.jpeg,.png"
            maxCount={1}
            fileList={fileList}
            beforeUpload={() => false}
            onChange={({ fileList: next }) => setFileList(next.slice(-1))}
            disabled={pending}
          >
            <p className="ant-upload-drag-icon">
              <InboxOutlined />
            </p>
            <p className="ant-upload-text">
              {t("identity.photoHint", { fallback: "JPEG hoặc PNG, tối đa 5 MB, một ảnh." })}
            </p>
          </Upload.Dragger>
        </Form.Item>
        <Button type="primary" htmlType="submit" loading={saving} disabled={pending}>
          {t("identity.submit", { fallback: "Gửi xác thực" })}
        </Button>
      </Form>

      {message ? <Alert type={message.type} showIcon message={message.text} /> : null}
    </div>
  )
}
