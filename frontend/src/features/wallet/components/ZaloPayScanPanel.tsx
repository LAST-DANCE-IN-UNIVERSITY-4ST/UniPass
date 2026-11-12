"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { QRCodeSVG } from "@rc-component/qrcode"
import { CopyOutlined } from "@ant-design/icons"
import { Alert, Button, Collapse } from "antd"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { confirmGatewayReturn, getWalletBalance } from "../../../services/walletService"
import type { PaymentStatus, WalletBalanceDto } from "../../../types/wallet"
import { formatVnd } from "../lib/ledgerLabel"
import { countdownTone, formatClock, nextPollDelayMs, panelState, remainingSeconds, shortOrderCode } from "../lib/topUpFlow"
import { watchTopUp } from "../lib/topUpSocket"
import { TopUpOutcome } from "./TopUpOutcome"
import { TopUpReceipt } from "./TopUpReceipt"


const TONE_CLASS = {
  normal: "text-info",
  warning: "text-warning",
  ended: "text-text-muted",
} as const

export interface ZaloPayScanPanelProps {
  /** `order_url` from ZaloPay. The QR encodes this string and nothing else. */
  orderUrl: string
  appTransId: string
  amountVnd: number
  expiresAt: string
  sandbox: boolean
  /** "Tạo mã mới": the parent asks for the PIN again and makes a new order for this amount (UNI-83 Q4). */
  onRestart: (amountVnd: number) => void
  /** "Quay lại ví": the order stays open until its window ends and shows in the pending list (UNI-83 Q5, Q6). */
  onBack: () => void
  /** The wallet was credited: the parent refreshes the balance and the statement. */
  onCredited?: (posted: WalletBalanceDto) => void
  /** "Về ví" after the screen closed: the parent shows the wallet statement. */
  onDone?: () => void
}

/**
 * The merchant QR screen after ZaloPay's POS template, with the result shown in the same screen (UNI-83 Q3): waiting,
 * paid, failed or expired. There is no cancel button: ZaloPay has no cancel call, the order ends by itself (Q6).
 * Source: https://developer.zalopay.vn/v2/docs/qrcode/guide.html
 */
