"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Spin, Typography } from "antd"
import { ensureCsrfToken } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import type { EvidenceImageItem } from "./EvidenceImageModal"

type LoadedImage = {
  key: string
  label?: string
  blobUrl: string
}

function revokeAll(images: LoadedImage[]) {
  for (const img of images) URL.revokeObjectURL(img.blobUrl)
}

/** Loads authenticated evidence/photo URL(s) inline (no modal). */
export function AuthenticatedEvidenceImages({ images }: { images: EvidenceImageItem[] }) {
  const { t } = useTranslation()
  const [loaded, setLoaded] = useState<LoadedImage[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const itemsKey = useMemo(
    () => images.map((i) => `${i.url}|${i.label ?? ""}`).join(";"),
    [images],
  )

  useEffect(() => {
    if (images.length === 0) {
      setLoaded((prev) => {
        revokeAll(prev)
        return []
      })
      return
    }

    let cancelled = false
    const created: string[] = []
    ;(async () => {
      setLoading(true)
      setError(null)
      try {
        await ensureCsrfToken()
        const next: LoadedImage[] = []
        for (const item of images) {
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
  }, [images, itemsKey, t])

  if (images.length === 0) return null

  return (
    <div className="mt-4 space-y-3">
      {error ? <Alert type="error" showIcon message={error} /> : null}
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
                  alt={img.label ?? t("common.image", { fallback: "Ảnh" })}
                  className="max-h-[50vh] w-full rounded border border-border object-contain"
                />
              </div>
            ))}
          </div>
        ) : (
          <div className="min-h-[8rem]" />
        )}
      </Spin>
    </div>
  )
}
