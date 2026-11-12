import { useRouter } from "expo-router"
import { useEffect, useMemo, useRef, useState } from "react"
import { Pressable, StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, Icon, Skeleton, Text, type IconName } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { generateUUID } from "../../lib/util/uuid"
import { payTicketOrder, placeTicketOrder } from "../../services/ticketOrderService"
import { fetchMyTransitAccount } from "../../services/transitAccountService"
import { colors, MIN_TOUCH, radius } from "../../theme/tokens"
import type { PayTicketOrderResult, TicketOrder } from "../../types/ticket"
import { formatDateTime } from "../clearing/lib/clearingFormat"
import { formatVnd } from "../wallet/lib/ledgerLabel"
import { PRODUCT_CODES, productHint, productLabel } from "./lib/productLabel"
import { ticketErrorCode, ticketErrorMessage } from "./lib/ticketErrorMessage"

type ProductCode = "MULTI_DAY" | "MULTI_WEEK" | "MULTI_MONTH"
const CODES = PRODUCT_CODES as ProductCode[]
const ICON: Record<ProductCode, IconName> = { MULTI_DAY: "car", MULTI_WEEK: "calendar", MULTI_MONTH: "schedule" }
const FACE: Record<ProductCode, { span: string; unitKey: string; unitFallback: string }> = {
  MULTI_DAY: { span: "1", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_WEEK: { span: "7", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_MONTH: { span: "1", unitKey: "ticket.passUnitMonth", unitFallback: "tháng" },
}

/**
 * Buy a ticket in three steps, as on the web: choose the product, confirm the order (the price comes from the server, never from the
 * app), pay from the wallet. A new order and a repeated "pay" use stable idempotency keys, so a lost answer never charges twice.
 */
export function BuyTicket({ onBought }: { onBought: () => void }) {
  const { t } = useTranslation()
  const router = useRouter()
  const [accountId, setAccountId] = useState<string | null>(null)
  const [accountError, setAccountError] = useState(false)
  const [selected, setSelected] = useState<ProductCode>("MULTI_MONTH")
  const [placing, setPlacing] = useState(false)
  const [order, setOrder] = useState<TicketOrder | null>(null)
  const [paying, setPaying] = useState(false)
  const [paid, setPaid] = useState<PayTicketOrderResult | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [insufficient, setInsufficient] = useState(false)
  // A fresh order key per product choice; one pay key per order, kept across retried presses.
  const orderKey = useMemo(() => `${selected}-${generateUUID()}`, [selected])
  const payKey = useRef<{ orderId: string; key: string } | null>(null)

  useEffect(() => {
    let cancelled = false
    fetchMyTransitAccount().then(
      (account) => {
        if (!cancelled) setAccountId(account.transitAccountId)
      },
      () => {
        if (!cancelled) setAccountError(true)
      },
    )
    return () => {
      cancelled = true
    }
  }, [])

  const place = async () => {
    if (!accountId) return
    setPlacing(true)
    setError(null)
    try {
      setOrder(await placeTicketOrder(accountId, selected, orderKey))
    } catch (err) {
      setError(ticketErrorMessage(err, t))
    } finally {
      setPlacing(false)
    }
  }

  const pay = async () => {
    if (!order) return
    if (payKey.current?.orderId !== order.ticketOrderId) payKey.current = { orderId: order.ticketOrderId, key: generateUUID() }
    setPaying(true)
    setError(null)
    setInsufficient(false)
    try {
      setPaid(await payTicketOrder(order.ticketOrderId, payKey.current.key))
      onBought()
    } catch (err) {
      setInsufficient(ticketErrorCode(err) === "INSUFFICIENT_BALANCE")
      setError(ticketErrorMessage(err, t))
    } finally {
      setPaying(false)
    }
  }

  const reset = () => {
    setOrder(null)
    setPaid(null)
    setError(null)
    setInsufficient(false)
  }

  if (accountError) return <AlertBox kind="error" message={t("ticket.genericError", { fallback: "Có lỗi xảy ra, vui lòng thử lại" })} />
  if (!accountId) {
    return (
      <Card>
        <Skeleton rows={3} />
      </Card>
    )
  }

  const step = paid ? 3 : order ? 2 : 1

  return (
    <View style={{ gap: 12 }}>
      <Steps current={step} labels={[t("ticket.stepChoose", { fallback: "Chọn loại vé" }), t("ticket.stepConfirm", { fallback: "Xác nhận & thanh toán" })]} />
      {error ? <AlertBox kind="error" message={error} /> : null}

      {paid ? (
        <Card style={{ gap: 12 }}>
          <AlertBox kind="success" message={t("ticket.paymentSuccessTitle", { fallback: "Mua vé thành công" })} />
          {paid.tickets.map((ticket) => (
            <View key={ticket.passengerTicketId} style={styles.receipt}>
              <Text variant="heading">{productLabel(t, ticket.productCode)}</Text>
              <Text variant="caption">{`${t("ticket.ticketNoLabel", { fallback: "Mã vé" })}: ${ticket.ticketNo}`}</Text>
              <Text variant="caption">{`${t("ticket.orderNoLabel", { fallback: "Mã đơn hàng" })}: ${paid.order.orderNo}`}</Text>
              <Text variant="caption">{`${t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}: ${formatDateTime(ticket.purchasedAt)}`}</Text>
              <Text variant="title" color={colors.primary}>
                {formatVnd(ticket.pricePaidVnd)}
              </Text>
            </View>
          ))}
          <Button kind="primary" title={t("ticket.viewDetail", { fallback: "Xem vé của tôi" })} onPress={() => router.replace({ pathname: "/tickets", params: { tab: "mine" } })} />
          <Button title={t("ticket.buyAnother", { fallback: "Mua vé khác" })} onPress={reset} />
        </Card>
      ) : order ? (
        <Card style={{ gap: 14 }}>
          <Text variant="heading">{t("ticket.orderSummaryTitle", { fallback: "Xác nhận đơn hàng" })}</Text>
          <View style={styles.price}>
            <Text variant="caption" color="rgba(255,255,255,0.85)">
              {t("ticket.passScope", { fallback: "Buýt + Metro" })}
            </Text>
            <Text variant="amount" color={colors.textInverse}>
              {formatVnd(order.totalAmountVnd)}
            </Text>
            <Text variant="body" color={colors.textInverse}>
              {t("ticket.priceLabel", { fallback: "Số tiền cần trả" })}
            </Text>
          </View>
          {order.lines.map((line) => (
            <View key={line.lineNo} style={styles.line}>
              <View>
                <Text variant="caption">{t("ticket.chooseProduct", { fallback: "Loại vé" })}</Text>
                <Text variant="heading">{productLabel(t, line.productCode)}</Text>
              </View>
              <Text variant="caption">{line.riderClass === "PRIORITY" ? t("ticket.riderClassPriority", { fallback: "Ưu tiên" }) : t("ticket.riderClassStandard", { fallback: "Phổ thông" })}</Text>
            </View>
          ))}
          {insufficient ? <Button title={t("ticket.goToWallet", { fallback: "Nạp tiền vào ví" })} onPress={() => router.push({ pathname: "/wallet", params: { tab: "topup" } })} /> : null}
          <Button kind="primary" loading={paying} title={t("ticket.payWithWallet", { fallback: "Thanh toán bằng ví" })} onPress={() => void pay()} />
          <Button title={t("ticket.changeSelection", { fallback: "Chọn lại" })} onPress={reset} />
        </Card>
      ) : (
        <Card style={{ gap: 12 }}>
          <Text variant="heading">{t("ticket.shopTitle", { fallback: "Chọn thẻ vé" })}</Text>
          <Text variant="muted">{t("ticket.shopHint", { fallback: "Một thẻ dùng cho cả buýt và metro. Giá do hệ thống báo ở bước xác nhận, không tính trên màn này." })}</Text>
          {CODES.map((code) => {
            const active = selected === code
            const face = FACE[code]
            return (
              <Pressable
                key={code}
                accessibilityRole="radio"
                accessibilityState={{ selected: active }}
                onPress={() => setSelected(code)}
                style={[styles.product, active ? styles.productOn : null]}
              >
                <View style={[styles.face, { backgroundColor: active ? colors.primary : colors.primaryDark }]}>
                  <Icon name={ICON[code]} size={16} color={colors.textInverse} />
                  <Text variant="title" color={colors.textInverse} style={{ fontVariant: ["tabular-nums"] }}>
                    {face.span}
                  </Text>
                  <Text variant="caption" color={colors.textInverse}>
                    {t(face.unitKey, { fallback: face.unitFallback })}
                  </Text>
                </View>
                <View style={{ flex: 1, gap: 2 }}>
                  <Text variant="caption" color={colors.primaryDark} style={{ fontWeight: "700" }}>
                    {t("ticket.passScope", { fallback: "Buýt + Metro" })}
                  </Text>
                  <Text variant="heading">{productLabel(t, code)}</Text>
                  <Text variant="muted">{productHint(t, code)}</Text>
                </View>
                <Icon name={active ? "check-circle" : "minus-circle"} size={22} color={active ? colors.primary : colors.border} />
              </Pressable>
            )
          })}
          <Button kind="primary" loading={placing} title={t("ticket.continue", { fallback: "Xem giá và tiếp tục" })} onPress={() => void place()} />
          <Text variant="caption" align="center">
            {t("ticket.intermodalHint", { fallback: "Vé liên thông áp dụng cho xe buýt và metro trong thành phố." })}
          </Text>
        </Card>
      )}
    </View>
  )
}

function Steps({ current, labels }: { current: number; labels: string[] }) {
  return (
    <View style={styles.steps}>
      {labels.map((label, index) => {
        const done = current > index + 1
        const active = current === index + 1 || (current === 3 && index === labels.length - 1)
        return (
          <View key={label} style={styles.step}>
            <View style={[styles.dot, done || active ? styles.dotOn : null]}>
              {done ? <Icon name="check" size={12} color={colors.textInverse} /> : <Text variant="caption" color={active ? colors.textInverse : colors.textMuted}>{String(index + 1)}</Text>}
            </View>
            <Text variant="caption" color={active || done ? colors.text : colors.textMuted} style={{ fontWeight: active ? "700" : "400" }}>
              {label}
            </Text>
          </View>
        )
      })}
    </View>
  )
}

const styles = StyleSheet.create({
  steps: { flexDirection: "row", gap: 16, alignItems: "center" },
  step: { flexDirection: "row", alignItems: "center", gap: 6 },
  dot: { width: 22, height: 22, borderRadius: 11, backgroundColor: colors.surfaceMuted, alignItems: "center", justifyContent: "center" },
  dotOn: { backgroundColor: colors.primary },
  product: { flexDirection: "row", alignItems: "center", gap: 12, padding: 12, borderRadius: radius.lg, borderWidth: 2, borderColor: colors.border, minHeight: MIN_TOUCH * 2 },
  productOn: { borderColor: colors.primary },
  face: { width: 68, alignSelf: "stretch", borderRadius: radius.md, alignItems: "center", justifyContent: "center", paddingVertical: 8 },
  price: { backgroundColor: colors.primary, borderRadius: radius.lg, padding: 18, gap: 4 },
  line: { flexDirection: "row", justifyContent: "space-between", alignItems: "center" },
  receipt: { gap: 2, padding: 12, borderRadius: radius.md, backgroundColor: colors.surfaceMuted },
})
