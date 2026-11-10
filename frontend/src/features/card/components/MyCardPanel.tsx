"use client"

import { useEffect, useMemo, useState } from "react"
import { ClockCircleOutlined, CopyOutlined, EyeInvisibleOutlined, EyeOutlined, QrcodeOutlined } from "@ant-design/icons"
import { Alert, Button, Card, QRCode, Spin, Typography } from "antd"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { pickQrTicket } from "../lib/pickQrTicket"
import { productLabel, ticketStatusLabel, ticketStatusNote } from "../../tickets/lib/productLabel"
import { activateAppQr, fetchCurrentQr, listMyFareMedia } from "../../../services/fareMediumService"
import { listMyTickets } from "../../../services/ticketOrderService"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { getWalletBalance } from "../../../services/walletService"
import type { FareMediumDto, QrCodeDto } from "../../../types/fareMedium"
import type { PassengerTicket } from "../../../types/ticket"

const DEFAULT_QR_TTL_SECONDS = 30

function formatVnd(amount: number): string {
  return `${amount.toLocaleString("vi-VN")} ₫`
}

function ttlSecondsFromQr(qr: QrCodeDto): number {
  const issued = Date.parse(qr.issuedAt)
  const expires = Date.parse(qr.expiresAt)
  if (Number.isNaN(issued) || Number.isNaN(expires) || expires <= issued) {
    return DEFAULT_QR_TTL_SECONDS
  }
  return Math.max(1, Math.round((expires - issued) / 1000))
}

function remainingSeconds(expiresAt: string): number {
  const expires = Date.parse(expiresAt)
  if (Number.isNaN(expires)) {
    return 0
  }
  return Math.max(0, Math.ceil((expires - Date.now()) / 1000))
}

function formatWhen(iso: string): string {
  return new Date(iso).toLocaleString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh", hour12: false })
}

