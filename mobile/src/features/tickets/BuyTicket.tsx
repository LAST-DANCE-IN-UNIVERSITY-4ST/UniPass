import { useRouter } from "expo-router"
import { useEffect, useMemo, useRef, useState } from "react"
import { Pressable, StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, Icon, Skeleton, Text, TextField, type IconName } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { generateUUID } from "../../lib/util/uuid"
import { getMyIdentityStatus } from "../../services/identityService"
import { listMyEntitlements } from "../../services/entitlementService"
import { listLegalBasis, payTicketOrder, placeTicketOrder } from "../../services/ticketOrderService"
import type { LegalDocumentDto } from "../../types/ticket"
import { fetchMyTransitAccount } from "../../services/transitAccountService"
import { colors, MIN_TOUCH, radius } from "../../theme/tokens"
import type { PayTicketOrderResult, TicketOrder } from "../../types/ticket"
import { formatDateTime } from "../clearing/lib/clearingFormat"
import { formatVnd } from "../wallet/lib/ledgerLabel"
import { PRODUCT_CODES, productHint, productLabel } from "./lib/productLabel"
import { BenefitStep } from "./purchase/BenefitStep"
import { FaceStep } from "./purchase/FaceStep"
import { IdentityStep } from "./purchase/IdentityStep"
import { StepShell } from "./purchase/StepShell"
import { SuccessView } from "./purchase/SuccessView"
import { ticketErrorCode, ticketErrorMessage } from "./lib/ticketErrorMessage"

