"use client"

import { useMemo } from "react"
import { Modal } from "antd"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { EvidenceImageFrame } from "./EvidenceImageFrame"
import { useEvidenceImageSources, type EvidenceImageItem } from "./useEvidenceImageSources"

export type { EvidenceImageItem } from "./useEvidenceImageSources"

type EvidenceImageModalProps = {
  open: boolean
  /** Absolute or same-origin download URL (cookie session). Prefer `images` for multiple sides. */
  imageUrl?: string | null
  images?: EvidenceImageItem[] | null
  title?: string
  onClose: () => void
}

/** Shows authenticated evidence/photo URL(s) in an in-page modal (no new tab). Every image has its frame at once and loads at the same time (UNI-86 Q8). */
export function EvidenceImageModal({
  open,
  imageUrl,
  images,
  title,
  onClose,
}: EvidenceImageModalProps) {
  const { t } = useTranslation()

  const items = useMemo<EvidenceImageItem[]>(() => {
    if (images && images.length > 0) return images
    if (imageUrl) return [{ url: imageUrl }]
    return []
  }, [images, imageUrl])

  const { sources, handleImageLoad, handleImageError } = useEvidenceImageSources(items, open)

  const modalTitle = title ?? t("entitlement.viewEvidence", { fallback: "Xem ảnh" })

  return (
    <Modal open={open} title={modalTitle} footer={null} onCancel={onClose} width={720} destroyOnHidden>
      <div className="space-y-4">
        {sources.map((img) => (
          <EvidenceImageFrame
            key={img.key}
            source={img}
            alt={img.label ?? modalTitle}
            imageClassName="max-h-[60vh] w-full object-contain"
            onLoad={handleImageLoad}
            onError={handleImageError}
          />
        ))}
      </div>
    </Modal>
  )
}
