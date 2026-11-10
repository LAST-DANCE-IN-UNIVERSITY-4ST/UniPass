"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Modal, Spin, Typography } from "antd"
import { ensureCsrfToken } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"

export type EvidenceImageItem = {
  url: string
  label?: string
}

type EvidenceImageModalProps = {
  open: boolean
  /** Absolute or same-origin download URL (cookie session). Prefer `images` for multiple sides. */
  imageUrl?: string | null
  images?: EvidenceImageItem[] | null
  title?: string
  onClose: () => void
}

type LoadedImage = {
  key: string
  label?: string
  blobUrl: string
}

function revokeAll(images: LoadedImage[]) {
  for (const img of images) URL.revokeObjectURL(img.blobUrl)
}

/** Loads authenticated evidence/photo URL(s) into an in-page modal (no new tab). */
export function EvidenceImageModal({
  open,
  imageUrl,
  images,
  title,
  onClose,
}: EvidenceImageModalProps) {
  const { t } = useTranslation()
  const [loaded, setLoaded] = useState<LoadedImage[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const items = useMemo<EvidenceImageItem[]>(() => {
    if (images && images.length > 0) return images
    if (imageUrl) return [{ url: imageUrl }]
    return []
  }, [images, imageUrl])

  const itemsKey = useMemo(
    () => items.map((i) => `${i.url}|${i.label ?? ""}`).join(";"),
    [items],
  )

  useEffect(() => {
    if (!open || items.length === 0) return

    let cancelled = false
    const created: string[] = []
    ;(async () => {
      setLoading(true)
      setError(null)
      try {
        await ensureCsrfToken()
        const next: LoadedImage[] = []
        for (const item of items) {
          const res = await fetch(item.url, { credentials: "same-origin" })
          if (!res.ok) {
            throw new Error(
              t("common.imageLoadError", { fallback: "Không tải được ảnh. Thử lại sau." }),
            )
          }
          const blob = await res.blob()
          const blobUrl = URL.createObjectURL(blob)
          created.push(blobUrl)
          if (cancelled) {
            URL.revokeObjectURL(blobUrl)
            return
          }
          next.push({ key: item.url, label: item.label, blobUrl })
        }
        if (cancelled) return
        setLoaded((prev) => {
          revokeAll(prev)
          return next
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
      for (const url of created) URL.revokeObjectURL(url)
    }
  }, [open, items, itemsKey, t])

  const modalTitle = title ?? t("entitlement.viewEvidence", { fallback: "Xem ảnh" })

  return (
    <Modal open={open} title={modalTitle} footer={null} onCancel={onClose} width={720} destroyOnHidden>
      {error ? <Alert type="error" showIcon message={error} className="mb-3" /> : null}
      <Spin spinning={loading}>
        {loaded.length > 0 ? (
          <div className="space-y-4">
            {loaded.map((img) => (
              <div key={img.key} className="space-y-1">
                {img.label ? (
                  <Typography.Text type="secondary" className="text-sm">
                    {img.label}
                  </Typography.Text>
                ) : null}
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img
                  src={img.blobUrl}
                  alt={img.label ?? modalTitle}
                  className="max-h-[60vh] w-full object-contain"
                />
              </div>
            ))}
          </div>
        ) : (
          <div className="min-h-[12rem]" />
        )}
      </Spin>
    </Modal>
  )
}
