"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import type { UploadProgress } from "../../../lib/api/apiClient"
import type { StatementEvidence } from "../../../types/clearing"

/** One file on its way: `uploading` while bytes are sent, `saving` once all are sent and the server stores the file, `error` if it failed. */
export type UploadItem = {
  id: number
  name: string
  percent: number
  phase: "uploading" | "saving" | "error"
  error?: string
}

type UseEvidenceUploadsOptions = {
  /** Sends one file and reports its progress. */
  upload: (file: File, onProgress: (progress: UploadProgress) => void) => Promise<StatementEvidence>
  /** Files already attached, so the limit counts them. */
  countAttached: () => number
  maxFiles: number
  maxBytes: number
  /** Called once per reason with every file left out, so the screen shows one message, not one for each file. */
  onRejected: (reason: "count" | "size", files: File[]) => void
  onUploaded: (evidence: StatementEvidence, file: File) => void
  /** Returns the message shown on the file's row. */
  onFailed: (error: unknown, file: File) => string
  /** Called once when every file of the running batch has finished, so the page refreshes once, not once per file. */
  onBatchFinished?: () => void
}

/**
 * Sends several files at the same time. Each file has its own progress, a new batch can start while another is running, and
 * the limit of files counts the ones still on their way (UNI-86: pick many files, no waiting for the previous upload).
 */
export function useEvidenceUploads(options: UseEvidenceUploadsOptions) {
  const [items, setItems] = useState<UploadItem[]>([])
  const latest = useRef(options)
  const inFlight = useRef(0)
  const nextId = useRef(0)

  useEffect(() => {
    latest.current = options
  })

  const run = useCallback((file: File) => {
    nextId.current += 1
    const id = nextId.current
    setItems((prev) => [...prev, { id, name: file.name, percent: 0, phase: "uploading" }])
    latest.current
      .upload(file, (progress) => {
        setItems((prev) =>
          prev.map((item) =>
            item.id === id ? { ...item, percent: progress.percent, phase: progress.sent ? "saving" : "uploading" } : item,
          ),
        )
      })
      .then((evidence) => {
        setItems((prev) => prev.filter((item) => item.id !== id))
        latest.current.onUploaded(evidence, file)
      })
      .catch((error: unknown) => {
        const text = latest.current.onFailed(error, file)
        setItems((prev) => prev.map((item) => (item.id === id ? { ...item, phase: "error", error: text } : item)))
      })
      .finally(() => {
        inFlight.current -= 1
        if (inFlight.current === 0) latest.current.onBatchFinished?.()
      })
  }, [])

  const start = useCallback(
    (files: File[]) => {
      const current = latest.current
      const accepted: File[] = []
      const tooBig: File[] = []
      const tooMany: File[] = []
      // The first files that fit are taken, in the order the person chose them; the rest are left out.
      for (const file of files) {
        if (file.size > current.maxBytes) {
          tooBig.push(file)
        } else if (current.countAttached() + inFlight.current + accepted.length >= current.maxFiles) {
          tooMany.push(file)
        } else {
          accepted.push(file)
        }
      }
      if (tooBig.length > 0) current.onRejected("size", tooBig)
      if (tooMany.length > 0) current.onRejected("count", tooMany)
      inFlight.current += accepted.length
      accepted.forEach(run)
    },
    [run],
  )

  const dismiss = useCallback((id: number) => {
    setItems((prev) => prev.filter((item) => item.id !== id))
  }, [])

  const busy = items.some((item) => item.phase !== "error")
  return { items, start, dismiss, busy }
}
