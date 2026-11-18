import * as Clipboard from "expo-clipboard"
import { useRouter } from "expo-router"
import { useEffect, useMemo, useState } from "react"
import { Pressable, StyleSheet, View } from "react-native"
import QRCode from "react-native-qrcode-svg"
import { AlertBox, Button, Card, Icon, Skeleton, Text } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { activateAppQr, fetchCurrentQr, listMyFareMedia } from "../../services/fareMediumService"
import { listMyTickets } from "../../services/ticketOrderService"
import { fetchMyTransitAccount } from "../../services/transitAccountService"
import { getWalletBalance } from "../../services/walletService"
import { colors, radius } from "../../theme/tokens"
import type { FareMediumDto, QrCodeDto } from "../../types/fareMedium"
import type { PassengerTicket } from "../../types/ticket"
import { formatDateTime } from "../clearing/lib/clearingFormat"
import { useNow } from "../home/useNow"
import { useIdentityVerified } from "../profile/useIdentityVerified"
import { productLabel, ticketStatusLabel, ticketStatusNote } from "../tickets/lib/productLabel"
import { formatCountdown } from "../tickets/lib/ticketGrouping"
import { formatVnd } from "../wallet/lib/ledgerLabel"
import { pickQrTicket } from "./lib/pickQrTicket"

const DEFAULT_QR_TTL_SECONDS = 30

function remainingSeconds(expiresAt: string, nowMs: number): number {
  const expires = Date.parse(expiresAt)
  return Number.isNaN(expires) ? 0 : Math.max(0, Math.ceil((expires - nowMs) / 1000))
}

function clock(totalSeconds: number): string {
  return `${String(Math.floor(totalSeconds / 60)).padStart(2, "0")}:${String(totalSeconds % 60).padStart(2, "0")}`
}

/**
 * The ride QR code of the rider, with the ticket in use (or the balance when none): the first tab of "Vé của tôi", the same as the
 * web. The QR is asked again just before it expires. `refreshToken` reloads it (pull to refresh). UNI-80 Q5; UNI-90.
 */
