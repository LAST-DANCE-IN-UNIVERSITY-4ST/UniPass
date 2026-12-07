import * as Clipboard from "expo-clipboard"
import { useState } from "react"
import { ActivityIndicator, Pressable, StyleSheet, View } from "react-native"
import { Button, Field, FieldList, Icon, Text } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { colors, radius } from "../../theme/tokens"
import { formatDateTime } from "../clearing/lib/clearingFormat"
import { formatVnd } from "./lib/ledgerLabel"
import { shortOrderCode } from "./lib/topUpFlow"

export type OutcomeKind = "paid" | "pending" | "failed" | "expired"

export interface TopUpOutcomeProps {
  kind: OutcomeKind
  amountVnd: number
  /** Full ZaloPay order code; shown short, copied in full. */
  appTransId: string
  paidAt?: string | null
  balanceVnd?: number | null
  /** True when the money is simulated; the screen says so. */
  sandbox: boolean
  onBackToWallet: () => void
  /** "Hiện mã QR lên xe ngay" after a credit, so the rider can board. */
  onShowQr?: () => void
  onTopUpMore?: () => void
  onReceipt?: () => void
  onRestart?: () => void
  onCheckAgain?: () => void
  checking?: boolean
}

const TONE = {
  paid: { ring: colors.successSoft, disc: colors.success },
  pending: { ring: colors.infoSoft, disc: colors.info },
  failed: { ring: colors.dangerSoft, disc: colors.danger },
  expired: { ring: colors.warningSoft, disc: colors.warning },
} as const

/**
 * The end screen of a top-up, the same layout as the web's: one big status mark, the amount, a few plain lines, then the
 * buttons. No raw code is shown; the order code is short and the full one is behind the copy button.
 */
