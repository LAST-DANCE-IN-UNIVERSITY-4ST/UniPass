"use client"

import { useEffect, useState } from "react"
import { QRCodeSVG } from "@rc-component/qrcode"
import { Button } from "antd"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { confirmGatewayReturn } from "../../../services/walletService"
import { formatVnd } from "../lib/ledgerLabel"

const QUERY_EVERY_MS = 60_000

export interface ZaloPayScanPanelProps {
  /** `order_url` from ZaloPay. The QR encodes this string and nothing else. */
  orderUrl: string
  appTransId: string
  amountVnd: number
  expiresAt: string
  sandbox: boolean
}

/**
 * The merchant QR screen from ZaloPay's POS template: merchant column, a QR of `order_url`, the remaining time,
 * and the three scan steps. Source: https://developer.zalopay.vn/v2/docs/qrcode/guide.html
 */
export function ZaloPayScanPanel({ orderUrl, appTransId, amountVnd, expiresAt, sandbox }: ZaloPayScanPanelProps) {
  const { t } = useTranslation()
  const [now, setNow] = useState(() => Date.now())
  const remaining = remainingSeconds(expiresAt, now)
  const expired = remaining === 0

  useEffect(() => {
    const tick = window.setInterval(() => setNow(Date.now()), 1_000)
    return () => window.clearInterval(tick)
  }, [])

  useEffect(() => {
    if (expired) return
    let stopped = false
    const ask = async () => {
      try {
        const current = await confirmGatewayReturn(`app_trans_id=${encodeURIComponent(appTransId)}`)
        if (stopped) return
        if (current.status === "SUCCEEDED" || current.status === "FAILED") {
          window.location.assign(`/wallet/topup-result?app_trans_id=${encodeURIComponent(appTransId)}`)
        }
      } catch {
        // The guide says to ask again while the order is still open. The next minute does that.
      }
    }
    const timer = window.setInterval(() => void ask(), QUERY_EVERY_MS)
    return () => {
      stopped = true
      window.clearInterval(timer)
    }
  }, [appTransId, expired])

  return (
    <FormPanel>
      <div className="grid items-center gap-6 p-4 sm:p-5 lg:grid-cols-[11rem_20rem_minmax(0,1fr)]">
        <div className="order-3 flex min-h-36 flex-col items-center justify-center rounded-md bg-surface-muted px-4 py-6 text-center lg:order-1 lg:min-h-64">
          <p className="m-0 text-sm font-semibold text-text">
            {t("wallet.zalopayScanMerchant", { fallback: "UniPass" })}
          </p>
          <p className="m-0 mt-2 text-xl font-semibold tabular-nums text-text">{formatVnd(amountVnd)}</p>
          <p className="m-0 mt-1 text-xs text-text-muted">
            {t("wallet.zalopayScanPurpose", { fallback: "Nạp tiền vào ví" })}
          </p>
          {sandbox ? (
            <p className="m-0 mt-3 text-xs text-text-muted">
              {t("wallet.sandboxNotice", { fallback: "SANDBOX: tiền giả lập qua cổng ZaloPay, không phải tiền thật." })}
            </p>
          ) : null}
        </div>

        <div className="order-1 flex flex-col items-center lg:order-2">
          {expired ? (
            <p className="m-0 max-w-56 text-center text-sm text-text-muted">
              {t("wallet.zalopayScanExpired", { fallback: "Mã QR đã hết hạn. Tạo một lần nạp mới." })}
            </p>
          ) : (
            <div className="w-full max-w-72 bg-surface">
              <QRCodeSVG
                value={orderUrl}
                title={t("wallet.zalopayScanByQr", { fallback: "bằng mã QR" })}
                size={288}
                level="H"
                marginSize={4}
                style={{ width: "100%", height: "auto" }}
              />
            </div>
          )}
          <p className="m-0 mt-3 max-w-56 text-center text-sm text-text-muted">
            {t("wallet.zalopayScanCountdown", { fallback: "Thời gian quét mã QR để thanh toán còn" })}
          </p>
          <p className="m-0 text-lg font-semibold tabular-nums text-info">{clock(remaining)}</p>
          <p className="m-0 mt-2 text-sm font-semibold text-success">
            {expired
              ? t("wallet.zalopayScanExpired", { fallback: "Mã QR đã hết hạn. Tạo một lần nạp mới." })
              : t("wallet.zalopayScanWaiting", { fallback: "Đang chờ thanh toán..." })}
          </p>
        </div>

        <div className="order-2 lg:order-3">
          <h2 className="m-0 flex flex-wrap items-center gap-2 text-lg font-semibold text-text">
            <span>{t("wallet.zalopayScanWith", { fallback: "Thanh toán với" })}</span>
            <ZaloPayWordmark />
            <span>{t("wallet.zalopayScanByQr", { fallback: "bằng mã QR" })}</span>
          </h2>
          <p className="mb-2 mt-4 text-sm font-semibold text-text-muted">
            {t("wallet.zalopayScanGuide", { fallback: "Hướng dẫn thanh toán:" })}
          </p>
          <ul className="m-0 list-disc space-y-2 pl-5 text-sm text-text-muted">
            <li>{t("wallet.zalopayScanStep1", { fallback: "Bước 1: Mở ứng dụng ZaloPay Sandbox" })}</li>
            <li>
              {t("wallet.zalopayScanStep2", { fallback: "Bước 2: Trong app, chọn “Thanh Toán” và quét mã này" })} <ScanMark />
            </li>
            <li>{t("wallet.zalopayScanStep3", { fallback: "Bước 3: Xác nhận thanh toán ở ứng dụng" })}</li>
          </ul>
          <p className="mb-0 mt-3 text-sm text-text">
            {t("wallet.zalopayScanCamera", {
              fallback:
                "Không dùng camera sẵn của điện thoại. Camera đó mở trang cổng và hiện mã ngân hàng, app Sandbox sẽ báo không kết nối được.",
            })}
          </p>
          {expired ? null : (
            <Button
              className="mt-4"
              type="primary"
              href={`/wallet/topup-result?app_trans_id=${encodeURIComponent(appTransId)}`}
            >
              {t("wallet.zalopayScanDone", { fallback: "Tôi đã thanh toán" })}
            </Button>
          )}
        </div>
      </div>
    </FormPanel>
  )
}

/** Zalo in blue, Pay in white on green. Colors are the ZaloPay wordmark, not the UniPass theme. */
function ZaloPayWordmark() {
  return (
    <span className="inline-flex items-center font-bold leading-none" aria-label="ZaloPay">
      <span style={{ color: "#0068ff" }}>Zalo</span>{/* design-tokens-ignore: ZaloPay wordmark from the merchant QR template */}
      <span className="ml-0.5 rounded-sm px-1 py-0.5 text-xs text-text-inverse" style={{ backgroundColor: "#00cf6a" }}>Pay</span>{/* design-tokens-ignore: ZaloPay wordmark from the merchant QR template */}
    </span>
  )
}

function ScanMark() {
  return (
    <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true" className="inline-block align-text-bottom text-text-muted">
      <path
        fill="currentColor"
        d="M4 4h6v2H6v4H4V4zm10 0h6v6h-2V6h-4V4zM4 14h2v4h4v2H4v-6zm14 0h2v6h-6v-2h4v-4zM11 7h2v10h-2V7z"
      />
    </svg>
  )
}

function remainingSeconds(expiresAt: string, now: number): number {
  const end = Date.parse(expiresAt)
  if (Number.isNaN(end)) return 0
  return Math.max(0, Math.floor((end - now) / 1000))
}

function clock(totalSeconds: number): string {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`
}
