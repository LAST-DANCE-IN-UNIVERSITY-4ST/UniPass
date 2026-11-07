"use client"

import { useEffect, useState } from "react"
import { Alert, Modal, Spin } from "antd"
import { ensureCsrfToken } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"

type EvidenceImageModalProps = {
  open: boolean
  /** Absolute or same-origin download URL (cookie session). */
  imageUrl: string | null
  title?: string
  onClose: () => void
}

/** Loads an authenticated evidence/photo URL into an in-page modal (no new tab). */
export function EvidenceImageModal({ open, imageUrl, title, onClose }: EvidenceImageModalProps) {
  const { t } = useTranslation()
  const [blobUrl, setBlobUrl] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!open || !imageUrl) {
      setBlobUrl((prev) => {
        if (prev) URL.revokeObjectURL(prev)
        return null
      })
      setError(null)
      setLoading(false)
      return
    }

    let cancelled = false
    let created: string | null = null
    ;(async () => {
      setLoading(true)
      setError(null)
      try {
        await ensureCsrfToken()
        const res = await fetch(imageUrl, { credentials: "same-origin" })
        if (!res.ok) {
          throw new Error(
            t("common.imageLoadError", { fallback: "Không tải được ảnh. Thử lại sau." }),
          )
        }
        const blob = await res.blob()
        created = URL.createObjectURL(blob)
        if (cancelled) {
          URL.revokeObjectURL(created)
          return
        }
        setBlobUrl((prev) => {
          if (prev) URL.revokeObjectURL(prev)
          return created
        })
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : t("common.imageLoadError", { fallback: "Không tải được ảnh. Thử lại sau." }),
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()

    return () => {
      cancelled = true
      if (created) URL.revokeObjectURL(created)
    }
  }, [open, imageUrl, t])

  return (
    <Modal
      open={open}
      title={title ?? t("entitlement.viewEvidence", { fallback: "Xem ảnh" })}
      footer={null}
      onCancel={onClose}
      width={720}
      destroyOnHidden
    >
      {error ? <Alert type="error" showIcon message={error} className="mb-3" /> : null}
      <Spin spinning={loading}>
        {blobUrl ? (
          // eslint-disable-next-line @next/next/no-img-element
          <img
            src={blobUrl}
            alt={title ?? t("entitlement.viewEvidence", { fallback: "Xem ảnh" })}
            className="max-h-[70vh] w-full object-contain"
          />
        ) : (
          <div className="min-h-[12rem]" />
        )}
      </Spin>
    </Modal>
  )
}
