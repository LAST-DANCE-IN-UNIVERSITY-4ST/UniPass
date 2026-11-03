"use client"

import { Alert, Spin } from "antd"
import { QRCodeSVG } from "qrcode.react"
import { useEffect, useRef, useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchCurrentQr } from "../../../services/fareMediumService"

const REFRESH_INTERVAL_MS = 30_000

export interface QrDisplayProps {
  fareMediumId: string
}

/** T16b: the virtual card's 30-second QR. Draws exactly the server's signed string; fetches a fresh one every 30s. */
export function QrDisplay({ fareMediumId }: QrDisplayProps) {
  const { t } = useTranslation()
  const [qrCode, setQrCode] = useState<string | null>(null)
  const [error, setError] = useState(false)
  const intervalRef = useRef<ReturnType<typeof setInterval> | null>(null)

  useEffect(() => {
    let cancelled = false
    const refresh = () => {
      fetchCurrentQr(fareMediumId)
        .then((qr) => {
          if (!cancelled) {
            setQrCode(qr.qrCode)
            setError(false)
          }
        })
        .catch(() => {
          if (!cancelled) setError(true)
        })
    }
    refresh()
    intervalRef.current = setInterval(refresh, REFRESH_INTERVAL_MS)
    return () => {
      cancelled = true
      if (intervalRef.current) clearInterval(intervalRef.current)
    }
  }, [fareMediumId])

  if (error) {
    return <Alert type="error" showIcon message={t("ticket.genericError", { fallback: "Có lỗi xảy ra, vui lòng thử lại" })} />
  }

  if (!qrCode) {
    return (
      <div className="flex justify-center p-10">
        <Spin />
      </div>
    )
  }

  return (
    <div className="flex flex-col items-center gap-3">
      <div className="rounded-xl bg-surface p-4 shadow-card">
        <QRCodeSVG value={qrCode} size={220} />
      </div>
      <p className="text-sm text-text-muted text-center max-w-xs">{t("card.qrHint", { fallback: "Đưa mã này cho cổng soát vé. Mã tự đổi mỗi 30 giây." })}</p>
    </div>
  )
}
