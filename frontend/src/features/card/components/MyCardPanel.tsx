"use client"

import { useEffect, useMemo, useRef, useState } from "react"
import Link from "next/link"
import { ClockCircleOutlined, CopyOutlined, EyeInvisibleOutlined, EyeOutlined } from "@ant-design/icons"
import { Alert, App, Button, Card, QRCode, Spin, Tag, Typography } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import { ActiveJourneyCard, TapOutReceiptModal } from "./PassengerJourneyCards"
import { RideDetailModal } from "../../ride/components/RideHistoryList"
import { pickQrTicket } from "../lib/pickQrTicket"
import { productLabel, ticketStatusLabel, ticketStatusNote } from "../../tickets/lib/productLabel"
import { formatLiveCountdown } from "../../tickets/lib/ticketGrouping"
import { listMyEntitlements, myEntitlementEvidenceDownloadUrl } from "../../../services/entitlementService"
import type { EntitlementApplicationDto } from "../../../types/entitlement"
import { qrPassKind, qrPassUnlocked } from "../lib/qrPassGate"
import { activateAppQr, fetchCurrentQr, listMyFareMedia } from "../../../services/fareMediumService"
import { apiBasePath } from "../../../lib/api/apiClient"
import { listMyRides } from "../../../services/rideService"
import { listMyTickets } from "../../../services/ticketOrderService"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { getWalletBalance } from "../../../services/walletService"
import type { FareMediumDto, QrCodeDto } from "../../../types/fareMedium"
import type { RideHistory } from "../../../types/ride"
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


function formatCountdown(totalSeconds: number): string {
  const minutes = Math.floor(totalSeconds / 60)
  const seconds = totalSeconds % 60
  return `${minutes.toString().padStart(2, "0")}:${seconds.toString().padStart(2, "0")}`
}