export function TopUpOutcome(props: TopUpOutcomeProps) {
  const { t } = useTranslation()
  const { kind, amountVnd, appTransId, paidAt, balanceVnd, sandbox } = props
  const [copied, setCopied] = useState(false)
  const tone = TONE[kind]

  const title = {
    paid: t("wallet.outcome.paidTitle", { fallback: "Nạp tiền thành công" }),
    pending: t("wallet.outcome.pendingTitle", { fallback: "Đang xác nhận thanh toán" }),
    failed: t("wallet.outcome.failedTitle", { fallback: "Nạp tiền không thành công" }),
    expired: t("wallet.outcome.expiredTitle", { fallback: "Mã QR đã hết hạn" }),
  }[kind]
  const note = {
    paid: t("wallet.outcome.paidNote", { fallback: "Số tiền đã được cộng vào ví UniPass của bạn." }),
    pending: t("wallet.outcome.pendingNote", {
      fallback: "Nếu bạn đã thanh toán, số dư sẽ tự cập nhật khi ZaloPay xác nhận. Bạn có thể kiểm tra lại hoặc về ví.",
    }),
    failed: t("wallet.outcome.failedNote", {
      fallback: "Ví của bạn chưa được cộng tiền. Nếu đã bị trừ tiền ở ZaloPay, số dư sẽ tự cập nhật khi ZaloPay xác nhận.",
    }),
    expired: t("wallet.outcome.expiredNote", {
      fallback: "Ví của bạn chưa được cộng tiền. Tạo mã mới để nạp tiếp; bạn sẽ nhập lại mã PIN.",
    }),
  }[kind]

  const copyCode = async () => {
    await Clipboard.setStringAsync(appTransId)
    setCopied(true)
    setTimeout(() => setCopied(false), 2_000)
  }

  return (
    <View style={styles.wrap} accessibilityLiveRegion="polite">
      <View style={[styles.ring, { backgroundColor: tone.ring }]}>
        <View style={[styles.disc, { backgroundColor: tone.disc }]}>
          {kind === "pending" ? (
            <ActivityIndicator color={colors.textInverse} size="large" />
          ) : (
            <Icon name={kind === "paid" ? "check" : kind === "failed" ? "close" : "exclamation"} size={34} color={colors.textInverse} />
          )}
        </View>
      </View>

      <Text variant="title" align="center">
        {title}
      </Text>
      <Text variant="amount" color={kind === "paid" ? colors.success : colors.text} align="center">
        {`${kind === "paid" ? "+" : ""}${formatVnd(amountVnd)}`}
      </Text>
      <Text variant="muted" align="center">
        {note}
      </Text>

      <View style={styles.list}>
        <FieldList>
          <Field label={t("wallet.outcome.method", { fallback: "Nguồn tiền" })}>ZaloPay</Field>
          {kind === "paid" && paidAt ? <Field label={t("wallet.outcome.time", { fallback: "Thời gian" })}>{formatDateTime(paidAt)}</Field> : null}
          {kind === "paid" && balanceVnd != null ? (
            <Field label={t("wallet.outcome.balance", { fallback: "Số dư ví hiện tại" })} strong>
              {formatVnd(balanceVnd)}
            </Field>
          ) : null}
          <Field label={t("wallet.outcome.code", { fallback: "Mã giao dịch" })}>
            <Pressable accessibilityRole="button" accessibilityLabel={t("wallet.scan.copyCode", { fallback: "Sao chép mã giao dịch" })} onPress={() => void copyCode()} style={styles.code}>
              <Text variant="body" style={styles.mono}>
                {shortOrderCode(appTransId)}
              </Text>
              <Icon name={copied ? "check" : "copy"} size={16} color={copied ? colors.success : colors.textMuted} />
            </Pressable>
          </Field>
        </FieldList>
      </View>

      <View style={styles.actions}>
        {kind === "pending" && props.onCheckAgain ? (
          <Button kind="primary" loading={props.checking} title={t("wallet.result.checkAgain", { fallback: "Kiểm tra lại" })} onPress={props.onCheckAgain} />
        ) : null}
        {(kind === "failed" || kind === "expired") && props.onRestart ? (
          <Button kind="primary" title={t("wallet.scan.restart", { fallback: "Tạo mã mới" })} onPress={props.onRestart} />
        ) : null}
        {kind === "paid" && props.onShowQr ? (
          <Button kind="primary" title={t("wallet.showBoardingQr", { fallback: "Hiện mã QR lên xe ngay" })} onPress={props.onShowQr} />
        ) : null}
        <Button
          kind={kind === "paid" && props.onShowQr ? "default" : kind === "paid" ? "primary" : "default"}
          title={t("wallet.scan.backToWallet", { fallback: "Về ví" })}
          onPress={props.onBackToWallet}
        />
        {kind === "paid" && props.onReceipt ? <Button title={t("wallet.result.viewReceipt", { fallback: "Xem biên lai" })} onPress={props.onReceipt} /> : null}
        {kind === "paid" && props.onTopUpMore ? <Button kind="link" title={t("wallet.outcome.topUpMore", { fallback: "Nạp thêm" })} onPress={props.onTopUpMore} /> : null}
      </View>
    </View>
  )
}

const styles = StyleSheet.create({
  wrap: { alignItems: "center", gap: 10, paddingVertical: 12 },
  ring: { width: 104, height: 104, borderRadius: 52, alignItems: "center", justifyContent: "center", marginBottom: 6 },
  disc: { width: 68, height: 68, borderRadius: 34, alignItems: "center", justifyContent: "center" },
  badge: { paddingHorizontal: 12, paddingVertical: 3, borderRadius: radius.pill, backgroundColor: colors.warningSoft },
  list: { alignSelf: "stretch", marginTop: 10 },
  code: { flexDirection: "row", alignItems: "center", gap: 8, minHeight: 44 },
  mono: { fontFamily: "monospace" },
  actions: { alignSelf: "stretch", gap: 8, marginTop: 14 },
})