type ProductCode = "MULTI_DAY" | "MULTI_WEEK" | "MULTI_MONTH"
const CODES = PRODUCT_CODES as ProductCode[]
const ICON: Record<ProductCode, IconName> = { MULTI_DAY: "clock-circle", MULTI_WEEK: "calendar", MULTI_MONTH: "schedule" }
const FACE: Record<ProductCode, { span: string; unitKey: string; unitFallback: string }> = {
  MULTI_DAY: { span: "1", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_WEEK: { span: "7", unitKey: "ticket.passUnitDay", unitFallback: "ngày" },
  MULTI_MONTH: { span: "1", unitKey: "ticket.passUnitMonth", unitFallback: "tháng" },
}

/**
 * Buy a ticket in three steps, as on the web: choose the product, confirm the order (the price comes from the server, never from the
 * app), pay from the wallet. A new order and a repeated "pay" use stable idempotency keys, so a lost answer never charges twice.
 */
type Phase = "pick" | "identity" | "benefit" | "face" | "confirm"

export function BuyTicket({
  onBought,
  onBusyChange,
  onIdentityVerified,
}: {
  onBought: () => void
  /** True from the first step after picking a ticket until the purchase is done: the home screen hides the QR meanwhile (UNI-90). */
  onBusyChange?: (busy: boolean) => void
  /** Called once the citizen ID is verified: the QR card is activated then, a ticket is not needed first (UNI-90). */
  onIdentityVerified?: () => void
}) {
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
  // The legal documents behind the prices come from tblLegalDocument (UNI-90 Q14); a failed load only hides the lines.
  const [legalBasis, setLegalBasis] = useState<LegalDocumentDto[]>([])
  useEffect(() => {
    let cancelled = false
    void listLegalBasis().then(
      (rows) => {
        if (!cancelled) setLegalBasis(rows)
      },
      () => undefined,
    )
    return () => {
      cancelled = true
    }
  }, [])
  const [phase, setPhase] = useState<Phase>("pick")
  const [facePhotoApplicationId, setFacePhotoApplicationId] = useState<string | null>(null)
  const [identityApproved, setIdentityApproved] = useState(false)
  const [pin, setPin] = useState("")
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

  useEffect(() => {
    onBusyChange?.(phase !== "pick" && !paid)
  }, [phase, paid, onBusyChange])

  // After the ticket is picked: skip the ID step when the ID is verified already (UNI-90 Q11).
  const afterPick = async () => {
    setError(null)
    try {
      const status = await getMyIdentityStatus()
      const approved = status.verifiedEnoughForEntitlement || status.reviewStatus === "APPROVED"
      setIdentityApproved(approved)
      if (approved) onIdentityVerified?.()
      setPhase(approved ? "benefit" : "identity")
    } catch {
      setPhase("identity")
    }
  }

  const afterIdentity = async () => {
    setIdentityApproved(true)
    try {
      const rows = await listMyEntitlements()
      const now = Date.now()
      const approved = rows.some((row) => row.approvalStatus === "APPROVED" && (row.validTo == null || new Date(row.validTo).getTime() > now))
      if (approved) toConfirm()
      else setPhase("benefit")
    } catch {
      setPhase("benefit")
    }
  }

  // The order is placed when the rider reaches the confirm step, so the price already knows an approved concession.
  const toConfirm = () => {
    setPhase("confirm")
    if (!order) void place()
  }

  // Face photos belong to a concession application: with no pending one the rider goes straight to the confirm step.
  const afterBenefit = (pendingApplicationId: string | null) => {
    setFacePhotoApplicationId(pendingApplicationId)
    if (pendingApplicationId) setPhase("face")
    else toConfirm()
  }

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
      setPaid(await payTicketOrder(order.ticketOrderId, payKey.current.key, pin || undefined))
      onBought()
    } catch (err) {
      setInsufficient(ticketErrorCode(err) === "INSUFFICIENT_BALANCE")
      setError(ticketErrorMessage(err, t))
    } finally {
      setPaying(false)
    }
  }

  const reset = () => {
    setPhase("pick")
    setPin("")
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

  const labels = [
    t("ticket.stepChoose", { fallback: "Chọn loại vé" }),
    t("ticket.purchase.stepIdentity", { fallback: "Căn cước" }),
    t("ticket.purchase.stepBenefit", { fallback: "Miễn giảm" }),
    t("ticket.purchase.stepFace", { fallback: "Ảnh khuôn mặt" }),
    t("ticket.stepConfirm", { fallback: "Xác nhận & thanh toán" }),
  ]
  const phaseIndex: Record<Phase, number> = { pick: 1, identity: 2, benefit: 3, face: 4, confirm: 5 }
  const step = paid ? 6 : phaseIndex[phase]
  const needsPin = (order?.totalAmountVnd ?? 0) > 0

  return (
    <View style={{ gap: 12 }}>
      <Steps current={step} labels={labels} />
      {error ? <AlertBox kind="error" message={error} /> : null}

      {paid ? (
        <SuccessView result={paid} onOpenQr={() => router.replace("/tickets")} onBuyAnother={reset} />
      ) : phase === "identity" ? (
        <IdentityStep onContinue={() => void afterIdentity()} onVerified={() => onIdentityVerified?.()} />
      ) : phase === "benefit" ? (
        <BenefitStep identityApproved={identityApproved} onContinue={afterBenefit} />
      ) : phase === "face" ? (
        facePhotoApplicationId ? <FaceStep passengerEntitlementId={facePhotoApplicationId} onContinue={toConfirm} /> : null
      ) : phase === "confirm" && !order ? (
        <Card>
          <Skeleton rows={3} />
        </Card>
      ) : order ? (
        <Card style={{ gap: 14 }}>
          <StepShell icon="check-circle" title={t("ticket.orderSummaryTitle", { fallback: "Xác nhận đơn hàng" })} subtitle={t("ticket.purchase.confirmSubtitle", { fallback: "Kiểm tra lại thông tin vé trước khi thanh toán." })}>
            <View />
          </StepShell>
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
          <View style={styles.info}>
            <Text variant="label">{t("ticket.purchase.infoTitle", { fallback: "Thông tin vé" })}</Text>
            <Text variant="caption">{`${t("ticket.purchase.activation", { fallback: "Kích hoạt" })}: ${t("ticket.purchase.activationValue", { fallback: "Thời hạn vé được tính từ lần quẹt đầu tiên" })}`}</Text>
            <Text variant="label">{t("ticket.purchase.termsTitle", { fallback: "Điều kiện sử dụng" })}</Text>
            <Text variant="caption">{`• ${t("ticket.purchase.term1", { fallback: "Vé ngày, tuần, tháng có hiệu lực từ lần quẹt đầu tiên. Ngày lễ, Tết không được cộng thêm vào số ngày hiệu lực." })}`}</Text>
            <Text variant="caption">{`• ${t("ticket.purchase.term2", { fallback: "Dùng được trên xe buýt có trợ giá và hai tuyến metro 2A, 3.1, bằng thẻ ảo trên điện thoại." })}`}</Text>
            <Text variant="caption">{`• ${t("ticket.purchase.term3", { fallback: "Chỉ vé tháng mới có giá ưu tiên, dành cho đối tượng đã được duyệt hồ sơ." })}`}</Text>
            {legalBasis.length > 0 ? (
              <>
                <Text variant="label">{t("ticket.purchase.legalBasis", { fallback: "Căn cứ pháp lý" })}</Text>
                {legalBasis.map((doc) => (
                  <Text key={doc.documentCode} variant="caption">{`• ${[doc.documentNo, doc.title].filter(Boolean).join(" · ")}`}</Text>
                ))}
              </>
            ) : null}
          </View>
          {needsPin ? (
            <TextField label={t("ticket.purchase.pinLabel", { fallback: "Nhập mã PIN ví để thanh toán" })} value={pin} onChangeText={(value) => setPin(value.replace(/\D/g, "").slice(0, 6))} keyboardType="number-pad" secureTextEntry maxLength={6} />
          ) : null}
          {insufficient ? <Button title={t("ticket.goToWallet", { fallback: "Nạp tiền vào ví" })} onPress={() => router.push({ pathname: "/wallet", params: { tab: "topup" } })} /> : null}
          <Button
            kind="primary"
            loading={paying}
            disabled={needsPin && pin.length !== 6}
            title={needsPin ? t("ticket.payWithWallet", { fallback: "Thanh toán bằng ví" }) : t("ticket.purchase.issueFree", { fallback: "Phát hành vé" })}
            onPress={() => void pay()}
          />
          <Button title={t("ticket.changeSelection", { fallback: "Chọn lại" })} onPress={reset} />
        </Card>
      ) : (
        <Card style={{ gap: 12 }}>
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
          <Button kind="primary" loading={placing} title={t("ticket.continue", { fallback: "Xem giá và tiếp tục" })} onPress={() => void afterPick()} />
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
        const active = current === index + 1 || (current === labels.length + 1 && index === labels.length - 1)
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
  info: { gap: 4, padding: 12, borderRadius: radius.md, backgroundColor: colors.surfaceMuted },
  receipt: { gap: 2, padding: 12, borderRadius: radius.md, backgroundColor: colors.surfaceMuted },
})