export function MyQrPanel({ refreshToken = 0, onLoaded }: { refreshToken?: number; onLoaded?: () => void }) {
  const { t } = useTranslation()
  const router = useRouter()
  const now = useNow(1_000)
  const [version, setVersion] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [cards, setCards] = useState<FareMediumDto[]>([])
  const [accountId, setAccountId] = useState<string | null>(null)
  const [balanceVnd, setBalanceVnd] = useState<number | null>(null)
  const [balanceVisible, setBalanceVisible] = useState(false)
  const [pass, setPass] = useState<PassengerTicket | null>(null)
  const [qr, setQr] = useState<QrCodeDto | null>(null)
  const [activating, setActivating] = useState(false)
  const [copied, setCopied] = useState(false)
  const identityVerified = useIdentityVerified(version)
  const reload = version + refreshToken

  const activeAppQr = useMemo(() => cards.find((card) => card.mediumType === "APP_QR" && card.status === "ACTIVE"), [cards])
  const transitAccountId = accountId ?? activeAppQr?.transitAccountId ?? cards[0]?.transitAccountId ?? null
  const mediumId = activeAppQr?.fareMediumId

  // Cards and account first; the balance and tickets follow once the account is known.
  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setError(null)
      try {
        const [list, account] = await Promise.all([listMyFareMedia(), fetchMyTransitAccount().catch(() => null)])
        if (cancelled) return
        setCards(list)
        setAccountId(account?.transitAccountId ?? null)
      } catch (err) {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("card.loadError", { fallback: "Không tải được danh sách thẻ." }))
      } finally {
        if (!cancelled) {
          setLoading(false)
          onLoaded?.()
        }
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [t, reload, onLoaded])

  useEffect(() => {
    if (!transitAccountId) return
    let cancelled = false
    void getWalletBalance(transitAccountId).then(
      (wallet) => {
        if (!cancelled) setBalanceVnd(wallet.balanceVnd)
      },
      () => {
        if (!cancelled) setBalanceVnd(null)
      },
    )
    void listMyTickets(0, 100).then(
      (page) => {
        if (!cancelled) setPass(pickQrTicket(page.items, Date.now()))
      },
      () => {
        if (!cancelled) setPass(null)
      },
    )
    return () => {
      cancelled = true
    }
  }, [transitAccountId, reload])

  // The QR is asked again just before it expires, so it never shows a code the gate would refuse.
  useEffect(() => {
    if (!mediumId) return
    let cancelled = false
    let timer: ReturnType<typeof setTimeout> | undefined
    const refresh = async () => {
      try {
        const next = await fetchCurrentQr(mediumId)
        if (cancelled) return
        setQr(next)
        const untilRefresh = Date.parse(next.expiresAt) - Date.now() - 1_000
        timer = setTimeout(() => void refresh(), Math.max(1_000, untilRefresh))
      } catch (err) {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("card.qrError", { fallback: "Không lấy được mã QR." }))
      }
    }
    void refresh()
    return () => {
      cancelled = true
      if (timer) clearTimeout(timer)
    }
  }, [mediumId, t])

  // Activates the virtual card; the server refuses it until the citizen ID is verified.
  const activate = async () => {
    if (!transitAccountId || activeAppQr) return
    setActivating(true)
    setError(null)
    try {
      await activateAppQr(transitAccountId)
      setVersion((current) => current + 1)
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("card.activateError", { fallback: "Không kích hoạt được thẻ ảo." }))
    } finally {
      setActivating(false)
    }
  }

  const copyQr = async () => {
    if (!qr) return
    await Clipboard.setStringAsync(qr.qrCode)
    setCopied(true)
    setTimeout(() => setCopied(false), 2_000)
  }

  const secondsToRefresh = qr ? remainingSeconds(qr.expiresAt, now) : DEFAULT_QR_TTL_SECONDS

  return (
    <>
      {error ? <AlertBox kind="error" message={error} /> : null}
      <Card style={styles.card}>
        {loading ? (
          <Skeleton rows={4} />
        ) : (
          <>
            {pass ? (
              <View style={styles.pass}>
                <Text variant="caption">{t("card.passCaption", { fallback: "Vé dùng để quẹt" })}</Text>
                <Text variant="heading">{productLabel(t, pass.productCode)}</Text>
                <Text variant="caption">{ticketStatusLabel(t, pass.status)}</Text>
                {pass.status === "ISSUED" ? (
                  <Text variant="caption" align="center">
                    {ticketStatusNote(t, "ISSUED")}
                  </Text>
                ) : (
                  <>
                    {pass.validFrom ? <Text variant="caption">{`${t("card.validFrom", { fallback: "Bắt đầu" })}: ${formatDateTime(pass.validFrom)}`}</Text> : null}
                    {pass.validTo ? <Text variant="caption">{`${t("card.validTo", { fallback: "Hết hạn" })}: ${formatDateTime(pass.validTo)}`}</Text> : null}
                    {pass.status === "ACTIVE" && pass.validTo ? (
                      <Text variant="caption" color={colors.primary} style={{ fontWeight: "700" }}>
                        {`${t("ticket.countdownLabel", { fallback: "Còn lại" })}: ${formatCountdown(t, pass.validTo, now)}`}
                      </Text>
                    ) : null}
                  </>
                )}
              </View>
            ) : transitAccountId ? (
              <View style={styles.balance}>
                <View style={{ flex: 1 }}>
                  <Text variant="caption">{t("card.balanceLabel", { fallback: "Số dư ví" })}</Text>
                  <Text variant="heading" style={{ fontVariant: ["tabular-nums"] }}>
                    {balanceVnd == null ? "…" : balanceVisible ? formatVnd(balanceVnd) : "••••••• đ"}
                  </Text>
                </View>
                <Pressable
                  accessibilityRole="button"
                  accessibilityLabel={balanceVisible ? t("card.hideBalance", { fallback: "Ẩn số dư" }) : t("card.showBalance", { fallback: "Hiện số dư" })}
                  hitSlop={12}
                  onPress={() => setBalanceVisible((visible) => !visible)}
                >
                  <Icon name={balanceVisible ? "eye-invisible" : "eye"} size={22} color={colors.textMuted} />
                </Pressable>
              </View>
            ) : null}

            {!activeAppQr ? (
              <View style={styles.center}>
                {identityVerified === false ? (
                  <>
                    <AlertBox
                      kind="warning"
                      message={t("identity.requiredForQrBody", {
                        fallback: "Số dư trong ví chỉ dùng để đi xe khi tài khoản đã có mã QR. Xác thực căn cước một lần là có mã QR ngay.",
                      })}
                    />
                    <Button kind="primary" title={t("identity.requiredForQrAction", { fallback: "Xác thực ngay" })} onPress={() => router.push("/verify-identity")} />
                  </>
                ) : identityVerified === true && transitAccountId ? (
                  <Button kind="primary" loading={activating} title={t("card.activate", { fallback: "Kích hoạt thẻ ảo" })} onPress={() => void activate()} />
                ) : null}
                {transitAccountId && activating ? <Skeleton rows={1} /> : null}
              </View>
            ) : (
              <View style={styles.center}>
                <Text variant="body">{`${t("card.tokenLast4", { fallback: "Thẻ" })} •••• ${activeAppQr.tokenLast4}`}</Text>
                {qr ? (
                  <>
                    <View style={styles.qrFrame} accessibilityLabel={t("mobile.qrLabel", { fallback: "Mã QR thẻ ảo, đưa ra cổng để quẹt" })}>
                      <QRCode value={qr.qrCode} size={220} ecl="M" quietZone={4} />
                    </View>
                    <View style={styles.timer}>
                      <Icon name="clock-circle" size={16} color={colors.primary} />
                      <Text variant="heading" color={colors.primary} style={{ fontVariant: ["tabular-nums"] }}>
                        {clock(secondsToRefresh)}
                      </Text>
                    </View>
                    <Text variant="caption" align="center">
                      {t("card.qrHint", { seconds: DEFAULT_QR_TTL_SECONDS, fallback: "QR tự làm mới; hết hạn sau {{seconds}} giây." })}
                    </Text>
                    <Button
                      icon="copy"
                      title={copied ? t("card.copyQrOk", { fallback: "Đã sao chép mã QR." }) : t("card.copyQr", { fallback: "Sao chép mã cho cổng" })}
                      onPress={() => void copyQr()}
                    />
                  </>
                ) : (
                  <Skeleton rows={3} />
                )}
              </View>
            )}
          </>
        )}
      </Card>
    </>
  )
}

const styles = StyleSheet.create({
  card: { gap: 16 },
  pass: { alignItems: "center", gap: 4, padding: 14, borderRadius: radius.md, backgroundColor: colors.surfaceMuted },
  balance: { flexDirection: "row", alignItems: "center", gap: 12, padding: 14, borderRadius: radius.md, backgroundColor: colors.surfaceMuted },
  center: { alignItems: "center", gap: 14 },
  qrFrame: { padding: 12, borderRadius: radius.lg, borderWidth: 2, borderStyle: "dashed", borderColor: colors.primaryBorder, backgroundColor: colors.surface },
  timer: { flexDirection: "row", gap: 8, alignItems: "center", paddingHorizontal: 14, paddingVertical: 6, borderRadius: radius.pill, backgroundColor: colors.primarySoft },
})
