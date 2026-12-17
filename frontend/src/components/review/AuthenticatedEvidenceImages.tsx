"use client"

import { useTranslation } from "../../lib/i18n/i18nContext"
import { EvidenceImageFrame } from "./EvidenceImageFrame"
import { useEvidenceImageSources, type EvidenceImageItem } from "./useEvidenceImageSources"

/** Shows authenticated evidence/photo URL(s) inline (no modal). Every image has its frame at once and loads at the same time (UNI-86 Q8). */
export function AuthenticatedEvidenceImages({ images }: { images: EvidenceImageItem[] }) {
  const { t } = useTranslation()
  const { sources, handleImageLoad, handleImageError } = useEvidenceImageSources(images, images.length > 0)

  if (images.length === 0) return null

  return (
    <div className="mt-4 space-y-4">
      {sources.map((img) => (
        <EvidenceImageFrame
          key={img.key}
          source={img}
          alt={img.label ?? t("common.image", { fallback: "Ảnh" })}
          imageClassName="max-h-[50vh] w-full object-contain"
          onLoad={handleImageLoad}
          onError={handleImageError}
        />
      ))}
    </div>
  )
}
