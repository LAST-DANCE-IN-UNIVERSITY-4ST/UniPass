"use client"

import { useCallback, useEffect, useMemo, useRef, useState } from "react"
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
  /** What the `<img>` loads: the signed URL when there is one, otherwise the API download URL. `null` while that URL is being fetched. */
  src: string | null
  /** `loading` shows a frame with a spinner, `loaded` shows the picture, `failed` shows the error inside the frame. */
  status: "loading" | "loaded" | "failed"
  /** The direct URL already failed once, so the next failure is final. */
  retried?: boolean
}

type EvidenceImageSources = {
  sources: EvidenceImageSource[]
  /** Call from `<img onLoad>`. */
  handleImageLoad: (key: string) => void
  /** Call from `<img onError>`: a failed picture is loaded once through the API as a blob, then it counts as failed. */
  handleImageError: (key: string) => void
}

function placeholder(item: EvidenceImageItem): EvidenceImageSource {
  return { key: item.url, label: item.label, src: null, status: "loading" }
}

function itemSignature(items: EvidenceImageItem[]): string {
  return items.map((item) => `${item.signed ? "1" : "0"}|${item.url}|${item.label ?? ""}`).join("\n")
}

/** True when the response body can be shown in an `<img>`. A JSON error is not a picture. */
function isImageBody(response: Response): boolean {
  const type = (response.headers.get("content-type") ?? "").split(";")[0].trim().toLowerCase()
  if (type.startsWith("application/json") || type.startsWith("text/")) return false
  return type.startsWith("image/") || type === "application/octet-stream" || type === ""
}

/** Reads the API download with the session cookie and returns a blob URL, or null when the body is not a picture. */
async function fetchImageBlob(downloadUrl: string): Promise<string | null> {
  const response = await fetch(downloadUrl, { credentials: "same-origin" })
  if (!response.ok || !isImageBody(response)) return null
  const blob = await response.blob()
  if (blob.size === 0) return null
  const type = blob.type.startsWith("image/") ? blob.type : "image/jpeg"
  return URL.createObjectURL(new Blob([blob], { type }))
}

/**
 * Gives every image its own frame at once (loading, then the picture or an error) instead of waiting for all of them; the
 * pictures load at the same time, not one after the other (UNI-86 C3, Q8).
 */
export function useEvidenceImageSources(items: EvidenceImageItem[], active: boolean): EvidenceImageSources {
  const [sources, setSources] = useState<EvidenceImageSource[]>([])
  const itemsRef = useRef(items)
  itemsRef.current = items
  const sourcesRef = useRef(sources)
  sourcesRef.current = sources
  const generation = useRef(0)
  const blobs = useRef<string[]>([])
  const fallbackStarted = useRef(new Set<string>())
  // A new array with the same files must not restart a load that is already on screen (the eye dialog
  // rebuilds the list when the citizen-id row arrives).
  const signature = itemSignature(items)

  useEffect(() => {
    const run = ++generation.current
    const currentItems = itemsRef.current
    if (!active || currentItems.length === 0) {
      setSources([])
      return
    }
    let cancelled = false
    fallbackStarted.current.clear()
    setSources(
      currentItems.map((item) => ({
        key: item.url,
        label: item.label,
        src: item.signed ? null : item.url,
        status: "loading",
      })),
    )
    currentItems
      .filter((item) => item.signed)
      .forEach((item) => {
        fetchEvidenceUrl(item.url)
          .catch(() => item.url)
          .then((src) => {
            if (cancelled || generation.current !== run) return
            setSources((prev) =>
              prev.map((s) => (s.key === item.url && s.src === null ? { ...s, src, status: "loading" } : s)),
            )
          })
      })
    return () => {
      cancelled = true
      if (generation.current === run) generation.current += 1
      blobs.current.forEach((url) => URL.revokeObjectURL(url))
      blobs.current = []
    }
  }, [active, signature])

  const handleImageLoad = useCallback((key: string) => {
    setSources((prev) => prev.map((s) => (s.key === key ? { ...s, status: "loaded" } : s)))
  }, [])

  const handleImageError = useCallback((key: string) => {
    const run = generation.current
    const current = sourcesRef.current.find((s) => s.key === key)
    if (!current || current.src === null || current.status === "failed") return
    if (current.retried || current.src.startsWith("blob:")) {
      setSources((prev) => prev.map((s) => (s.key === key ? { ...s, status: "failed" } : s)))
      return
    }
    if (fallbackStarted.current.has(key)) return
    fallbackStarted.current.add(key)
    setSources((prev) => prev.map((s) => (s.key === key ? { ...s, src: null, status: "loading", retried: true } : s)))
    void fetchImageBlob(key)
      .then((blobUrl) => {
        if (generation.current !== run) {
          if (blobUrl) URL.revokeObjectURL(blobUrl)
          return
        }
        if (blobUrl) blobs.current.push(blobUrl)
        setSources((prev) =>
          prev.map((s) => {
            if (s.key !== key) return s
            if (!blobUrl) return { ...s, status: "failed", retried: true }
            return { ...s, src: blobUrl, status: "loading", retried: true }
          }),
        )
      })
      .catch(() => {
        if (generation.current !== run) return
        setSources((prev) => prev.map((s) => (s.key === key ? { ...s, status: "failed", retried: true } : s)))
      })
  }, [])

  // On the first render, and when the files change, show the frames straight away rather than a blank space.
  const view = useMemo(() => {
    if (!active || items.length === 0) return []
    const inSync = sources.length === items.length && sources.every((s, i) => s.key === items[i].url)
    return inSync ? sources : items.map(placeholder)
  }, [active, items, sources])

  return { sources: view, handleImageLoad, handleImageError }
}
