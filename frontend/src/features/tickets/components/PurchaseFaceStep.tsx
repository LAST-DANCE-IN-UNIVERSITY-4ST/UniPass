"use client"

import { useEffect, useState } from "react"
import { Alert, Button, Card, Upload } from "antd"
import type { UploadFile } from "antd/es/upload/interface"
import { InboxOutlined, UserOutlined } from "@ant-design/icons"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { preparePhotoForUpload } from "../../../lib/images/preparePhotoForUpload"
import { previewFromFile, revokePreviews } from "../../identity/lib/photoPreview"
import { uploadFacePhotos } from "../../../services/facePhotoService"
import { PurchaseStepShell } from "./PurchaseStepShell"

const MAX_FILES = 3
const MAX_BYTES = 5 * 1024 * 1024

type Props = {
  /** Concession file the photos are stored on. Absent on a standard ticket: the step still runs, then continues. */
  passengerEntitlementId?: string | null
  onContinue: () => void
  subtitle?: string
  /** Keep the photos locally. The confirm screen uploads them. */
  onHoldFiles?: (files: File[]) => void
  /** Photos already chosen, shown again so they can be changed. */
  initialFiles?: File[]
  /** Step back without dropping the photos already chosen. */
  onBack?: () => void
}

/**
 * Step 4 of buying a ticket, only after a concession application: face photos kept as evidence of that application. Up to 3 images
 * of at most 5 MB each (UNI-90 Q11, Q13). No software matches the face; staff compare by eye.
 */
export function PurchaseFaceStep({ passengerEntitlementId, onContinue, subtitle, onHoldFiles, initialFiles, onBack }: Props) {
  const { t } = useTranslation()
  const [files, setFiles] = useState<UploadFile[]>([])

  useEffect(() => {
    if (!initialFiles || initialFiles.length === 0) return
    let cancelled = false
    void Promise.all(initialFiles.map((file) => previewFromFile(file))).then((lists) => {
      if (cancelled) {
        for (const list of lists) revokePreviews(list)
        return
      }
      setFiles(lists.flat())
    })
    return () => {
      cancelled = true
    }
  }, [initialFiles])
  const [error, setError] = useState<string | null>(null)
  const [saving, setSaving] = useState(false)

  // The photos are stored for the staff who review a fare concession; no software matches the face (UNI-90).
  const chosenFiles = () =>
    files.map((file) => file.originFileObj).filter((file): file is NonNullable<typeof file> => file != null)

  const saveAndContinue = async () => {
    const chosen = chosenFiles()
    if (onHoldFiles) {
      onHoldFiles(chosen)
      onContinue()
      return
    }
    setSaving(true)
    setError(null)
    try {
      if (passengerEntitlementId) {
        const prepared = await Promise.all(chosen.map((file) => preparePhotoForUpload(file as File)))
        await uploadFacePhotos(passengerEntitlementId, prepared)
      }
      onContinue()
    } catch (err) {
      setError(
        err instanceof ApiError && err.message
          ? err.message
          : t("ticket.purchase.faceSaveFailed", { fallback: "Chưa lưu được ảnh. Vui lòng thử lại." }),
      )
    } finally {
      setSaving(false)
    }
  }

  return (
    <PurchaseStepShell
      icon={UserOutlined}
      title={t("ticket.purchase.faceTitle", { fallback: "Ảnh khuôn mặt" })}
      subtitle={subtitle ?? t("ticket.purchase.faceSubtitle", { fallback: "Tải ảnh chân dung rõ mặt, nhìn thẳng, đủ sáng." })}
      footer={
        <>
          {onBack ? (
            <Button
              type="default"
              size="large"
              disabled={saving}
              className="h-12 min-w-40 rounded-full font-semibold"
              onClick={() => {
                onHoldFiles?.(chosenFiles())
                onBack()
              }}
            >
              {t("common.back", { fallback: "Quay lại" })}
            </Button>
          ) : null}
          <Button type="primary" size="large" disabled={files.length === 0} loading={saving} onClick={() => void saveAndContinue()} className="h-12 min-w-56 rounded-full font-semibold">
            {t("ticket.purchase.continue", { fallback: "Tiếp tục" })}
          </Button>
        </>
      }
    >
      <Card size="small" className="rounded-2xl border-border shadow-card">
        <Upload.Dragger
          multiple
          accept="image/jpeg,image/png,image/webp,.jpg,.jpeg,.png,.webp"
          listType="picture"
          fileList={files}
          maxCount={MAX_FILES}
          beforeUpload={(file) => {
            if (file.size > MAX_BYTES) {
              setError(t("ticket.purchase.faceTooBig", { fallback: "Mỗi ảnh tối đa 5 MB." }))
              return Upload.LIST_IGNORE
            }
            setError(null)
            return false
          }}
          onChange={({ fileList }) => {
            if (fileList.length > MAX_FILES) {
              setError(t("ticket.purchase.faceTooMany", { fallback: "Tối đa 3 ảnh." }))
            }
            setFiles(fileList.slice(0, MAX_FILES))
          }}
        >
          <p className="ant-upload-drag-icon">
            <InboxOutlined aria-hidden />
          </p>
          <p className="ant-upload-text">
            {t("ticket.purchase.faceHint", { fallback: "Kéo ảnh vào đây hoặc bấm để chọn (tối đa 3 ảnh, mỗi ảnh ≤ 5 MB)" })}
          </p>
        </Upload.Dragger>
      </Card>
      {error ? <Alert type="error" showIcon title={error} /> : null}
    </PurchaseStepShell>
  )
}
