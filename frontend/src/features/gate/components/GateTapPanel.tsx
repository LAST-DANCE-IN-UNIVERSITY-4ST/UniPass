"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { Alert, Button, Card, Input, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { processTap } from "../../../services/tapService"
import type { GateDirection } from "../../../types/network"
import type { TapResponseDto } from "../../../types/tap"
import {
  parseInsufficientBalanceData,
  type InsufficientBalanceData,
} from "../lib/insufficientBalance"
import { nextDeviceSeq } from "../lib/deviceSeq"
import { QrCameraScanner } from "./QrCameraScanner"

export type GateTapContextLabels = {
  routeLabel: string
  stopLabel: string
  deviceLabel: string
  mode?: "BUS" | "METRO" | "BRT" | string
}

type GateTapContext = {
  /** A gate at a stop sends the route and the stop; a bus reader sends the GPS fix instead (UNI-90 U4). */
  routeId?: number
  stopId?: number
  lat?: number
  lng?: number
  direction: GateDirection
  deviceId: number
  routeDirection?: "OUT" | "IN"
}

type GateTapPanelProps = {
  context: GateTapContext | null
  contextLabels?: GateTapContextLabels | null
  onTapFeedback?: (result: TapResponseDto, direction: GateDirection, labels: GateTapContextLabels | null) => void
  /** Replaces the previous result card (e.g. tap-out success) with an error card in the result column. */
  onTapError?: (
    message: string,
    direction: GateDirection,
    labels: GateTapContextLabels | null,
    insufficient: InsufficientBalanceData | null,
  ) => void
  /** Compact card without outer title — used in the split scan | result layout. */
  embedded?: boolean
}

type InputMode = "camera" | "paste"

/** Ignore the same QR briefly after any tap so a still camera frame does not open a new BOARD right after ALIGHT. */
const SAME_QR_LOCK_MS = 3500

export function GateTapPanel({
  context,
  contextLabels = null,
  onTapFeedback,
  onTapError,
  embedded = false,
}: GateTapPanelProps) {
  const { t } = useTranslation()
  const [inputMode, setInputMode] = useState<InputMode>("camera")
  const [qrCode, setQrCode] = useState("")
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const inFlightRef = useRef(false)
  const labelsRef = useRef(contextLabels)
  // The number of the tap in flight. It stays the same after a failed attempt, so a resend is the same tap to the server and is
  // never charged twice; it changes only after a success (UNI-89 Q18, review F1; docs/database/07-afc-events-rides.md).
  // It belongs to one tap only: the same QR, direction, device, route and stop. Another passenger never takes it over, because the
  // server answers a repeated (device, number, day) with the first result, so a taken-over number would hand A's answer to B.
  const pendingSeqRef = useRef<{ seq: number; key: string } | null>(null)
  const lastSubmittedQrRef = useRef<{ qr: string; at: number; direction: GateDirection } | null>(null)

  useEffect(() => {
    labelsRef.current = contextLabels
  }, [contextLabels])

  const submitQr = useCallback(
    async (raw: string) => {
      const trimmed = raw.trim()
      if (!context || !trimmed || inFlightRef.current) return
      const last = lastSubmittedQrRef.current
      if (last && last.qr === trimmed && Date.now() - last.at < SAME_QR_LOCK_MS) {
        return
      }
      inFlightRef.current = true
      setSubmitting(true)
      setError(null)
      setQrCode(trimmed)
      // A new number comes from the clock, so a reloaded page never repeats an old one (UNI-89 Q18).
      const key = `${trimmed}|${context.direction}|${context.deviceId}|${context.routeId ?? ""}|${context.stopId ?? ""}|${context.lat ?? ""},${context.lng ?? ""}|${context.routeDirection ?? ""}`
      const pending = pendingSeqRef.current
      const seq = pending && pending.key === key ? pending.seq : nextDeviceSeq()
      pendingSeqRef.current = { seq, key }
      try {
        const result = await processTap({
          ...context,
          deviceSeq: seq,
          qrCode: trimmed,
        })
        lastSubmittedQrRef.current = { qr: trimmed, at: Date.now(), direction: context.direction }
        pendingSeqRef.current = null
        setError(null)
        onTapFeedback?.(result, context.direction, labelsRef.current)
      } catch (err) {
        lastSubmittedQrRef.current = { qr: trimmed, at: Date.now(), direction: context.direction }
        const message =
          err instanceof ApiError
            ? err.message || t("gate.tapError", { fallback: "Quẹt thất bại." })
            : t("gate.tapError", { fallback: "Quẹt thất bại." })
        const insufficient =
          err instanceof ApiError ? parseInsufficientBalanceData(err.data) : null
        // Prefer the shared result column (replaces prior tap-out success); keep local Alert only if parent has no handler.
        if (onTapError) {
          setError(null)
          onTapError(message, context.direction, labelsRef.current, insufficient)
        } else {
          setError(message)
        }
      } finally {
        inFlightRef.current = false
        setSubmitting(false)
      }
    },
    [context, onTapFeedback, onTapError, t],
  )

  const onCameraScan = useCallback(
    (raw: string) => {
      void submitQr(raw)
    },
    [submitQr],
  )

  const onCameraError = useCallback((message: string | null) => {
    if (message) setInputMode("paste")
  }, [])

  const body = !context ? (
    <Typography.Text type="secondary">
      {t("gate.tapNeedContext", { fallback: "Chọn đủ ngữ cảnh phía trên trước khi quẹt." })}
    </Typography.Text>
  ) : (
    <div className="space-y-3">
      {inputMode === "camera" ? (
        <>
          <QrCameraScanner
            active={!submitting}
            disabled={submitting}
            onScan={onCameraScan}
            onCameraError={onCameraError}
          />
          <Button type="link" className="px-0" onClick={() => setInputMode("paste")}>
            {t("gate.usePaste", { fallback: "Dán mã" })}
          </Button>
        </>
      ) : (
        <>
          <div>
            <Typography.Text className="mb-1 block text-sm">
              {t("gate.qrInput", { fallback: "Mã QR hành khách" })}
            </Typography.Text>
            <Input.TextArea
              rows={2}
              value={qrCode}
              onChange={(e) => setQrCode(e.target.value)}
              placeholder={t("gate.qrPlaceholder", { fallback: "Dán mã QR từ màn Thẻ của tôi" })}
              aria-label={t("gate.qrInput", { fallback: "Mã QR hành khách" })}
            />
          </div>
          <Button type="primary" block loading={submitting} disabled={!qrCode.trim()} onClick={() => void submitQr(qrCode)}>
            {t("gate.tapSubmit", { fallback: "Gửi quẹt" })}
          </Button>
          <Button type="link" className="px-0" onClick={() => setInputMode("camera")}>
            {t("gate.useCamera", { fallback: "Dùng camera" })}
          </Button>
        </>
      )}

    </div>
  )

  return (
    <Card
      className="border-border shadow-card h-full"
      title={embedded ? undefined : t("gate.tapTitle", { fallback: "Quẹt thẻ" })}
      size={embedded ? "small" : "default"}
    >
      {body}
      {error ? <Alert className="mt-3" type="error" showIcon message={error} /> : null}
    </Card>
  )
}
