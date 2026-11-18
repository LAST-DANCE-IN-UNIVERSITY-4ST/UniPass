import { useEffect, useState } from "react"
import { StyleSheet, View } from "react-native"
import { Button, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { listPendingTopUps } from "../../services/walletService"
import { colors, radius } from "../../theme/tokens"
import type { TopUpRequestDto } from "../../types/wallet"
import { useNow } from "../home/useNow"
import { formatVnd } from "./lib/ledgerLabel"
import { countdownTone, formatClock, mergePending, remainingSeconds } from "./lib/topUpFlow"

const TONE_COLOR = { normal: colors.info, warning: colors.warning, ended: colors.textMuted } as const

/**
 * Top-ups the rider started and has not paid, still inside the payment window, so leaving the QR screen does not lose the order
 * (UNI-83 Q5). Shows nothing when there is none or the list cannot be read.
 */
export function PendingTopUps({ transitAccountId, refreshToken, onResume }: { transitAccountId: string; refreshToken: number; onResume: (request: TopUpRequestDto) => void }) {
  const { t } = useTranslation()
  const now = useNow(1_000)
  const [items, setItems] = useState<TopUpRequestDto[]>([])

  useEffect(() => {
    let cancelled = false
    void listPendingTopUps(transitAccountId).then(
      (list) => {
        if (!cancelled) setItems(mergePending([], list, Date.now()))
      },
      () => {
        if (!cancelled) setItems([])
      },
    )
    return () => {
      cancelled = true
    }
  }, [transitAccountId, refreshToken])

  const open = mergePending([], items, now)
  if (open.length === 0) return null

  return (
    <View style={{ gap: 8 }}>
      <Text variant="label">{t("wallet.pending.title", { fallback: "Đơn nạp đang chờ thanh toán" }).toUpperCase()}</Text>
      {open.map((request) => {
        const remaining = remainingSeconds(request.expiresAt, now)
        return (
          <View key={request.appTransId} style={styles.row}>
            <View style={{ flex: 1 }}>
              <Text variant="heading" style={{ fontVariant: ["tabular-nums"] }}>
                {formatVnd(request.amountVnd)}
              </Text>
              <Text variant="caption" color={TONE_COLOR[countdownTone(remaining)]}>
                {t("wallet.pending.remaining", { time: formatClock(remaining), fallback: "Còn {{time}}" })}
              </Text>
            </View>
            <Button kind="primary" block={false} title={t("wallet.pending.resume", { fallback: "Tiếp tục thanh toán" })} onPress={() => onResume(request)} />
          </View>
        )
      })}
    </View>
  )
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", gap: 12, padding: 12, borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.surfaceMuted },
})