/** The virtual card: QR that rotates, and the ticket in use, or the wallet balance when the rider holds no ticket (UNI-80 Q5). */
export function MyCardPanel() {
  const [entitlements, setEntitlements] = useState<EntitlementApplicationDto[]>([])
  const unlockKey = useRef<string | null>(null)
  const { t, locale } = useTranslation()
  const { message: toast } = App.useApp()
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
  const [tickets, setTickets] = useState<PassengerTicket[]>([])
  const [nowMs, setNowMs] = useState(() => Date.now())
  const [ticketError, setTicketError] = useState<string | null>(null)
  const [copyFeedback, setCopyFeedback] = useState<{ type: "success" | "error"; text: string } | null>(null)
  const [ttlSeconds, setTtlSeconds] = useState(DEFAULT_QR_TTL_SECONDS)
  const [secondsToRefresh, setSecondsToRefresh] = useState(DEFAULT_QR_TTL_SECONDS)
  const [activeRide, setActiveRide] = useState<RideHistory | null>(null)
  const [completedReceipt, setCompletedReceipt] = useState<RideHistory | null>(null)
  const [detailRide, setDetailRide] = useState<RideHistory | null>(null)
  const seenOpenRideIdRef = useRef<number | null>(null)
  const primedOpenRidesRef = useRef(false)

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
      setTickets([])
      setTicketError(null)
      return
    }
    let cancelled = false
    const loadPass = async () => {
      setTicketError(null)
      try {
        const page = await listMyTickets(0, 100)
        if (!cancelled) setTickets(page.items)
      } catch (err) {
        if (!cancelled) {
          setTickets([])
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

  // The pass remaining time counts down every second, and an expired pass drops off the QR as the second hits zero.
  useEffect(() => {
    const ticker = window.setInterval(() => setNowMs(Date.now()), 1_000)
    return () => window.clearInterval(ticker)
  }, [])

  // Watch the rider's latest rides while the QR is open:
  // 1) Tap-in -> 2.5s green toast + persistent "Đang di chuyển" card (no page redirect).
  // 2) Tap-out -> digital receipt card with final fare, route, stops, distance, and link to history.
  useEffect(() => {
    if (!activeMediumId || !transitAccountId) {
      primedOpenRidesRef.current = false
      seenOpenRideIdRef.current = null
      setActiveRide(null)
      return
    }
    let cancelled = false

    const refreshBalance = () => {
      void getWalletBalance(transitAccountId)
        .then((wallet) => {
          if (!cancelled) setBalanceVnd(wallet.balanceVnd)
        })
        .catch(() => undefined)
    }

    const poll = async () => {
      try {
        const page = await listMyRides(0, 8)
        if (cancelled) return
        const openRide = page.items.find((r) => r.status === "OPEN") ?? null
        const prevOpenId = seenOpenRideIdRef.current
        setDetailRide((current) => (current == null ? current : page.items.find((r) => r.rideId === current.rideId) ?? current))

        if (!primedOpenRidesRef.current) {
          primedOpenRidesRef.current = true
          seenOpenRideIdRef.current = openRide?.rideId ?? null
          setActiveRide(openRide)
          return
        }

        if (openRide != null) {
          setActiveRide(openRide)
          if (openRide.rideId !== prevOpenId) {
            seenOpenRideIdRef.current = openRide.rideId
            if (prevOpenId != null) {
              const closedPrev = page.items.find((r) => r.rideId === prevOpenId && r.status !== "OPEN")
              if (closedPrev) setCompletedReceipt(closedPrev)
            } else {
              setCompletedReceipt(null)
            }
            toast.success({
              content: t("card.tapInToastView", { fallback: "Tap-in thành công · Bấm để xem chi tiết" }),
              duration: 4,
              onClick: () => setDetailRide(openRide),
            })
            refreshBalance()
          }
          return
        }

        // No OPEN ride now: if we were tracking one, it just completed at tap-out.
        setActiveRide(null)
        if (prevOpenId != null) {
          seenOpenRideIdRef.current = null
          const finished = page.items.find((r) => r.rideId === prevOpenId && r.status !== "OPEN") ?? null
          if (finished) {
            setCompletedReceipt(finished)
          }
          refreshBalance()
        }
      } catch {
        // Keep the QR usable if ride history is briefly unavailable.
      }
    }

    void poll()
    // Realtime: the server pushes a "ride" event on the same SSE stream right after a tap commits, so the screen reloads at once.
    // The slower interval is only a safety net when the stream is blocked (proxy) or the browser has no EventSource.
    const source =
      typeof EventSource === "undefined" ? null : new EventSource(`${apiBasePath()}/notifications/stream`, { withCredentials: true })
    if (source) {
      source.addEventListener("ride", () => void poll())
      source.onopen = () => void poll()
    }
    const timer = window.setInterval(() => void poll(), 5_000)
    return () => {
      cancelled = true
      window.clearInterval(timer)
      source?.close()
    }
  }, [activeMediumId, transitAccountId, t, toast])

  useEffect(() => {
    let cancelled = false
    void listMyEntitlements()
      .then((rows) => {
        if (!cancelled) setEntitlements(rows)
      })
      .catch(() => {
        if (!cancelled) setEntitlements([])
      })
    return () => {
      cancelled = true
    }
  }, [cardsVersion])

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

  const pass = pickQrTicket(tickets, nowMs)
  const freeRow = entitlements.find((row) => row.entitlementClass === "FREE" && row.approvalStatus === "APPROVED") ?? null
  const priorityRow = entitlements.find((row) => row.entitlementClass === "PRIORITY" && row.approvalStatus === "APPROVED") ?? null
  const kind = qrPassKind({
    balanceVnd,
    hasPass: pass != null,
    passIsPriority: pass?.riderClass === "PRIORITY",
    freeApproved: freeRow != null,
    priorityApproved: priorityRow != null,
  })
  const unlocked = qrPassUnlocked(kind)
  const portraitRow = kind === "free" ? freeRow : kind === "priority" ? priorityRow : null
  const portrait = portraitRow?.evidenceFiles?.find((file) => file.documentType === "FACE_PHOTO")

  useEffect(() => {
    if (!unlocked || !transitAccountId || activeAppQr || loading) return
    const key = `${transitAccountId}:${kind}:${balanceVnd ?? 0}:${pass?.passengerTicketId ?? ""}`
    if (unlockKey.current === key) return
    unlockKey.current = key
    void onActivate()
  }, [unlocked, transitAccountId, activeAppQr, loading, kind, balanceVnd, pass?.passengerTicketId])

  useEffect(() => {
    if (!qr || typeof navigator === "undefined" || !("wakeLock" in navigator)) return
    let released = false
    let sentinel: { release: () => Promise<void> } | null = null
    void navigator.wakeLock
      .request("screen")
      .then((lock) => {
        if (released) void lock.release()
        else sentinel = lock
      })
      .catch(() => undefined)
    return () => {
      released = true
      void sentinel?.release()
    }
  }, [qr])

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
                <span className="font-medium tabular-nums">{formatDateTime(pass.validFrom)}</span>
              </p>
            ) : null}
            {pass.validTo ? (
              <p className="m-0">
                <span className="text-text-muted">{t("card.validTo", { fallback: "Hết hạn" })}: </span>
                <span className="font-medium tabular-nums">{formatDateTime(pass.validTo)}</span>
              </p>
            ) : null}
            {pass.status === "ACTIVE" && pass.validTo ? (
              <p className="m-0 font-semibold text-primary">
                {t("ticket.countdownLabel", { fallback: "Còn lại" })}:{" "}
                <span className="tabular-nums">{formatLiveCountdown(t, pass.validTo, nowMs)}</span>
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
    <div className="flex w-full flex-col gap-3 sm:gap-5">
      {error ? <Alert type="error" showIcon message={error} /> : null}
      {ticketError ? <Alert type="warning" showIcon message={ticketError} /> : null}
      {!pass && balanceError ? <Alert type="warning" showIcon message={balanceError} /> : null}

      <TapOutReceiptModal ride={completedReceipt} onClose={() => setCompletedReceipt(null)} />
      <RideDetailModal
        ride={detailRide}
        tag={locale === "en" ? "en-GB" : "vi-VN"}
        t={t}
        onClose={() => setDetailRide(null)}
      />

      <Spin spinning={loading}>
        <Card className="mx-auto w-full max-w-lg rounded-xl border-border shadow-card sm:rounded-2xl [&_.ant-card-body]:p-3 sm:[&_.ant-card-body]:p-6">
          {!activeAppQr ? (
            <div className="flex flex-col items-center gap-3 text-center">
              {fareRow}
              <Typography.Text type="secondary" className="text-sm">
                {transitAccountId
                  ? t("card.noAppQr", { fallback: "Chưa có thẻ ảo đang dùng. Kích hoạt để nhận mã QR." })
                  : t("card.noAccount", {
                      fallback: "Chưa có tài khoản liên thông. Nạp ví hoặc mua vé trước.",
                    })}
              </Typography.Text>
              {transitAccountId && !unlocked && kind === "priorityLocked" ? (
                <div className="flex w-full max-w-xs flex-col gap-3 rounded-2xl border border-border bg-surface-muted p-4 text-center opacity-80">
                  <p className="m-0 text-base font-bold text-text">
                    {t("ticket.priorityLockedTitle", { fallback: "Đã xác nhận ưu tiên. Mua vé giá giảm để mở mã QR" })}
                  </p>
                  <Link href="/home#buy">
                    <Button type="primary" block>
                      {t("ticket.buyAnother", { fallback: "Mua vé" })}
                    </Button>
                  </Link>
                </div>
              ) : null}
              {transitAccountId && !unlocked && kind === "locked" ? (
                <div className="flex w-full max-w-xs flex-col gap-3 rounded-2xl border border-border bg-surface-muted p-4 text-center opacity-80">
                  <p className="m-0 text-base font-bold text-text">
                    {t("ticket.qrLockedTitle", { fallback: "Mua vé hoặc nạp tiền để mở mã QR" })}
                  </p>
                  <p className="m-0 text-sm text-text-muted">
                    {t("ticket.qrLockedBody", {
                      fallback: "Chỉ vé lượt dùng được ngay. Vé ngày, vé tuần và vé tháng cần căn cước đã xác thực và ảnh khuôn mặt.",
                    })}
                  </p>
                  <Link href="/wallet?tab=topup">
                    <Button type="primary" block>
                      {t("ticket.singleRide", { fallback: "Vé lượt" })}
                    </Button>
                  </Link>
                  <Link href="/home#buy">
                    <Button block>{t("ticket.buyAnother", { fallback: "Mua vé" })}</Button>
                  </Link>
                </div>
              ) : null}
              {transitAccountId && unlocked && !activeAppQr ? (
                <Button type="primary" block className="max-w-xs" loading={activating} onClick={() => void onActivate()}>
                  {t("card.activate", { fallback: "Kích hoạt thẻ ảo" })}
                </Button>
              ) : null}
            </div>
          ) : (
            <div className="flex flex-col items-center gap-3 sm:gap-4">
              {fareRow}
              {kind === "free" ? (
                <Tag color="success" className="m-0">{t("ticket.freeBadge", { fallback: "Vé miễn phí đang hiệu lực" })}</Tag>
              ) : null}
              {kind === "priority" ? (
                <Tag color="success" className="m-0">{t("ticket.priorityBadge", { fallback: "Vé ưu tiên" })}</Tag>
              ) : null}
              {portrait && portraitRow ? (
                // eslint-disable-next-line @next/next/no-img-element
                <img
                  src={myEntitlementEvidenceDownloadUrl(portraitRow.passengerEntitlementId, portrait.evidenceId)}
                  alt={t("entitlement.proofFace", { fallback: "Ảnh khuôn mặt" })}
                  className="h-16 w-16 rounded-full border border-border object-cover"
                />
              ) : null}
              {activeRide ? (
                <ActiveJourneyCard ride={activeRide} onOpenDetail={() => setDetailRide(activeRide)} />
              ) : (
                <Tag color="success" className="m-0">
                  {t("card.readyToScan", { fallback: "Sẵn sàng quét tại máy AFC" })}
                </Tag>
              )}
              <Typography.Text className="text-sm">
                {t("card.tokenLast4", { fallback: "Thẻ" })} •••• {activeAppQr.tokenLast4}
              </Typography.Text>
              {qr && activeMediumId ? (
                <>
                  <div
                    className="rounded-xl p-3 sm:rounded-2xl sm:p-4"
                    style={{ border: "2px dashed var(--color-primary-border)", backgroundColor: "var(--color-surface)" }}
                  >
                    <QRCode key={activeMediumId} value={qr.qrCode} size={200} bordered={false} />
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
                </>
              ) : (
                <Spin description={t("card.loadingQr", { fallback: "Đang tạo QR..." })} />
              )}
            </div>
          )}
        </Card>
      </Spin>
    </div>
  )
}