export function ZaloPayScanPanel({
  orderUrl,
  appTransId,
  amountVnd,
  expiresAt,
  sandbox,
  onRestart,
  onBack,
  onCredited,
  onDone,
}: ZaloPayScanPanelProps) {
  const { t } = useTranslation()
  const [now, setNow] = useState(() => Date.now())
  const [status, setStatus] = useState<PaymentStatus>("PENDING")
  const [paidAt, setPaidAt] = useState<string | null>(null)
  const [balance, setBalance] = useState<WalletBalanceDto | null>(null)
  const [checking, setChecking] = useState(false)
  const [notYet, setNotYet] = useState(false)
  const [copied, setCopied] = useState<"ok" | "fail" | null>(null)
  const [showReceipt, setShowReceipt] = useState(false)
  // True while the WebSocket is open and watching this order; the slow safety read then runs every 15 seconds (UNI-83 W3).
  const [socketUp, setSocketUp] = useState(false)
  const credited = useRef(false)

  const state = panelState(status, expiresAt, now)
  const remaining = remainingSeconds(expiresAt, now)

  useEffect(() => {
    const tick = window.setInterval(() => setNow(Date.now()), 1_000)
    return () => window.clearInterval(tick)
  }, [])

  // Asks the server for the real outcome. A paid answer loads the new balance once and tells the parent.
  const check = useCallback(async (fresh = false): Promise<PaymentStatus | null> => {
    setChecking(true)
    try {
      const current = await confirmGatewayReturn(`app_trans_id=${encodeURIComponent(appTransId)}`, fresh)
      setStatus(current.status)
      if (current.status === "SUCCEEDED" && !credited.current) {
        credited.current = true
        setPaidAt(current.paidAt ?? null)
        try {
          const account = await fetchMyTransitAccount()
          const latest = await getWalletBalance(account.transitAccountId)
          const posted = { ...latest, postedAmountVnd: current.amountVnd }
          setBalance(posted)
          onCredited?.(posted)
        } catch {
          // The credit is real; the balance line just stays out until the rider opens the wallet.
        }
      }
      return current.status
    } catch {
      return null
    } finally {
      setChecking(false)
    }
  }, [appTransId, onCredited])

  // Reads the status every few seconds while the code is open, so the result shows by itself. The reads are answered from
  // our database; the server asks ZaloPay at most once per 10 seconds per order, and a callback or the background check
  // may already have credited it. A hidden tab stops reading and reads at once when it is shown again.
  useEffect(() => {
    if (state !== "waiting") return
    return watchTopUp(appTransId, { onNudge: () => void check(), onState: setSocketUp })
  }, [state, appTransId, check])

  const socketUpRef = useRef(false)
  useEffect(() => {
    socketUpRef.current = socketUp
  }, [socketUp])

  useEffect(() => {
    if (state !== "waiting") return
    const openedAt = Date.now()
    let timer = 0
    let stopped = false
    const schedule = () => {
      timer = window.setTimeout(() => {
        if (stopped) return
        if (document.visibilityState === "visible") void check()
        schedule()
      }, nextPollDelayMs(Date.now() - openedAt, socketUpRef.current))
    }
    const onVisible = () => {
      if (document.visibilityState === "visible") void check()
    }
    document.addEventListener("visibilitychange", onVisible)
    schedule()
    return () => {
      stopped = true
      window.clearTimeout(timer)
      document.removeEventListener("visibilitychange", onVisible)
    }
  }, [state, check])

  // One last query when the window ends: a payment made in the final seconds is still credited by the server.
  const closing = useRef(false)
  useEffect(() => {
    if (state !== "expired" || closing.current) return
    closing.current = true
    void check()
  }, [state, check])

  const payNow = async () => {
    setNotYet(false)
    const result = await check(true)
    if (result === "PENDING") setNotYet(true)
  }

  const copyOrderCode = () => {
    void navigator.clipboard.writeText(appTransId).then(
      () => setCopied("ok"),
      () => setCopied("fail"),
    )
  }

  if (state === "paid" || state === "failed" || state === "expired") {
    return (
      <FormPanel>
        <TopUpOutcome
          kind={state}
          amountVnd={amountVnd}
          appTransId={appTransId}
          paidAt={paidAt}
          balanceVnd={balance?.balanceVnd ?? null}
          sandbox={sandbox}
          onBackToWallet={() => {
            onBack()
            onDone?.()
          }}
          onTopUpMore={onBack}
          onReceipt={balance ? () => setShowReceipt(true) : undefined}
          onRestart={() => onRestart(amountVnd)}
        />
        {showReceipt && balance ? (
          <TopUpReceipt
            posted={balance}
            sandbox={sandbox}
            reference={appTransId}
            paidAt={paidAt}
            balanceIsCurrent
            onClose={() => setShowReceipt(false)}
          />
        ) : null}
      </FormPanel>
    )
  }

  return (
    <FormPanel>
      <div className="p-4 sm:p-5">
        {sandbox ? (
          <Alert
            type="info"
            showIcon
            title={t("wallet.sandboxNotice", { fallback: "SANDBOX: tiền giả lập qua cổng ZaloPay, không phải tiền thật." })}
            className="mb-4"
          />
        ) : null}
        <div className="grid gap-6 lg:grid-cols-[minmax(0,19rem)_minmax(0,1fr)] lg:items-start">
          <div className="flex flex-col items-center text-center">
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
            <p className="m-0 mt-3 text-2xl font-bold tabular-nums text-text">{formatVnd(amountVnd)}</p>
            <p className="m-0 text-xs text-text-muted">{t("wallet.zalopayScanPurpose", { fallback: "Nạp tiền vào ví" })}</p>
            <p className="m-0 mt-3 max-w-64 text-sm text-text-muted">
              {t("wallet.zalopayScanCountdown", { fallback: "Thời gian quét mã QR để thanh toán còn" })}
            </p>
            <p className={`m-0 text-xl font-semibold tabular-nums ${TONE_CLASS[countdownTone(remaining)]}`} role="timer" aria-live="off">
              {formatClock(remaining)}
            </p>
            <p className="m-0 mt-1 text-sm font-semibold text-success" aria-live="polite">
              {notYet
                ? t("wallet.scan.notYet", { fallback: "Chưa thấy thanh toán. Thử lại sau vài giây." })
                : t("wallet.zalopayScanWaiting", { fallback: "Đang chờ thanh toán..." })}
            </p>
            <div className="mt-2 flex items-center gap-1 text-xs text-text-muted">
              <span>{t("wallet.result.orderCodeLabel", { fallback: "Mã giao dịch" })}:</span>
              <OrderCode value={appTransId} copied={copied} onCopy={copyOrderCode} />
            </div>
          </div>

          <div>
            <h2 className="m-0 flex flex-wrap items-center gap-2 text-lg font-semibold text-text">
              <span>{t("wallet.zalopayScanWith", { fallback: "Thanh toán với" })}</span>
              <ZaloPayWordmark />
              <span>{t("wallet.zalopayScanByQr", { fallback: "bằng mã QR" })}</span>
            </h2>
            <p className="mb-2 mt-4 text-sm font-semibold text-text-muted">
              {t("wallet.zalopayScanGuide", { fallback: "Hướng dẫn thanh toán:" })}
            </p>
            <ol className="m-0 list-decimal space-y-2 pl-5 text-sm text-text-muted">
              <li>{t("wallet.zalopayScanStep1", { fallback: "Bước 1: Mở ứng dụng ZaloPay Sandbox" })}</li>
              <li>
                {t("wallet.zalopayScanStep2", { fallback: "Bước 2: Trong app, chọn “Thanh Toán” và quét mã này" })} <ScanMark />
              </li>
              <li>{t("wallet.zalopayScanStep3", { fallback: "Bước 3: Xác nhận thanh toán ở ứng dụng" })}</li>
            </ol>
            <p className="mb-0 mt-3 text-sm text-text">
              {t("wallet.scan.screenshotHint", {
                fallback:
                  "Đang cầm điện thoại này? Chụp màn hình mã QR rồi quét ảnh trong app. Đừng dùng camera sẵn của điện thoại: camera đó mở trang cổng và hiện mã ngân hàng.",
              })}
            </p>
            {sandbox ? (
              <Collapse
                className="mt-4"
                size="small"
                items={[
                  {
                    key: "sandbox",
                    label: t("wallet.scan.sandboxHelpTitle", { fallback: "Lần đầu dùng ZaloPay Sandbox?" }),
                    children: (
                      <ul className="m-0 list-disc space-y-1 pl-5 text-sm text-text-muted">
                        <li>{t("wallet.scan.sandboxHelp1", { fallback: "Cài app ZaloPay Sandbox từ trang developers.zalopay.vn, không dùng app ZaloPay thật." })}</li>
                        <li>{t("wallet.scan.sandboxHelp2", { fallback: "Đăng nhập bằng số điện thoại; mã OTP mặc định theo trang ví thử của ZaloPay là 111111." })}</li>
                        <li>{t("wallet.scan.sandboxHelp3", { fallback: "Định danh trong app, rồi nạp tiền thử ở mục Deposit trước khi quét, vì ví mới chưa có số dư." })}</li>
                      </ul>
                    ),
                  },
                ]}
              />
            ) : null}
            <div className="mt-4 flex flex-wrap gap-2">
              <Button type="primary" loading={checking} onClick={() => void payNow()}>
                {t("wallet.zalopayScanDone", { fallback: "Tôi đã thanh toán" })}
              </Button>
              <Button onClick={onBack}>{t("wallet.scan.backToWallet", { fallback: "Về ví" })}</Button>
            </div>
            <p className="mb-0 mt-2 text-xs text-text-muted">
              {t("wallet.scan.keepOpenHint", {
                fallback: "Rời màn này thì đơn vẫn giữ đến hết giờ; bạn tiếp tục được từ mục Đơn nạp đang chờ.",
              })}
            </p>
          </div>
        </div>
      </div>
    </FormPanel>
  )
}

function OrderCode({ value, copied, onCopy }: { value: string; copied: "ok" | "fail" | null; onCopy: () => void }) {
  const { t } = useTranslation()
  return (
    <span className="inline-flex items-center gap-1">
      <code className="font-mono text-xs">{shortOrderCode(value)}</code>
      <Button
        size="small"
        type="text"
        aria-label={t("wallet.scan.copyCode", { fallback: "Sao chép mã giao dịch" })}
        icon={<CopyOutlined />}
        onClick={onCopy}
      />
      {copied === "ok" ? <span className="text-xs text-success">{t("wallet.scan.copied", { fallback: "Đã sao chép" })}</span> : null}
      {copied === "fail" ? <span className="text-xs text-danger">{t("wallet.scan.copyFailed", { fallback: "Không sao chép được" })}</span> : null}
    </span>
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
