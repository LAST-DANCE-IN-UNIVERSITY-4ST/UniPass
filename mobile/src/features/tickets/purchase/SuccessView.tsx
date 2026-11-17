import { StyleSheet, View } from "react-native"
import { Button, Card, Icon, Tag, Text } from "../../../components/ui"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { colors, radius } from "../../../theme/tokens"
import type { PayTicketOrderResult } from "../../../types/ticket"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import { formatVnd } from "../../wallet/lib/ledgerLabel"
import { productLabel } from "../lib/productLabel"

const PASS_SPAN: Record<string, { span: string; unitKey: string; unitFallback: string }> = {
  MULTI_DAY: { span: "1", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_WEEK: { span: "7", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_MONTH: { span: "1", unitKey: "ticket.passUnitMonth", unitFallback: "tháng" },
}

function Row({ label, value, strong = false }: { label: string; value: string; strong?: boolean }) {
  return (
    <View style={styles.row}>
      <Text variant="caption" style={{ flexShrink: 0 }}>{label}</Text>
      <Text variant="body" style={{ fontWeight: strong ? "800" : "600", flexShrink: 1, textAlign: "right" }} color={strong ? colors.primary : colors.text}>
        {value}
      </Text>
    </View>
  )
}

/** The screen after a paid purchase, the same as the web's: banner with the amount, the ticket, the payment facts, what to do next (UNI-90). */
export function SuccessView({ result, onOpenQr, onBuyAnother }: { result: PayTicketOrderResult; onOpenQr: () => void; onBuyAnother: () => void }) {
  const { t } = useTranslation()
  const ticket = result.tickets[0]
  const order = result.order
  const span = ticket ? PASS_SPAN[ticket.productCode] : undefined
  const paidAt = result.payment?.paidAt ?? order.paidAt ?? ticket?.purchasedAt
  const free = order.totalAmountVnd === 0
  const classText = ticket
    ? ticket.riderClass === "PRIORITY"
      ? t("ticket.riderClassPriority", { fallback: "Ưu tiên" })
      : t("ticket.riderClassStandard", { fallback: "Phổ thông" })
    : null

  return (
    <View style={{ gap: 12 }}>
      <View style={styles.hero}>
        <View style={styles.check}>
          <Icon name="check" size={30} color={colors.success} />
        </View>
        <Text variant="title" color={colors.textInverse}>{t("ticket.paymentSuccessTitle", { fallback: "Mua vé thành công" })}</Text>
        <Text variant="caption" color={colors.textInverse} align="center">
          {free ? t("ticket.success.freeSubtitle", { fallback: "Vé miễn phí đã được phát hành." }) : t("ticket.success.subtitle", { fallback: "Đã thanh toán bằng ví UniPass và phát hành vé." })}
        </Text>
        <Text variant="title" color={colors.textInverse} style={{ fontSize: 34, fontVariant: ["tabular-nums"] }}>{formatVnd(order.totalAmountVnd)}</Text>
        {paidAt ? <Text variant="caption" color={colors.textInverse}>{formatDateTime(paidAt)}</Text> : null}
      </View>

      {ticket ? (
        <Card style={{ gap: 10 }}>
          <View style={styles.row}>
            <View style={{ flex: 1 }}>
              <Text variant="caption">{t("ticket.success.yourTicket", { fallback: "Vé của bạn" })}</Text>
              <Text variant="heading">{productLabel(t, ticket.productCode)}</Text>
              <Text variant="caption">{t("ticket.passScope", { fallback: "Buýt + Metro" })}</Text>
            </View>
            <View style={{ gap: 6, alignItems: "flex-end" }}>
              <Tag tone="warning" label={t("ticket.success.statusIssued", { fallback: "Chờ kích hoạt" })} />
              {classText ? <Tag tone="success" label={classText} /> : null}
            </View>
          </View>
          <View style={styles.divider} />
          <Row label={t("ticket.ticketNoLabel", { fallback: "Mã vé" })} value={ticket.ticketNo} />
          <Row
            label={t("ticket.success.validity", { fallback: "Thời hạn sử dụng" })}
            value={span ? `${span.span} ${t(span.unitKey, { fallback: span.unitFallback })} ${t("ticket.success.fromFirstTap", { fallback: "kể từ lần quẹt đầu tiên" })}` : t("ticket.success.activationValue", { fallback: "Tự động ở lần quẹt đầu tiên" })}
          />
          <Row label={t("ticket.success.activation", { fallback: "Kích hoạt" })} value={t("ticket.success.activationValue", { fallback: "Tự động ở lần quẹt đầu tiên" })} />
          <Row label={t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })} value={formatDateTime(ticket.purchasedAt)} />
        </Card>
      ) : null}

      <Card style={{ gap: 10 }}>
        <Text variant="heading">{t("ticket.success.paymentTitle", { fallback: "Thông tin thanh toán" })}</Text>
        <Row label={t("ticket.orderNoLabel", { fallback: "Mã đơn hàng" })} value={order.orderNo} />
        <Row label={t("ticket.success.method", { fallback: "Hình thức" })} value={free ? t("ticket.success.methodFree", { fallback: "Không phải thanh toán" }) : t("ticket.success.methodWallet", { fallback: "Ví UniPass" })} />
        {order.subtotalVnd !== order.totalAmountVnd ? <Row label={t("ticket.success.subtotal", { fallback: "Giá niêm yết" })} value={formatVnd(order.subtotalVnd)} /> : null}
        {order.discountVnd > 0 ? <Row label={t("ticket.success.discount", { fallback: "Miễn giảm" })} value={`-${formatVnd(order.discountVnd)}`} /> : null}
        <Row label={t("ticket.pricePaidLabel", { fallback: "Đã thanh toán" })} value={formatVnd(order.paidAmountVnd)} strong />
        {paidAt ? <Row label={t("ticket.success.paidAt", { fallback: "Thời gian thanh toán" })} value={formatDateTime(paidAt)} /> : null}
        {result.balanceAfterVnd != null ? <Row label={t("ticket.success.balanceAfter", { fallback: "Số dư ví còn lại" })} value={formatVnd(result.balanceAfterVnd)} /> : null}
      </Card>

      <View style={styles.next}>
        <Text variant="heading">{t("ticket.success.nextTitle", { fallback: "Bước tiếp theo" })}</Text>
        {[
          t("ticket.success.step1", { fallback: "Mở mã QR ở mục Vé của tôi." }),
          t("ticket.success.step2", { fallback: "Quẹt mã tại cổng soát vé hoặc đầu đọc trên xe. Vé bắt đầu tính ở lần quẹt đầu tiên." }),
          t("ticket.success.step3", { fallback: "Chưa dùng vé thì có thể hủy và nhận lại tiền đầy đủ ở Vé của tôi, mục Vé đã mua." }),
        ].map((text, index) => (
          <View key={index} style={styles.nextRow}>
            <View style={styles.nextDot}>
              <Text variant="caption" color={colors.textInverse} style={{ fontWeight: "800" }}>{String(index + 1)}</Text>
            </View>
            <Text variant="body" style={{ flex: 1 }}>{text}</Text>
          </View>
        ))}
      </View>

      <Button kind="primary" icon="qrcode" title={t("ticket.success.openQr", { fallback: "Mở mã QR để đi" })} onPress={onOpenQr} />
      <Button title={t("ticket.buyAnother", { fallback: "Mua vé khác" })} onPress={onBuyAnother} />
    </View>
  )
}

const styles = StyleSheet.create({
  hero: { alignItems: "center", gap: 6, padding: 20, borderRadius: radius.lg, backgroundColor: colors.primaryDark },
  check: { width: 60, height: 60, borderRadius: 30, backgroundColor: colors.surface, alignItems: "center", justifyContent: "center" },
  row: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", gap: 12 },
  divider: { height: 1, backgroundColor: colors.border },
  next: { gap: 10, padding: 14, borderRadius: radius.lg, backgroundColor: colors.primarySoft, borderWidth: 1, borderColor: colors.primaryBorder },
  nextRow: { flexDirection: "row", alignItems: "flex-start", gap: 10 },
  nextDot: { width: 24, height: 24, borderRadius: 12, backgroundColor: colors.primary, alignItems: "center", justifyContent: "center" },
})