function formatCountdown(totalSeconds: number): string {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${minutes.toString().padStart(2, "0")}:${seconds.toString().padStart(2, "0")}`
}

export function MyCardPanel() {
  const { t } = useTranslation()
  const [cards, setCards] = useState<FareMediumDto[]>([])
  const [ownedTransitAccountId, setOwnedTransitAccountId] = useState<string | null>(null)
  const [qr, setQr] = useState<QrCodeDto | null>(null)
  const [loading, setLoading] = useState(true)
  const [activating, setActivating] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [cardsVersion, setCardsVersion] = useState(0)
  const [balanceVnd, setBalanceVnd] = useState<number | null>(null)
  const [balanceVisible, setBalanceVisible] = useState(false)
  const [balanceError, setBalanceError] = useState<string | null>(null)
  const [pass, setPass] = useState<PassengerTicket | null>(null)
  const [ticketError, setTicketError] = useState<string | null>(null)
  const [copyFeedback, setCopyFeedback] = useState<{ type: "success" | "error"; text: string } | null>(null)
  const [ttlSeconds, setTtlSeconds] = useState(DEFAULT_QR_TTL_SECONDS)
  const [secondsToRefresh, setSecondsToRefresh] = useState(DEFAULT_QR_TTL_SECONDS)

  const activeAppQr = useMemo(
    () => cards.find((c) => c.mediumType === "APP_QR" && c.status === "ACTIVE"),
    [cards],
  )
  const transitAccountId =
    ownedTransitAccountId ?? activeAppQr?.transitAccountId ?? cards[0]?.transitAccountId ?? null
  const activeMediumId = activeAppQr?.fareMediumId

  // The account resolves through its own "mine" endpoint (same as BuyTicketFlow/WalletPanel), not from the card
  // list: a passenger who already has a wallet/tickets but has never had a card issued must still see "Kích hoạt
  // thẻ ảo", not "Chưa có tài khoản liên thông" (bug found during UNI-72 UI review — `cards[0]?.transitAccountId`
  // was empty for exactly that passenger, so the activate button never rendered). If that call fails, the card
  // list still loads and the id falls back to the card.
  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const [list, account] = await Promise.all([
          listMyFareMedia(),
          fetchMyTransitAccount().catch(() => null),
        ])
        if (!cancelled) {
          setCards(list)
          setOwnedTransitAccountId(account?.transitAccountId ?? null)
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message || t("card.loadError", { fallback: "Không tải được danh sách thẻ." })
              : t("card.loadError", { fallback: "Không tải được danh sách thẻ." }),
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [t, cardsVersion])

  useEffect(() => {
    if (!transitAccountId) {
      setBalanceVnd(null)
      return
    }
    let cancelled = false
    const loadBalance = async () => {
      setBalanceError(null)
      try {
        const wallet = await getWalletBalance(transitAccountId)
        if (!cancelled) setBalanceVnd(wallet.balanceVnd)
      } catch (err) {
        if (!cancelled) {
          setBalanceVnd(null)
          setBalanceError(
            err instanceof ApiError
              ? err.message || t("card.balanceError", { fallback: "Không tải được số dư ví." })
              : t("card.balanceError", { fallback: "Không tải được số dư ví." }),
          )
        }
      }
    }
    void loadBalance()
    return () => {
      cancelled = true
    }
  }, [t, transitAccountId, cardsVersion])

  useEffect(() => {
    if (!transitAccountId) {
      setPass(null)
      setTicketError(null)
      return
    }
    let cancelled = false
    const loadPass = async () => {
      setTicketError(null)
      try {
        const page = await listMyTickets(0, 100)
        if (!cancelled) setPass(pickQrTicket(page.items, Date.now()))
      } catch (err) {
        if (!cancelled) {
          setPass(null)
          setTicketError(
            err instanceof ApiError
              ? err.message || t("card.ticketLoadError", { fallback: "Không tải được vé. Đang hiện số dư ví." })
              : t("card.ticketLoadError", { fallback: "Không tải được vé. Đang hiện số dư ví." }),
          )
        }
      }
    }
    void loadPass()
    return () => {
      cancelled = true
    }
  }, [t, transitAccountId, cardsVersion])

  useEffect(() => {
    if (!activeMediumId) return
    let cancelled = false
    const timers = { refresh: 0 }
    const refresh = async () => {
      try {
        const next = await fetchCurrentQr(activeMediumId)
        if (cancelled) return
        setQr(next)
        const ttl = ttlSecondsFromQr(next)
        setTtlSeconds(ttl)
        setSecondsToRefresh(remainingSeconds(next.expiresAt))
        const msUntilRefresh = Date.parse(next.expiresAt) - Date.now() - 1000
        timers.refresh = window.setTimeout(() => void refresh(), Math.max(0, msUntilRefresh))
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : t("card.qrError", { fallback: "Không lấy được mã QR." }),
          )
        }
      }
    }
    void refresh()
    const ticker = window.setInterval(() => setSecondsToRefresh((s) => (s > 0 ? s - 1 : 0)), 1000)
    return () => {
      cancelled = true
      window.clearTimeout(timers.refresh)
      window.clearInterval(ticker)
    }
  }, [activeMediumId, t])

  const onActivate = async () => {
    if (!transitAccountId) return
    setActivating(true)
    setError(null)
    try {
      await activateAppQr(transitAccountId)
      setCardsVersion((v) => v + 1)
    } catch (err) {
      setError(
        err instanceof ApiError
          ? err.message
          : t("card.activateError", { fallback: "Không kích hoạt được thẻ ảo." }),
      )
    } finally {
      setActivating(false)
    }
  }

  const passRow =
    pass != null ? (
      <div className="w-full max-w-xs rounded-xl border border-border bg-surface-muted px-4 py-3 text-center">
        <p className="m-0 text-xs font-medium text-text-muted">
          {t("card.passCaption", { fallback: "Vé dùng để quẹt" })}
        </p>
        <p className="m-0 mt-1 text-base font-bold text-text">{productLabel(t, pass.productCode)}</p>
        <p className="m-0 mt-1 text-xs text-text-muted">{ticketStatusLabel(t, pass.status)}</p>
        {pass.status === "ISSUED" ? (
          <p className="m-0 mt-2 text-xs leading-relaxed text-text-muted">{ticketStatusNote(t, "ISSUED")}</p>
        ) : (
          <div className="mt-2 flex flex-col gap-1 text-xs text-text">
            {pass.validFrom ? (
              <p className="m-0">
                <span className="text-text-muted">{t("card.validFrom", { fallback: "Bắt đầu" })}: </span>
                <span className="font-medium tabular-nums">{formatWhen(pass.validFrom)}</span>
              </p>
            ) : null}
            {pass.validTo ? (
              <p className="m-0">
                <span className="text-text-muted">{t("card.validTo", { fallback: "Hết hạn" })}: </span>
                <span className="font-medium tabular-nums">{formatWhen(pass.validTo)}</span>
              </p>
            ) : null}
          </div>
        )}
      </div>
    ) : null

  const balanceRow =
    transitAccountId != null ? (
      <div className="flex w-full max-w-xs items-center justify-between gap-2 rounded-md border border-border bg-surface-muted px-3 py-2">
        <div className="min-w-0">
          <Typography.Text type="secondary" className="block text-xs">
            {t("card.balanceLabel", { fallback: "Số dư ví" })}
          </Typography.Text>
          <Typography.Text className="font-medium tabular-nums text-text">
            {balanceError
              ? "—"
              : balanceVnd == null
                ? "…"
                : balanceVisible
                  ? formatVnd(balanceVnd)
                  : "•••••• ₫"}
          </Typography.Text>
        </div>
        <Button
          type="text"
          aria-label={
            balanceVisible
              ? t("card.hideBalance", { fallback: "Ẩn số dư" })
              : t("card.showBalance", { fallback: "Hiện số dư" })
          }
          icon={balanceVisible ? <EyeInvisibleOutlined /> : <EyeOutlined />}
          onClick={() => setBalanceVisible((v) => !v)}
          disabled={balanceVnd == null && !balanceError}
        />
      </div>
    ) : null

  const fareRow = passRow ?? balanceRow

  return (
    <div className="flex w-full flex-col gap-5">
      <PageHero
        title={t("card.title", { fallback: "Thẻ ảo và mã QR" })}
        subtitle={t("card.subtitle", {
          seconds: ttlSeconds,
          fallback: "QR đổi mỗi {{seconds}} giây. Đưa màn hình ra camera cổng để quẹt lên hoặc quẹt xuống.",
        })}
        icon={QrcodeOutlined}
        chips={[
          t("card.chipRotate", { fallback: "Đổi mã liên tục" }),
          t("card.chipGate", { fallback: "Đưa ra cổng" }),
          t("card.chipSafe", { fallback: "An toàn" }),
        ]}
      />

      {error ? <Alert type="error" showIcon message={error} /> : null}
      {ticketError ? <Alert type="warning" showIcon message={ticketError} /> : null}
      {!pass && balanceError ? <Alert type="warning" showIcon message={balanceError} /> : null}

      <Spin spinning={loading}>
        <Card className="mx-auto w-full max-w-lg rounded-2xl border-border shadow-card">
          {!activeAppQr ? (
            <div className="flex flex-col items-center gap-3 text-center">
              {fareRow}
              <Typography.Text type="secondary">
                {transitAccountId
                  ? t("card.noAppQr", { fallback: "Chưa có thẻ ảo đang dùng. Kích hoạt để nhận mã QR." })
                  : t("card.noAccount", {
                      fallback: "Chưa có tài khoản liên thông. Nạp ví hoặc mua vé trước.",
                    })}
              </Typography.Text>
              {transitAccountId ? (
                <Button type="primary" loading={activating} onClick={() => void onActivate()}>
                  {t("card.activate", { fallback: "Kích hoạt thẻ ảo" })}
                </Button>
              ) : null}
            </div>
          ) : (
            <div className="flex flex-col items-center gap-4">
              {fareRow}
              <Typography.Text>
                {t("card.tokenLast4", { fallback: "Thẻ" })} •••• {activeAppQr.tokenLast4}
              </Typography.Text>
              {qr && activeMediumId ? (
                <>
                  <div
                    className="rounded-2xl p-4"
                    style={{ border: "2px dashed var(--color-primary-border)", backgroundColor: "var(--color-surface)" }}
                  >
                    <QRCode key={activeMediumId} value={qr.qrCode} size={220} bordered={false} />
                  </div>
                  <div
                    className="flex items-center gap-2 rounded-full px-3 py-1"
                    style={{ backgroundColor: "var(--color-primary-soft)", color: "var(--color-primary)" }}
                  >
                    <ClockCircleOutlined aria-hidden />
                    <span className="font-mono text-lg font-bold tabular-nums">
                      {formatCountdown(secondsToRefresh)}
                    </span>
                  </div>
                  <Typography.Text type="secondary" className="text-center text-xs">
                    {t("card.qrHint", {
                      seconds: ttlSeconds,
                      fallback: "QR tự làm mới; hết hạn sau {{seconds}} giây.",
                    })}
                  </Typography.Text>
                  {copyFeedback ? (
                    <Alert type={copyFeedback.type} showIcon title={copyFeedback.text} className="w-full max-w-xs" />
                  ) : null}
                  <Button
                    type="default"
                    icon={<CopyOutlined />}
                    className="w-full max-w-xs"
                    onClick={() => {
                      void navigator.clipboard.writeText(qr.qrCode).then(
                        () => setCopyFeedback({ type: "success", text: t("card.copyQrOk", { fallback: "Đã sao chép mã QR." }) }),
                        () => setCopyFeedback({ type: "error", text: t("card.copyQrFail", { fallback: "Không sao chép được." }) }),
                      )
                    }}
                  >
                    {t("card.copyQr", { fallback: "Sao chép mã cho cổng" })}
                  </Button>
                  <Typography.Paragraph
                    copyable={{ text: qr.qrCode, tooltips: false }}
                    className="!mb-0 max-w-full break-all text-center font-mono text-[10px] text-text-muted"
                  >
                    {t("card.qrPayloadLabel", { fallback: "Chuỗi UP1" })}
                  </Typography.Paragraph>
                </>
              ) : (
                <Spin tip={t("card.loadingQr", { fallback: "Đang tạo QR..." })} />
              )}
            </div>
          )}
        </Card>
      </Spin>
    </div>
  )
}
