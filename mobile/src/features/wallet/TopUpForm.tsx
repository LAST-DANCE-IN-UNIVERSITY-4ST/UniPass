import { useRouter } from "expo-router"
import { useEffect, useRef, useState } from "react"
import { Pressable, StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, Skeleton, Text, TextField } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { generateUUID } from "../../lib/util/uuid"
import { createTopUpRequest, getWalletPinStatus, topUpWallet } from "../../services/walletService"
import { colors, MIN_TOUCH, radius } from "../../theme/tokens"
import type { TopUpChannel, TopUpRequestDto, WalletBalanceDto } from "../../types/wallet"
import { formatVnd } from "./lib/ledgerLabel"
import { PendingTopUps } from "./PendingTopUps"
import { PinConfirmSheet, PinSetupSheet } from "./PinSheet"
import { TopUpOutcome } from "./TopUpOutcome"

const MIN_AMOUNT_VND = 10_000
const MAX_AMOUNT_VND = 20_000_000
const AMOUNT_STEP_VND = 1_000
const QUICK_AMOUNTS_VND = [50_000, 100_000, 200_000, 500_000]

function digitsOf(text: string): number {
  const digits = text.replace(/\D/g, "")
  return digits ? Number(digits) : 0
}

/**
 * Amount in, confirm with the wallet PIN, then the QR screen (UNI-79 Q11). The wallet is credited only after the gateway
 * confirms. In the demo channel the credit is direct. The server names the channel before any amount is typed (UNI-80 Q18).
 */
