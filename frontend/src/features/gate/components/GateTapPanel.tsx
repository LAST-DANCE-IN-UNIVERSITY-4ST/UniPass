"use client"

import { useState } from "react"
import { Alert, Button, Card, Input, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { processTap } from "../../../services/tapService"
import type { GateDirection } from "../../../types/network"
import type { TapResponseDto } from "../../../types/tap"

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

export function GateTapPanel({ context, onTapResult }: GateTapPanelProps) {
  const { t } = useTranslation()
  const [qrCode, setQrCode] = useState("")
  const [deviceSeq, setDeviceSeq] = useState(1)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [lastResult, setLastResult] = useState<TapResponseDto | null>(null)

  const onTap = async () => {
    if (!context || !qrCode.trim()) return
    setSubmitting(true)
    setError(null)
    try {
      const result = await processTap({
        ...context,
        deviceSeq,
        qrCode: qrCode.trim(),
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
      setSubmitting(false)
    }
  }

  return (
    <Card className="border-border shadow-card" title={t("gate.tapTitle", { fallback: "Quẹt thẻ" })}>
      {!context ? (
        <Typography.Text type="secondary">
          {t("gate.tapNeedContext", { fallback: "Chọn đủ ngữ cảnh phía trên trước khi quẹt." })}
        </Typography.Text>
      ) : (
        <div className="space-y-3">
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
          <Typography.Text type="secondary" className="text-xs">
            {t("gate.deviceSeq", { fallback: "Số thứ tự thiết bị" })}: {deviceSeq}
          </Typography.Text>
          <Button type="primary" block loading={submitting} disabled={!qrCode.trim()} onClick={() => void onTap()}>
            {t("gate.tapSubmit", { fallback: "Gửi quẹt" })}
          </Button>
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
              {lastResult.fareAmountVnd != null ? (
                <li>
                  {t("gate.fareAmount", { fallback: "Cước" })}: {lastResult.fareAmountVnd.toLocaleString("vi-VN")} ₫
                </li>
              ) : null}
              {lastResult.balanceVnd != null ? (
                <li>
                  {t("gate.balance", { fallback: "Số dư ví" })}: {lastResult.balanceVnd.toLocaleString("vi-VN")} ₫
                </li>
              ) : null}
            </ul>
          }
        />
      ) : null}
    </Card>
  )
}
