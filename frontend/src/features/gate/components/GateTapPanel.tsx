"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { Alert, Button, Card, Input, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { processTap } from "../../../services/tapService"
import type { GateDirection } from "../../../types/network"
import type { TapResponseDto } from "../../../types/tap"
import { QrCameraScanner } from "./QrCameraScanner"

type GateTapContext = {
  routeId: number
  stopId: number
  direction: GateDirection
  deviceId: number
}

type GateTapPanelProps = {
  context: GateTapContext | null
  onTapResult?: (result: TapResponseDto, direction: GateDirection) => void
}

type InputMode = "camera" | "paste"

export function GateTapPanel({ context, onTapResult }: GateTapPanelProps) {
  const { t } = useTranslation()
  const [inputMode, setInputMode] = useState<InputMode>("camera")
  const [qrCode, setQrCode] = useState("")
  const [deviceSeq, setDeviceSeq] = useState(1)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [lastResult, setLastResult] = useState<TapResponseDto | null>(null)
  const inFlightRef = useRef(false)
  const deviceSeqRef = useRef(deviceSeq)
  useEffect(() => {
    deviceSeqRef.current = deviceSeq
  }, [deviceSeq])

  const submitQr = useCallback(
    async (raw: string) => {
      if (!context || !raw.trim() || inFlightRef.current) return
      inFlightRef.current = true
      setSubmitting(true)
      setError(null)
      setQrCode(raw.trim())
      const seq = deviceSeqRef.current
      try {
        const result = await processTap({
          ...context,
          deviceSeq: seq,
          qrCode: raw.trim(),
        })
        setLastResult(result)
        setDeviceSeq((s) => s + 1)
        if (result.allowed) {
          onTapResult?.(result, context.direction)
        }
      } catch (err) {
        setLastResult(null)
        setError(
          err instanceof ApiError
            ? err.message || t("gate.tapError", { fallback: "Quẹt thất bại." })
            : t("gate.tapError", { fallback: "Quẹt thất bại." }),
        )
      } finally {
        inFlightRef.current = false
        setSubmitting(false)
      }
    },
    [context, onTapResult, t],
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

  return (
    <Card className="border-border shadow-card" title={t("gate.tapTitle", { fallback: "Quẹt thẻ" })}>
      {!context ? (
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

          <Typography.Text type="secondary" className="text-xs">
            {t("gate.deviceSeq", { fallback: "Số thứ tự thiết bị" })}: {deviceSeq}
          </Typography.Text>
        </div>
      )}

      {error ? <Alert className="mt-3" type="error" showIcon message={error} /> : null}

      {lastResult ? (
        <Alert
          className="mt-3"
          type={lastResult.allowed ? "success" : "warning"}
          showIcon
          message={
            lastResult.allowed
              ? t("gate.tapSuccess", { fallback: "Quẹt thành công" })
              : t("gate.tapDenied", { fallback: "Quẹt bị từ chối" })
          }
          description={
            <ul className="m-0 list-none space-y-1 p-0 text-sm">
              {lastResult.rideId != null ? (
                <li>
                  {t("gate.rideId", { fallback: "Mã chuyến" })}: {lastResult.rideId}
                </li>
              ) : null}
              {lastResult.rideStatus === "OPEN" && lastResult.fareAmountVnd != null ? (
                <li>
                  {t("gate.heldAmount", { fallback: "Đã giữ (đến cuối tuyến)" })}:{" "}
                  {lastResult.fareAmountVnd.toLocaleString("vi-VN")} ₫
                </li>
              ) : null}
              {lastResult.rideStatus === "COMPLETED" && lastResult.fareAmountVnd != null ? (
                <li>
                  {t("gate.tripFare", { fallback: "Phí chuyến" })}:{" "}
                  {lastResult.fareAmountVnd.toLocaleString("vi-VN")} ₫
                </li>
              ) : null}
              {lastResult.rideStatus === "COMPLETED" &&
              lastResult.releasedAmountVnd != null &&
              lastResult.releasedAmountVnd > 0 ? (
                <li>
                  {t("gate.releasedAmount", { fallback: "Đã hoàn (không đi hết tuyến)" })}:{" "}
                  {lastResult.releasedAmountVnd.toLocaleString("vi-VN")} ₫
                </li>
              ) : null}
              {lastResult.balanceVnd != null ? (
                <li>
                  {t("gate.balance", { fallback: "Số dư ví" })}:{" "}
                  {lastResult.balanceVnd.toLocaleString("vi-VN")} ₫
                </li>
              ) : null}
            </ul>
          }
        />
      ) : null}
    </Card>
  )
}
