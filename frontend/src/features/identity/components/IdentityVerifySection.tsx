"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { Alert, App, Button, Card, Form, Input, Progress, Spin, Tag, Typography } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import {
  BulbOutlined,
  CameraOutlined,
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
import { revokePreviews } from "../lib/photoPreview"
import { PRIVACY_POLICY_VERSION } from "../../../lib/policy/privacyPolicy"
import { PhotoPrivacyNote, PrivacyConsent } from "../../consent/components/PrivacyConsent"
import { CccdPhotoCard } from "./CccdPhotoCard"
import { VerifyStepper, type VerifyStepItem } from "./VerifyStepper"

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
  /** Shows the four-step process bar on top: used by the stand-alone check, not inside the ticket flow that has its own bar. */
  stepper?: boolean
}

export function IdentityVerifySection({ onStatusChange, forceResubmit = false, refreshKey = 0, stepper = false }: Props) {
  const { t } = useTranslation()
  const { message: toast, modal } = App.useApp()
  const [form] = Form.useForm<FormValues>()
  const [status, setStatus] = useState<PassengerIdentityStatusDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  // The privacy-policy box starts unticked and must be ticked to send (UNI-97 Q81).
  const [consent, setConsent] = useState(false)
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
          fallback: "Cần chọn đủ ảnh mặt trước và mặt sau CCCD (JPG, PNG hoặc WEBP).",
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
        policyVersion: PRIVACY_POLICY_VERSION,
      })
      applyStatus(next)
      // Keep photos + form values so the passenger can still review what was submitted.
      toast.success(
        next.verifiedEnoughForEntitlement
          ? t("identity.autoVerified", { fallback: "Căn cước đã được xác thực." })
          : t("identity.submitSuccess", { fallback: "Đã nộp ảnh. Hồ sơ chờ nhân viên kiểm tra." }),
      )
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

  if (status?.verifiedEnoughForEntitlement && !forceResubmit) {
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
      </div>
      </div>
    )
  }

  const pending = status?.reviewStatus === "PENDING"
  const rejected = status?.reviewStatus === "REJECTED"
  const formLocked = loading || pending || saving || ocrLoading
  const uploadLocked = pending || ocrLoading || saving
  const ocrTip = t("identity.ocrRunning", { fallback: "Đang đọc thông tin trên CCCD…" })

  const hasPhotos = frontList.length > 0 && backList.length > 0
  // 0 photos, 1 reading the card, 2 check and confirm (also while sending or waiting for staff).
  const stage = ocrLoading ? 1 : hasPhotos || pending ? 2 : 0

  return (
    <div className="mx-auto flex w-full max-w-3xl flex-col gap-5">
      {stepper ? (
        <div className="rounded-2xl border border-border bg-surface px-3 py-5 shadow-card sm:px-6">
          <VerifyStepper items={stepItems} current={stage} busy={ocrLoading || saving} />
        </div>
      ) : (
        <p className="m-0 text-center text-sm text-text-muted">
          {t("identity.applyHint", {
            fallback:
              "Tải đúng 1 ảnh mặt trước và 1 ảnh mặt sau CCCD (đúng ô). Ảnh khác hoặc đổi chỗ mặt sẽ bị từ chối. Hệ thống tự đọc và điền thông tin.",
          })}
        </p>
      )}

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
          className="flex flex-col gap-5"
        >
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
                  setBackList(next)
                }}
              />
            </div>
            <div className="mt-4">
              <PhotoPrivacyNote />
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
            className={`rounded-2xl border-border shadow-card ${hasPhotos || pending ? "" : "hidden"}`}
            title={
              <span className="inline-flex items-center gap-2 font-semibold text-text">
                <FormOutlined className="text-primary" aria-hidden />
                {t("identity.sectionInfo", { fallback: "Thông tin trên căn cước" })}
              </span>
            }
            extra={
              <span className="hidden text-xs text-text-muted sm:inline">
                {t("identity.flow.infoNote", { fallback: "Kiểm tra lại, sửa nếu hệ thống đọc chưa đúng" })}
              </span>
            }
          >
            <div className="grid grid-cols-1 gap-x-4 md:grid-cols-2">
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
              <Form.Item name="issueDate" label={t("identity.issueDate", { fallback: "Ngày cấp" })}>
                <Input />
              </Form.Item>
              <Form.Item name="expiryDate" label={t("identity.expiryDate", { fallback: "Có giá trị đến" })}>
                <Input />
              </Form.Item>
              <Form.Item name="placeOfOrigin" label={t("identity.placeOfOrigin", { fallback: "Quê quán" })}>
                <Input />
              </Form.Item>
              <Form.Item
                name="placeOfResidence"
                label={t("identity.placeOfResidence", { fallback: "Nơi thường trú" })}
                className="md:col-span-2"
              >
                <Input.TextArea rows={2} />
              </Form.Item>
              <Form.Item
                name="features"
                label={t("identity.features", { fallback: "Đặc điểm nhận dạng" })}
                className="md:col-span-2"
              >
                <Input.TextArea rows={2} />
              </Form.Item>
            </div>
          </Card>

          <div className="flex flex-col items-center gap-3">
            <div className="w-full max-w-sm">
              <PrivacyConsent checked={consent} onChange={setConsent} disabled={pending || saving} />
            </div>
            <Button
              type="primary"
              size="large"
              htmlType="submit"
              icon={<SendOutlined aria-hidden />}
              loading={saving}
              disabled={pending || ocrLoading || !hasPhotos || !consent}
              className="h-12 w-full max-w-sm rounded-full font-semibold"
            >
              {t("identity.submit", { fallback: "Gửi xác thực" })}
            </Button>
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