export function TopUpForm({
  transitAccountId,
  channel,
  restartAmount,
  onCredited,
  onDone,
}: {
  transitAccountId: string
  channel: TopUpChannel
  /** "Tạo mã mới": the amount to ask the PIN for again (UNI-83 Q4). */
  restartAmount?: number | null
  onCredited: (posted: WalletBalanceDto) => void
  onDone: () => void
}) {
  const { t } = useTranslation()
  const router = useRouter()
  const [amountText, setAmountText] = useState("")
  const [amountError, setAmountError] = useState<string | null>(null)
  const [pinSet, setPinSet] = useState<boolean | null>(null)
  const [setupOpen, setSetupOpen] = useState(false)
  const [pendingAmount, setPendingAmount] = useState<number | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [pinError, setPinError] = useState<string | null>(null)
  const [pendingRefresh, setPendingRefresh] = useState(0)
  const [direct, setDirect] = useState<WalletBalanceDto | null>(null)
  // One key per amount entered, stable across retries of the same attempt, so a lost answer never adds the money twice (UNI-72 Q8).
  const attempt = useRef<{ amountVnd: number; key: string } | null>(null)
  const handledRestart = useRef<number | null>(null)

  useEffect(() => {
    let cancelled = false
    void getWalletPinStatus(transitAccountId).then(
      (status) => {
        if (!cancelled) setPinSet(status.pinSet)
      },
      () => {
        if (!cancelled) setPinSet(false)
      },
    )
    return () => {
      cancelled = true
    }
  }, [transitAccountId])

  const amount = digitsOf(amountText)

  const validate = (value: number): string | null => {
    if (value === 0) return t("wallet.amountRequired", { fallback: "Vui lòng nhập số tiền cần nạp" })
    if (value < MIN_AMOUNT_VND) return t("wallet.amountTooSmall", { minAmount: MIN_AMOUNT_VND.toLocaleString("vi-VN"), fallback: "Số tiền nạp tối thiểu là {{minAmount}}đ" })
    if (value > MAX_AMOUNT_VND) return t("wallet.amountTooLarge", { maxAmount: MAX_AMOUNT_VND.toLocaleString("vi-VN"), fallback: "Số tiền nạp tối đa là {{maxAmount}}đ mỗi lần" })
    if (value % AMOUNT_STEP_VND !== 0) return t("wallet.amountNotMultiple", { fallback: "Số tiền nạp phải là bội số của 1.000đ" })
    return null
  }

  const startPin = (value: number) => {
    const problem = validate(value)
    setAmountError(problem)
    if (problem) return
    setPinError(null)
    setPendingAmount(value)
  }

  // "Tạo mã mới": a new order needs a new key, or the server would replay the old one.
  useEffect(() => {
    if (restartAmount == null || handledRestart.current === restartAmount) return
    handledRestart.current = restartAmount
    attempt.current = null
    setAmountText(String(restartAmount))
    setPinError(null)
    setPendingAmount(restartAmount)
  }, [restartAmount])

  const confirm = async (pin: string) => {
    if (pendingAmount == null) return
    const existing = attempt.current
    const key = existing?.amountVnd === pendingAmount ? existing.key : generateUUID()
    attempt.current = { amountVnd: pendingAmount, key }
    setSubmitting(true)
    setPinError(null)
    try {
      if (channel === "DIRECT_DEMO") {
        const posted = await topUpWallet(transitAccountId, pendingAmount, pin, key)
        attempt.current = null
        setPendingAmount(null)
        setDirect(posted)
        onCredited(posted)
        return
      }
      const request = await createTopUpRequest(transitAccountId, pendingAmount, pin, key)
      attempt.current = null
      if (!request.paymentUrl || !request.paymentUrl.startsWith("https://qcgateway.zalopay.vn/openinapp?order=") || !request.appTransId) {
        throw new Error(t("wallet.gatewayPageMissing", { fallback: "Cổng ZaloPay không trả về trang thanh toán. Ví chưa được cộng tiền." }))
      }
      setPendingAmount(null)
      setPendingRefresh((value) => value + 1)
      openQr(request)
    } catch (err) {
      setPinError(
        err instanceof ApiError && err.message ? err.message : err instanceof Error && err.message ? err.message : t("wallet.topUpError", { fallback: "Nạp tiền thất bại, vui lòng thử lại" }),
      )
    } finally {
      setSubmitting(false)
    }
  }

  const openQr = (request: TopUpRequestDto) => {
    if (!request.paymentUrl || !request.appTransId) return
    router.push({
      pathname: "/pay",
      params: { appTransId: request.appTransId },
    })
  }

  if (direct) {
    return (
      <Card>
        <TopUpOutcome
          kind="paid"
          amountVnd={direct.postedAmountVnd ?? 0}
          appTransId={String(direct.ledgerEntryId ?? "—")}
          paidAt={direct.updatedAt}
          balanceVnd={direct.balanceVnd}
          sandbox={false}
          onBackToWallet={() => {
            setDirect(null)
            onDone()
          }}
          onTopUpMore={() => {
            setDirect(null)
            setAmountText("")
          }}
        />
        <AlertBox kind="warning" message={t("wallet.receiptDirectDemo", { fallback: "Nạp trực tiếp (chế độ demo)" })} />
      </Card>
    )
  }

  if (pinSet === null) {
    return (
      <Card>
        <Skeleton rows={2} />
      </Card>
    )
  }

  if (!pinSet) {
    return (
      <Card style={{ gap: 12 }}>
        <AlertBox kind="warning" message={t("wallet.pin.required", { fallback: "Bạn cần thiết lập mã PIN trước khi nạp tiền" })} />
        <Button kind="primary" title={t("wallet.pin.setupNow", { fallback: "Thiết lập mã PIN ngay" })} onPress={() => setSetupOpen(true)} />
        <PinSetupSheet
          visible={setupOpen}
          transitAccountId={transitAccountId}
          onClose={() => setSetupOpen(false)}
          onDone={() => {
            setSetupOpen(false)
            setPinSet(true)
          }}
        />
      </Card>
    )
  }

  return (
    <Card style={{ gap: 14 }}>
      <Text variant="heading">{t("wallet.topUpTitle", { fallback: "Nạp tiền vào ví" })}</Text>
      {channel === "GATEWAY_SANDBOX" ? <AlertBox kind="info" message={t("wallet.sandboxNotice", { fallback: "SANDBOX: tiền giả lập qua cổng ZaloPay, không phải tiền thật." })} /> : null}
      {channel === "DIRECT_DEMO" ? <AlertBox kind="warning" message={t("wallet.directDemoNotice", { fallback: "Chế độ demo: tiền được cộng ngay, không qua cổng thanh toán." })} /> : null}
      {channel === "NONE" ? (
        <AlertBox kind="warning" message={t("wallet.channelNone", { fallback: "Nạp tiền hiện chưa khả dụng. Vui lòng thử lại sau." })} />
      ) : (
        <>
          {channel === "GATEWAY_SANDBOX" || channel === "GATEWAY_LIVE" ? (
            <PendingTopUps transitAccountId={transitAccountId} refreshToken={pendingRefresh} onResume={openQr} />
          ) : null}
          <View style={styles.chips}>
            {QUICK_AMOUNTS_VND.map((value) => (
              <Pressable
                key={value}
                accessibilityRole="button"
                accessibilityState={{ selected: amount === value }}
                onPress={() => {
                  setAmountText(String(value))
                  setAmountError(null)
                }}
                style={[styles.chip, amount === value ? styles.chipOn : null]}
              >
                <Text variant="body" color={amount === value ? colors.textInverse : colors.text} style={{ fontWeight: "600", fontVariant: ["tabular-nums"] }}>
                  {formatVnd(value)}
                </Text>
              </Pressable>
            ))}
          </View>
          <TextField
            label={t("wallet.amountPlaceholder", { fallback: "Nhập số tiền cần nạp" })}
            value={amount ? amount.toLocaleString("vi-VN") : ""}
            onChangeText={(text) => {
              setAmountText(text)
              setAmountError(null)
            }}
            error={amountError}
            keyboardType="number-pad"
            placeholder="0"
            maxLength={12}
          />
          <Button kind="primary" title={t("wallet.topUpButton", { fallback: "Nạp tiền" })} onPress={() => startPin(amount)} />
        </>
      )}
      <PinConfirmSheet
        visible={pendingAmount != null}
        amountText={pendingAmount?.toLocaleString("vi-VN") ?? ""}
        submitting={submitting}
        error={pinError}
        onClose={() => setPendingAmount(null)}
        onConfirm={(pin) => void confirm(pin)}
      />
    </Card>
  )
}

const styles = StyleSheet.create({
  chips: { flexDirection: "row", gap: 8 },
  chip: { flex: 1, minHeight: MIN_TOUCH - 4, borderRadius: radius.pill, borderWidth: 1, borderColor: colors.border, alignItems: "center", justifyContent: "center", backgroundColor: colors.surface },
  chipOn: { backgroundColor: colors.primary, borderColor: colors.primary },
})
