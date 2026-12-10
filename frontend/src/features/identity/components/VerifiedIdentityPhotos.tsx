"use client"

import { useEffect, useMemo, useState } from "react"
import { EvidenceImageFrame } from "../../../components/review/EvidenceImageFrame"
import { useEvidenceImageSources, type EvidenceImageItem } from "../../../components/review/useEvidenceImageSources"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listMyIdentities, myIdentityPhotoDownloadUrl } from "../../../services/identityService"
import type { PassengerIdentityApplicationDto } from "../../../types/identity"

/** The two citizen-ID photos already on file, so a passenger can look at what they sent. Shows nothing while loading or when there are none. */
export function VerifiedIdentityPhotos({ passengerIdentityId }: { passengerIdentityId: number }) {
  const { t } = useTranslation()
  const [row, setRow] = useState<PassengerIdentityApplicationDto | null>(null)

  useEffect(() => {
    let cancelled = false
    void listMyIdentities()
      .then((rows) => {
        if (!cancelled) setRow(rows.find((item) => item.passengerIdentityId === passengerIdentityId) ?? null)
      })
      .catch(() => {})
    return () => {
      cancelled = true
    }
  }, [passengerIdentityId])

  const images = useMemo<EvidenceImageItem[]>(() => {
    const items: EvidenceImageItem[] = []
    if (row?.hasPhotoFront) {
      items.push({
        url: myIdentityPhotoDownloadUrl(row.passengerIdentityId, "front"),
        label: t("entitlement.proofCccdFront", { fallback: "Căn cước mặt trước" }),
      })
    }
    if (row?.hasPhotoBack) {
      items.push({
        url: myIdentityPhotoDownloadUrl(row.passengerIdentityId, "back"),
        label: t("entitlement.proofCccdBack", { fallback: "Căn cước mặt sau" }),
      })
    }
    return items
  }, [row, t])
  const { sources, handleImageLoad, handleImageError } = useEvidenceImageSources(images, images.length > 0)

  if (images.length === 0) return null
  return (
    <div className="grid w-full grid-cols-1 gap-3 sm:grid-cols-2">
      {sources.map((img) => (
        <EvidenceImageFrame
          key={img.key}
          source={img}
          alt={img.label ?? ""}
          imageClassName="h-40 w-full object-contain"
          onLoad={handleImageLoad}
          onError={handleImageError}
        />
      ))}
    </div>
  )
}
