import { useRouter } from "expo-router"
import { useCallback, useEffect, useMemo, useState } from "react"
import { Pressable, StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, Icon, Screen, Text, type IconName } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { useIdentityVerified } from "../profile/useIdentityVerified"
import { activateAppQr, listMyFareMedia } from "../../services/fareMediumService"
import { fetchMyTransitAccount } from "../../services/transitAccountService"
import { colors, radius } from "../../theme/tokens"
import type { FareMediumDto } from "../../types/fareMedium"
import { BuyTicket } from "../tickets/BuyTicket"

const ACTIONS: { key: string; href: "/wallet" | "/home" | "/trips"; labelKey: string; fallback: string; icon: IconName }[] = [
  { key: "topup", href: "/wallet", labelKey: "home.actionTopUp", fallback: "Nạp tiền", icon: "wallet" },
  { key: "buy", href: "/home", labelKey: "home.actionBuy", fallback: "Mua vé", icon: "schedule" },
  { key: "trips", href: "/trips", labelKey: "nav.trips", fallback: "Lịch sử chuyến đi", icon: "history" },
]

/**
 * The rider's first screen, the same as the web's: the three most used actions, then the virtual card with the QR that changes
 * every 30 seconds, and the ticket in use (or the balance when the rider holds no ticket). UNI-80 Q2, Q5.
 */
export function HomeScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const [version, setVersion] = useState(0)
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [cards, setCards] = useState<FareMediumDto[]>([])
  const [accountId, setAccountId] = useState<string | null>(null)
  const [buying, setBuying] = useState(false)
  const [activating, setActivating] = useState(false)
  const identityVerified = useIdentityVerified(version)

  const activeAppQr = useMemo(() => cards.find((card) => card.mediumType === "APP_QR" && card.status === "ACTIVE"), [cards])
  const transitAccountId = accountId ?? activeAppQr?.transitAccountId ?? cards[0]?.transitAccountId ?? null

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
          setRefreshing(false)
        }
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [t, version])

  const refresh = useCallback(() => {
    setRefreshing(true)
    setVersion((current) => current + 1)
  }, [])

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

  return (
    <Screen
      title={t("home.title", { fallback: "Trang chủ" })}
      subtitle={t("home.subtitle", { fallback: "Mua vé ngay bên dưới. Mã QR đi tàu, xe nằm ở mục Vé của tôi." })}
      icon="home"
      onRefresh={refresh}
      refreshing={refreshing}
    >
      <View style={styles.actions}>
        {ACTIONS.map((action) => (
          <Pressable key={action.key} accessibilityRole="button" onPress={() => router.push(action.href)} style={styles.action}>
            <Icon name={action.icon} size={24} color={colors.primary} />
            <Text variant="body" align="center" style={{ fontWeight: "600" }}>
              {t(action.labelKey, { fallback: action.fallback })}
            </Text>
          </Pressable>
        ))}
      </View>

      {error ? <AlertBox kind="error" message={error} /> : null}

      <BuyTicket onBought={refresh} onBusyChange={setBuying} onIdentityVerified={() => void activate()} />

      {buying ? null : activeAppQr ? (
        <Pressable accessibilityRole="button" onPress={() => router.push("/tickets")} style={styles.qrReady}>
          <Icon name="qrcode" size={22} color={colors.primary} />
          <Text variant="body" style={{ fontWeight: "600", flex: 1 }}>
            {t("home.qrReady", { fallback: "Mã QR đi xe của bạn đã sẵn sàng" })}
          </Text>
          <Text variant="body" color={colors.primary} style={{ fontWeight: "700" }}>
            {t("home.openQr", { fallback: "Mở mã QR" })}
          </Text>
        </Pressable>
      ) : !loading && identityVerified === false ? (
        <Card style={styles.card}>
          <AlertBox
            kind="warning"
            message={t("identity.requiredForQrBody", {
              fallback: "Số dư trong ví chỉ dùng để đi xe khi tài khoản đã có mã QR. Xác thực căn cước một lần là có mã QR ngay.",
            })}
          />
          <Button kind="primary" title={t("identity.requiredForQrAction", { fallback: "Xác thực ngay" })} onPress={() => router.push("/verify-identity")} />
        </Card>
      ) : !loading && identityVerified === true && transitAccountId ? (
        <Card style={styles.card}>
          <Button kind="primary" loading={activating} title={t("card.activate", { fallback: "Kích hoạt thẻ ảo" })} onPress={() => void activate()} />
        </Card>
      ) : null}
    </Screen>
  )
}

const styles = StyleSheet.create({
  actions: { flexDirection: "row", gap: 12 },
  action: {
    flex: 1,
    minHeight: 84,
    borderRadius: radius.md,
    borderWidth: 1,
    borderColor: colors.border,
    backgroundColor: colors.surface,
    alignItems: "center",
    justifyContent: "center",
    gap: 6,
  },
  card: { gap: 16 },
  qrReady: {
    flexDirection: "row",
    alignItems: "center",
    gap: 10,
    padding: 14,
    borderRadius: radius.md,
    borderWidth: 1,
    borderColor: colors.primaryBorder,
    backgroundColor: colors.primarySoft,
  },
})
