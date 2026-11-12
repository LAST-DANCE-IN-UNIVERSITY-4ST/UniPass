import * as Clipboard from "expo-clipboard"
import { useLocalSearchParams, useRouter } from "expo-router"
import { useCallback, useEffect, useRef, useState } from "react"
import { AppState, StyleSheet, View } from "react-native"
import QRCode from "react-native-qrcode-svg"
import { AlertBox, Button, Card, Icon, Screen, Skeleton, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { fetchMyTransitAccount } from "../../services/transitAccountService"
import { confirmGatewayReturn, getWalletBalance, listPendingTopUps } from "../../services/walletService"
import { colors, radius } from "../../theme/tokens"
import type { PaymentStatus, TopUpReturnDto, WalletBalanceDto } from "../../types/wallet"
import { useNow } from "../home/useNow"
import { formatVnd } from "./lib/ledgerLabel"
import { shareReceipt } from "./lib/shareReceipt"
import { countdownTone, formatClock, nextPollDelayMs, panelState, remainingSeconds, shortOrderCode } from "./lib/topUpFlow"
import { watchTopUp } from "./lib/topUpSocket"
import { TopUpOutcome } from "./TopUpOutcome"

const TONE_COLOR = { normal: colors.info, warning: colors.warning, ended: colors.textMuted } as const

/**
 * The ZaloPay QR screen of the app, after the web's: the code, the amount, the countdown, the steps, and the result in the same
 * screen (waiting, paid, failed, expired). The result is pushed over the WebSocket the moment it is stored; a slow status read is the
 * safety net (every 15 seconds with the socket, 3 to 5 seconds without). There is no cancel button: the order ends by itself.
 * UNI-83 Q3–Q9, W1–W5.
 */
export function PayScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const params = useLocalSearchParams<{ appTransId: string }>()
  const appTransId = String(params.appTransId ?? "")
  // Nothing but the order code comes from the link. The QR, the amount, the expiry and the sandbox flag come from the rider's
  // own open top-ups (an owner-scoped call), so a crafted link cannot show another QR or amount; an order that is not the
  // rider's is never drawn (UNI-83 review F2 and review-2 N2).
  const [orderUrl, setOrderUrl] = useState("")
  const [server, setServer] = useState<TopUpReturnDto | null>(null)
  const [loadFailed, setLoadFailed] = useState(false)
  const amountVnd = server?.amountVnd ?? 0
  const expiresAt = server?.expiresAt ?? ""
  const sandbox = server?.sandbox ?? false

  const now = useNow(1_000)
  const [status, setStatus] = useState<PaymentStatus>("PENDING")
  const [paidAt, setPaidAt] = useState<string | null>(null)
  const [balance, setBalance] = useState<WalletBalanceDto | null>(null)
  const [checking, setChecking] = useState(false)
  const [notYet, setNotYet] = useState(false)
  const [socketUp, setSocketUp] = useState(false)
  const [copied, setCopied] = useState(false)
  const [shareError, setShareError] = useState<string | null>(null)
  const copiedTimer = useRef<ReturnType<typeof setTimeout> | undefined>(undefined)
  const credited = useRef(false)
  const socketUpRef = useRef(false)

  const state = panelState(status, expiresAt, now)
  const remaining = remainingSeconds(expiresAt, now)

  // Asks the server for the real outcome. A paid answer loads the new balance once.
  const check = useCallback(
    async (fresh = false): Promise<PaymentStatus | null> => {
      setChecking(true)
      try {
        const current = await confirmGatewayReturn(`app_trans_id=${encodeURIComponent(appTransId)}`, fresh)
        setServer(current)
        setStatus(current.status)
        if (current.status === "SUCCEEDED" && !credited.current) {
          credited.current = true
          setPaidAt(current.paidAt ?? null)
          try {
            const account = await fetchMyTransitAccount()
            const latest = await getWalletBalance(account.transitAccountId)
            setBalance({ ...latest, postedAmountVnd: current.amountVnd })
          } catch {
            // The credit is real; the balance line stays out until the rider opens the wallet.
          }
        }
        return current.status
      } catch {
        return null
      } finally {
        setChecking(false)
      }
    },
    [appTransId],
  )

  // The first read finds the order among the rider's own open top-ups and takes its QR, amount and expiry. An order that is no
  // longer open (paid, failed, expired) is read by its code for the result screen only; no QR is drawn for it.
  useEffect(() => {
    let cancelled = false
    void (async () => {
      try {
        const account = await fetchMyTransitAccount()
        const own = (await listPendingTopUps(account.transitAccountId)).find((request) => request.appTransId === appTransId)
        if (cancelled) return
        if (own?.paymentUrl) {
          setOrderUrl(own.paymentUrl)
          setServer({ status: own.status, amountVnd: own.amountVnd, appTransId, expiresAt: own.expiresAt, sandbox: own.sandbox })
          return
        }
        const result = await check()
        if (!cancelled) setLoadFailed(result === null || result === "PENDING")
      } catch {
        if (!cancelled) setLoadFailed(true)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [appTransId, check])

  useEffect(() => {
    if (state !== "waiting") return
    return watchTopUp(appTransId, { onNudge: () => void check(), onState: setSocketUp })
  }, [state, appTransId, check])

  useEffect(() => {
    socketUpRef.current = socketUp
  }, [socketUp])

  useEffect(() => {
    if (state !== "waiting") return
    const openedAt = Date.now()
    let timer: ReturnType<typeof setTimeout> | undefined
    let stopped = false
    const schedule = () => {
      timer = setTimeout(() => {
        if (stopped) return
        if (AppState.currentState === "active") void check()
        schedule()
      }, nextPollDelayMs(Date.now() - openedAt, socketUpRef.current))
    }
    // Coming back from the ZaloPay app (or the lock screen) reads at once.
    const subscription = AppState.addEventListener("change", (next) => {
      if (next === "active") void check()
    })
    schedule()
    return () => {
      stopped = true
      if (timer) clearTimeout(timer)
      subscription.remove()
    }
  }, [state, check])

  // "Copied" goes back after 2 seconds, and the timer stops when the screen goes away (review F13).
  useEffect(() => () => clearTimeout(copiedTimer.current), [])

  // A failed or expired order can still be credited: the server asks ZaloPay again for orders it closed at its own expiry, one
  // minute before ZaloPay's. For 5 minutes the screen keeps reading, so a late credit turns it into "paid" (review-2 N7).
  useEffect(() => {
    if (state !== "failed" && state !== "expired") return
    let rounds = 0
    const timer = setInterval(() => {
      rounds += 1
      if (rounds > 15) {
        clearInterval(timer)
        return
      }
      if (AppState.currentState === "active") void check()
    }, 20_000)
    return () => clearInterval(timer)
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

  const backToWallet = () => router.replace("/wallet")
  const restart = () => router.replace({ pathname: "/wallet", params: { restartAmount: String(amountVnd) } })

  const receipt = async () => {
    setShareError(null)
    try {
      await shareReceipt(
        { amountVnd, reference: appTransId, paidAt: paidAt ?? new Date().toISOString(), balanceVnd: balance?.balanceVnd ?? null, sandbox, direct: false },
        t,
      )
    } catch {
      setShareError(t("wallet.receiptDownloadError", { fallback: "Không tạo được biên lai PDF. Vui lòng thử lại." }))
    }
  }

  const title = t("wallet.topUpTitle", { fallback: "Nạp tiền vào ví" })

  if (!server || (state === "waiting" && !orderUrl)) {
    return (
      <Screen title={title} icon="wallet">
        {loadFailed ? (
          <>
            <AlertBox kind="error" message={t("wallet.scan.loadError", { fallback: "Không mở được đơn nạp này. Kiểm tra mạng rồi thử lại." })} />
            <Button title={t("wallet.scan.backToWallet", { fallback: "Về ví" })} onPress={backToWallet} />
          </>
        ) : (
          <Card>
            <Skeleton rows={4} />
          </Card>
        )}
      </Screen>
    )
  }

  if (state === "paid" || state === "failed" || state === "expired") {
    return (
      <Screen title={title} icon="wallet">
        <Card>
          <TopUpOutcome
            kind={state}
            amountVnd={amountVnd}
            appTransId={appTransId}
            paidAt={paidAt}
            balanceVnd={balance?.balanceVnd ?? null}
            sandbox={sandbox}
            onBackToWallet={backToWallet}
            onTopUpMore={() => router.replace({ pathname: "/wallet", params: { tab: "topup" } })}
            onReceipt={balance ? () => void receipt() : undefined}
            onRestart={restart}
          />
          {shareError ? <AlertBox kind="error" message={shareError} /> : null}
        </Card>
      </Screen>
    )
  }

  return (
    <Screen title={title} icon="wallet">
      {sandbox ? <AlertBox kind="info" message={t("wallet.sandboxNotice", { fallback: "SANDBOX: tiền giả lập qua cổng ZaloPay, không phải tiền thật." })} /> : null}
      <Card style={styles.qrCard}>
        <View style={styles.qrFrame} accessibilityLabel={t("wallet.zalopayScanByQr", { fallback: "bằng mã QR" })}>
          <QRCode value={orderUrl} size={248} ecl="H" quietZone={8} />
        </View>
        <Text variant="amount" style={{ fontSize: 28 }}>
          {formatVnd(amountVnd)}
        </Text>
        <Text variant="caption">{t("wallet.zalopayScanPurpose", { fallback: "Nạp tiền vào ví" })}</Text>
        <Text variant="muted" align="center">
          {t("wallet.zalopayScanCountdown", { fallback: "Thời gian quét mã QR để thanh toán còn" })}
        </Text>
        <Text variant="title" color={TONE_COLOR[countdownTone(remaining)]} style={{ fontVariant: ["tabular-nums"] }}>
          {formatClock(remaining)}
        </Text>
        <Text variant="body" color={colors.success} style={{ fontWeight: "700" }} align="center">
          {notYet ? t("wallet.scan.notYet", { fallback: "Chưa thấy thanh toán. Thử lại sau vài giây." }) : t("wallet.zalopayScanWaiting", { fallback: "Đang chờ thanh toán..." })}
        </Text>
        <View style={styles.codeRow}>
          <Text variant="caption">{`${t("wallet.result.orderCodeLabel", { fallback: "Mã giao dịch" })}:`}</Text>
          <Text variant="caption" style={{ fontFamily: "monospace" }}>
            {shortOrderCode(appTransId)}
          </Text>
          <Icon name={copied ? "check" : "copy"} size={14} color={colors.textMuted} />
        </View>
      </Card>

      <Card style={{ gap: 10 }}>
        <Text variant="heading">{`${t("wallet.zalopayScanWith", { fallback: "Thanh toán với" })} ZaloPay ${t("wallet.zalopayScanByQr", { fallback: "bằng mã QR" })}`}</Text>
        <Text variant="label">{t("wallet.zalopayScanGuide", { fallback: "Hướng dẫn thanh toán:" })}</Text>
        <Text variant="muted">{`1. ${t("wallet.zalopayScanStep1", { fallback: "Bước 1: Mở ứng dụng ZaloPay Sandbox" })}`}</Text>
        <Text variant="muted">{`2. ${t("wallet.zalopayScanStep2", { fallback: "Bước 2: Trong app, chọn “Thanh Toán” và quét mã này" })}`}</Text>
        <Text variant="muted">{`3. ${t("wallet.zalopayScanStep3", { fallback: "Bước 3: Xác nhận thanh toán ở ứng dụng" })}`}</Text>
        <Text variant="body">
          {t("wallet.scan.screenshotHint", {
            fallback:
              "Đang cầm điện thoại này? Chụp màn hình mã QR rồi quét ảnh trong app. Đừng dùng camera sẵn của điện thoại: camera đó mở trang cổng và hiện mã ngân hàng.",
          })}
        </Text>
        {sandbox ? (
          <View style={styles.help}>
            <Text variant="label">{t("wallet.scan.sandboxHelpTitle", { fallback: "Lần đầu dùng ZaloPay Sandbox?" })}</Text>
            <Text variant="caption">{`• ${t("wallet.scan.sandboxHelp1", { fallback: "Cài app ZaloPay Sandbox từ trang developers.zalopay.vn, không dùng app ZaloPay thật." })}`}</Text>
            <Text variant="caption">{`• ${t("wallet.scan.sandboxHelp2", { fallback: "Đăng nhập bằng số điện thoại; mã OTP mặc định theo trang ví thử của ZaloPay là 111111." })}`}</Text>
            <Text variant="caption">{`• ${t("wallet.scan.sandboxHelp3", { fallback: "Định danh trong app, rồi nạp tiền thử ở mục Deposit trước khi quét, vì ví mới chưa có số dư." })}`}</Text>
          </View>
        ) : null}
        <Button kind="primary" loading={checking} title={t("wallet.zalopayScanDone", { fallback: "Tôi đã thanh toán" })} onPress={() => void payNow()} />
        <Button title={t("wallet.scan.backToWallet", { fallback: "Về ví" })} onPress={backToWallet} />
        <Button
          kind="link"
          title={copied ? t("wallet.scan.copied", { fallback: "Đã sao chép" }) : t("wallet.scan.copyCode", { fallback: "Sao chép mã giao dịch" })}
          onPress={() => {
            void Clipboard.setStringAsync(appTransId).then(() => {
              setCopied(true)
              clearTimeout(copiedTimer.current)
              copiedTimer.current = setTimeout(() => setCopied(false), 2_000)
            })
          }}
        />
        <Text variant="caption" align="center">
          {t("wallet.scan.keepOpenHint", { fallback: "Rời màn này thì đơn vẫn giữ đến hết giờ; bạn tiếp tục được từ mục Đơn nạp đang chờ." })}
        </Text>
      </Card>
    </Screen>
  )
}

const styles = StyleSheet.create({
  qrCard: { alignItems: "center", gap: 8 },
  qrFrame: { padding: 8, borderRadius: radius.md, backgroundColor: colors.surface },
  codeRow: { flexDirection: "row", alignItems: "center", gap: 6 },
  help: { padding: 12, borderRadius: radius.md, backgroundColor: colors.surfaceMuted, gap: 4 },
})
