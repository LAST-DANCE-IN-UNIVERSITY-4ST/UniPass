"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { fetchEvidenceUrl } from "../../lib/storage/evidenceUrl"

export type EvidenceImageItem = {
  /** Download URL of the API (cookie session). */
  url: string
  label?: string
  /** True when the API also has a signed-URL route for this file: the browser then opens it straight on the file store. */
  signed?: boolean
}

export type EvidenceImageSource = {
  key: string
  label?: string
  /** What the `<img>` loads: the signed URL when there is one, otherwise the API download URL. `null` while the signed URL is being fetched. */
  src: string | null
  /** `loading` shows a frame with a spinner, `loaded` shows the picture, `failed` shows the error inside the frame. */
  status: "loading" | "loaded" | "failed"
}

type EvidenceImageSources = {
  sources: EvidenceImageSource[]
  /** Call from `<img onLoad>`. */
  handleImageLoad: (key: string) => void
  /** Call from `<img onError>`: a failed signed URL falls back to the API route once, then that image counts as failed. */
  handleImageError: (key: string) => void
}

function placeholder(item: EvidenceImageItem): EvidenceImageSource {
  return { key: item.url, label: item.label, src: item.signed ? null : item.url, status: "loading" }
}

/**
 * Gives every image its own frame at once (loading, then the picture or an error) instead of waiting for all of them; the
 * pictures load at the same time, not one after the other (UNI-86 C3, Q8).
 */
export function useEvidenceImageSources(items: EvidenceImageItem[], active: boolean): EvidenceImageSources {
  const [sources, setSources] = useState<EvidenceImageSource[]>([])

  useEffect(() => {
    if (!active || items.length === 0) {
      setSources([])
      return
    }
    let cancelled = false
    setSources(items.map(placeholder))
    items
      .filter((item) => item.signed)
      .forEach((item) => {
        fetchEvidenceUrl(item.url)
          .catch(() => item.url)
          .then((src) => {
            if (cancelled) return
            setSources((prev) => prev.map((s) => (s.key === item.url && s.src === null ? { ...s, src } : s)))
          })
      })
    return () => {
      cancelled = true
    }
  }, [active, items])

  const handleImageLoad = useCallback((key: string) => {
    setSources((prev) => prev.map((s) => (s.key === key ? { ...s, status: "loaded" } : s)))
  }, [])

  const handleImageError = useCallback((key: string) => {
    setSources((prev) =>
      prev.map((s) => {
        if (s.key !== key) return s
        if (s.src !== null && s.src !== s.key) return { ...s, src: s.key }
        return { ...s, status: "failed" }
      }),
    )
  }, [])

  // On the first render, and when the files change, show the frames straight away rather than a blank space.
  const view = useMemo(() => {
    if (!active || items.length === 0) return []
    const inSync = sources.length === items.length && sources.every((s, i) => s.key === items[i].url)
    return inSync ? sources : items.map(placeholder)
  }, [active, items, sources])

  return { sources: view, handleImageLoad, handleImageError }
}
