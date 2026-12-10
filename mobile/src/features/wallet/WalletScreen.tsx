import { useLocalSearchParams, useRouter } from "expo-router"
import { useCallback, useEffect, useState } from "react"
import { StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, Screen, Segmented, Skeleton, Text } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { fetchMyTransitAccount } from "../../services/transitAccountService"
import { getMyIdentityStatus } from "../../services/identityService"
import { getWalletBalance } from "../../services/walletService"
import { colors } from "../../theme/tokens"
import type { TopUpChannel, WalletBalanceDto } from "../../types/wallet"
import { formatVnd } from "./lib/ledgerLabel"
import { LedgerList } from "./LedgerList"
import { TopUpForm } from "./TopUpForm"

type Tab = "ledger" | "topup"

/** Metro electronic flag fall. A wallet QR opens at this balance. Same figure as the web qrPassGate (V18 METRO_ELECTRONIC_2025). */
const METRO_FLAG_FALL_VND = 8_000

/** Balance card, then two tabs: the statement and top-up (UNI-80 Q2, Q6, Q7). Pull down to refresh. */
export function WalletScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const [identityVerified, setIdentityVerified] = useState<boolean | null>(null)
  // The QR code for riding with the wallet comes after the citizen ID check (UNI-90, answer of 16/11/2026).
  useEffect(() => {
    void getMyIdentityStatus()
      .then((status) => setIdentityVerified(status.reviewStatus === "APPROVED" || status.verifiedEnoughForEntitlement))
      .catch(() => setIdentityVerified(false))
  }, [])
  const params = useLocalSearchParams<{ tab?: string; restartAmount?: string }>()
  const [tab, setTab] = useState<Tab>(params.tab === "topup" || params.restartAmount ? "topup" : "ledger")
  const [transitAccountId, setTransitAccountId] = useState<string | null>(null)
  const [balanceVnd, setBalanceVnd] = useState<number | null>(null)
  const [openHoldVnd, setOpenHoldVnd] = useState(0)
  const [channel, setChannel] = useState<TopUpChannel>("NONE")
  const [loading, setLoading] = useState(true)
  const [refreshing, setRefreshing] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [refreshToken, setRefreshToken] = useState(0)

  useEffect(() => {
    if (params.tab === "topup" || params.restartAmount) setTab("topup")
  }, [params.tab, params.restartAmount])

  const load = useCallback(async () => {
    setError(null)
    try {
      const account = await fetchMyTransitAccount()
      setTransitAccountId(account.transitAccountId)
      const balance = await getWalletBalance(account.transitAccountId)
      setBalanceVnd(balance.balanceVnd)
      setOpenHoldVnd(balance.openHoldVnd ?? 0)
      setChannel(balance.topUpChannel ?? "NONE")
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("wallet.loadError", { fallback: "Không tải được thông tin ví" }))
    } finally {
      setLoading(false)
      setRefreshing(false)
    }
  }, [t])

  useEffect(() => {
    void load()
  }, [load])

  const refresh = () => {
    setRefreshing(true)
    setRefreshToken((value) => value + 1)
    void load()
  }

  const credited = (posted: WalletBalanceDto) => {
    setBalanceVnd(posted.balanceVnd)
    setOpenHoldVnd(posted.openHoldVnd ?? 0)
    setRefreshToken((value) => value + 1)
  }

  const restart = params.restartAmount ? Number(params.restartAmount) : null

  return (
    <Screen title={t("wallet.title", { fallback: "Nạp tiền vé" })} subtitle={t("wallet.subtitle", { fallback: "Nạp tiền, trả cước và xem lại từng giao dịch." })} icon="wallet" onRefresh={refresh} refreshing={refreshing}>
      {identityVerified === false ? (
        <Card>
          <AlertBox
            kind="warning"
            message={t("identity.requiredForQrBody", {
              fallback: "Số dư trong ví chỉ dùng để đi xe khi tài khoản đã có mã QR. Chọn một loại vé ở trang chủ, hệ thống sẽ hướng dẫn xác thực căn cước ở bước 2; xong là có mã QR ngay.",
            })}
          />
          <Button kind="primary" title={t("identity.requiredForQrAction", { fallback: "Xác thực ngay" })} onPress={() => router.push("/verify-identity")} />
        </Card>
      ) : null}
      {error ? <AlertBox kind="error" message={error} /> : null}
      {loading ? (
        <Card>
          <Skeleton rows={3} />
        </Card>
      ) : (
        <>
          <Card style={styles.balance}>
            <View style={{ flex: 1 }}>
              <Text variant="caption">{t("wallet.balanceCaption", { fallback: "Số dư" })}</Text>
              <Text variant="title" color={colors.primary} style={styles.amount}>
                {balanceVnd != null ? formatVnd(balanceVnd) : "—"}
              </Text>
              <Text variant="caption">{t("wallet.balanceUse", { fallback: "Đi vé lượt và trả vé ngày, tuần, tháng." })}</Text>
              {balanceVnd != null ? (
                <View style={[styles.badge, balanceVnd >= METRO_FLAG_FALL_VND ? styles.badgeReady : styles.badgeLow]}>
                  <Text variant="caption" color={balanceVnd >= METRO_FLAG_FALL_VND ? colors.success : colors.text}>
                    {balanceVnd >= METRO_FLAG_FALL_VND
                      ? t("wallet.readyToRide", { fallback: "Sẵn sàng đi xe" })
                      : t("wallet.lowBalance", {
                          amount: formatVnd(METRO_FLAG_FALL_VND),
                          fallback: "Số dư dưới {{amount}}. Bạn cần nạp thêm để qua cổng metro.",
                        })}
                  </Text>
                </View>
              ) : null}
              {openHoldVnd > 0 ? (
                <Text variant="caption">{`${t("wallet.openHoldLabel", { fallback: "Đang tạm giữ" })}: ${formatVnd(openHoldVnd)}. ${t("wallet.openHoldHint", { fallback: "Quên quẹt xuống thì khoản này không được hoàn." })}`}</Text>
              ) : null}
            </View>
            {tab !== "topup" && transitAccountId ? <Button kind="primary" block={false} icon="plus" title={t("wallet.topUpButton", { fallback: "Nạp tiền" })} onPress={() => setTab("topup")} /> : null}
          </Card>
          {transitAccountId ? (
            <>
              <Segmented<Tab>
                value={tab}
                onChange={setTab}
                options={[
                  { value: "ledger", label: t("wallet.tabLedger", { fallback: "Giao dịch" }) },
                  { value: "topup", label: t("wallet.tabTopUp", { fallback: "Nạp tiền" }) },
                ]}
              />
              {tab === "ledger" ? (
                <LedgerList transitAccountId={transitAccountId} refreshToken={refreshToken} />
              ) : (
                <TopUpForm
                  transitAccountId={transitAccountId}
                  channel={channel}
                  restartAmount={restart}
                  onCredited={credited}
                  onDone={() => {
                    setTab("ledger")
                    router.setParams({ tab: "ledger", restartAmount: undefined })
                  }}
                />
              )}
            </>
          ) : null}
        </>
      )}
    </Screen>
  )
}

const styles = StyleSheet.create({
  balance: { flexDirection: "row", alignItems: "center", gap: 12 },
  amount: { fontSize: 30, fontVariant: ["tabular-nums"] },
  badge: { alignSelf: "flex-start", marginTop: 6, borderRadius: 999, paddingHorizontal: 10, paddingVertical: 4 },
  badgeReady: { backgroundColor: colors.successSoft },
  badgeLow: { backgroundColor: colors.warningSoft },
})
