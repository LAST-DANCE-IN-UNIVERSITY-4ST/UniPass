"use client"

import { useEffect, useRef, useState } from "react"
import { Alert, Typography } from "antd"
import jsQR from "jsqr"
import { useTranslation } from "../../../lib/i18n/i18nContext"

/** Cooldown after an accepted decode — SPECS UNI-101 Q3 Answer a, N=700ms. */
export const SCAN_COOLDOWN_MS = 700
/** Same payload still in frame; short so ALIGHT idempotent re-scan can succeed. */
export const SAME_PAYLOAD_COOLDOWN_MS = 1200

type QrCameraScannerProps = {
  /** When false, camera stops (e.g. while a tap is in flight). */
  active: boolean
  disabled?: boolean
  onScan: (rawQr: string) => void
  /** Notifies parent so paste fallback can be offered (Q4 b). */
  onCameraError?: (message: string | null) => void
}

/**
 * Laptop/phone camera as AFC optical reader: points at passenger `/card` QR.
 * Uses jsQR + getUserMedia (UNI-101 Q1 a). Needs HTTPS or localhost.
 */
export function QrCameraScanner({
  active,
  disabled = false,
  onScan,
  onCameraError,
}: QrCameraScannerProps) {
  const { t } = useTranslation()
  const videoRef = useRef<HTMLVideoElement | null>(null)
  const canvasRef = useRef<HTMLCanvasElement | null>(null)
  const streamRef = useRef<MediaStream | null>(null)
  const rafRef = useRef<number | null>(null)
  const lastAcceptedAtRef = useRef(0)
  const lastPayloadRef = useRef("")
  const onScanRef = useRef(onScan)
  const onCameraErrorRef = useRef(onCameraError)
  const [cameraError, setCameraError] = useState<string | null>(null)
  const [running, setRunning] = useState(false)

  useEffect(() => {
    onScanRef.current = onScan
  }, [onScan])

  useEffect(() => {
    onCameraErrorRef.current = onCameraError
  }, [onCameraError])

  useEffect(() => {
    if (!active || disabled) {
      return
    }

    let cancelled = false
    const video = videoRef.current
    const canvas = canvasRef.current
    if (!video || !canvas) return

    const stopTracks = () => {
      if (rafRef.current != null) {
        cancelAnimationFrame(rafRef.current)
        rafRef.current = null
      }
      const stream = streamRef.current
      streamRef.current = null
      stream?.getTracks().forEach((track) => track.stop())
      video.srcObject = null
      setRunning(false)
    }

    const tick = () => {
      if (cancelled) return
      const ctx = canvas.getContext("2d", { willReadFrequently: true })
      if (ctx && video.readyState >= HTMLMediaElement.HAVE_CURRENT_DATA) {
        const width = video.videoWidth
        const height = video.videoHeight
        if (width > 0 && height > 0) {
          canvas.width = width
          canvas.height = height
          ctx.drawImage(video, 0, 0, width, height)
          const imageData = ctx.getImageData(0, 0, width, height)
          const code = jsQR(imageData.data, width, height, { inversionAttempts: "dontInvert" })
          if (code?.data) {
            const text = code.data.trim()
            const now = Date.now()
            const samePayloadCooling =
              text === lastPayloadRef.current && now - lastAcceptedAtRef.current < SAME_PAYLOAD_COOLDOWN_MS
            if (text && !samePayloadCooling && now - lastAcceptedAtRef.current >= SCAN_COOLDOWN_MS) {
              lastAcceptedAtRef.current = now
              lastPayloadRef.current = text
              onScanRef.current(text)
            }
          }
        }
      }
      rafRef.current = requestAnimationFrame(tick)
    }

    const start = async () => {
      setCameraError(null)
      onCameraErrorRef.current?.(null)
      try {
        if (!navigator.mediaDevices?.getUserMedia) {
          throw new Error(
            t("gate.cameraUnsupported", {
              fallback: "Trình duyệt không hỗ trợ camera. Dùng chế độ dán mã.",
            }),
          )
        }
        const stream = await navigator.mediaDevices.getUserMedia({
          audio: false,
          video: { facingMode: { ideal: "environment" } },
        })
        if (cancelled) {
          stream.getTracks().forEach((track) => track.stop())
          return
        }
        streamRef.current = stream
        video.srcObject = stream
        await video.play()
        if (cancelled) {
          stopTracks()
          return
        }
        setRunning(true)
        rafRef.current = requestAnimationFrame(tick)
      } catch (err) {
        if (cancelled) return
        const message =
          err instanceof Error
            ? err.message
            : t("gate.cameraDenied", {
                fallback: "Không mở được camera. Cho phép quyền camera hoặc dùng chế độ dán mã.",
              })
        setCameraError(message)
        onCameraErrorRef.current?.(message)
        setRunning(false)
      }
    }

    void start()

    return () => {
      cancelled = true
      stopTracks()
    }
  }, [active, disabled, t])

  return (
    <div className="space-y-2">
      <Typography.Text type="secondary" className="block text-sm">
        {t("gate.scanHint", {
          fallback: "Đưa mã QR trên điện thoại hành khách vào khung hình. Quét xong sẽ gửi quẹt tự động.",
        })}
      </Typography.Text>

      <div className="relative overflow-hidden rounded-lg border border-border bg-black">
        <video
          ref={videoRef}
          className="max-h-[min(55vh,420px)] w-full object-cover"
          muted
          playsInline
          aria-label={t("gate.cameraPreview", { fallback: "Camera quét QR" })}
        />
        <canvas ref={canvasRef} className="hidden" aria-hidden />
      </div>

      {cameraError ? (
        <Alert
          type="warning"
          showIcon
          message={t("gate.cameraErrorTitle", { fallback: "Camera chưa sẵn sàng" })}
          description={cameraError}
        />
      ) : null}

      {running ? (
        <Typography.Text type="secondary" className="text-xs">
          {t("gate.cameraRunning", { fallback: "Đang quét…" })}
        </Typography.Text>
      ) : null}
    </div>
  )
}
