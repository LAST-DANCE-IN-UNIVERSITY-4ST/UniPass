import { useCallback, useEffect, useRef, useState } from "react"
import { Alert, Pressable, StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, EmptyState, Field, FieldList, Icon, Sheet, Skeleton, Tag, Text, type Tone } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { generateUUID } from "../../lib/util/uuid"
import { cancelTicket, listMyTickets } from "../../services/ticketOrderService"
import { colors, radius } from "../../theme/tokens"
import type { PassengerTicket, PassengerTicketStatus } from "../../types/ticket"
import { formatDateTime } from "../clearing/lib/clearingFormat"
import { useNow } from "../home/useNow"
import { formatVnd } from "../wallet/lib/ledgerLabel"
import { productHint, productLabel, ticketStatusLabel, ticketStatusNote } from "./lib/productLabel"
import { formatCountdown, groupTickets } from "./lib/ticketGrouping"

const PAGE_SIZE = 100
const ENDED_PREVIEW = 5

const TONE: Record<PassengerTicketStatus, Tone> = { ISSUED: "info", ACTIVE: "success", EXHAUSTED: "warning", EXPIRED: "neutral", CANCELLED: "danger", REFUNDED: "danger" }

/**
 * The rider's tickets in two groups: "In use" with a countdown, then "Expired" (UNI-72 Q1, UNI-80 Q11). The clock only decides how a
 * ticket is shown; the server decides whether a tap is accepted. A ticket not yet tapped can be cancelled with a full refund.
 */
export function MyTickets({ refreshToken, onBuy }: { refreshToken: number; onBuy: () => void }) {
  const { t } = useTranslation()
  const now = useNow(60_000)
  const [items, setItems] = useState<PassengerTicket[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [detail, setDetail] = useState<PassengerTicket | null>(null)
  const [showAllEnded, setShowAllEnded] = useState(false)
  const [cancellingId, setCancellingId] = useState<string | null>(null)
  // One key per ticket, reused on a retry of the same cancel attempt (same contract as the web).
  const cancelKeys = useRef<Map<string, string>>(new Map())

  const load = useCallback(async () => {
    setError(null)
    try {
      const result = await listMyTickets(0, PAGE_SIZE)
      setItems(result.items)
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("ticket.loadError", { fallback: "Không tải được danh sách vé" }))
    } finally {
      setLoading(false)
    }
  }, [t])

  useEffect(() => {
    void load()
  }, [load, refreshToken])

  const cancel = async (ticket: PassengerTicket) => {
    let key = cancelKeys.current.get(ticket.passengerTicketId)
    if (!key) {
      key = generateUUID()
      cancelKeys.current.set(ticket.passengerTicketId, key)
    }
    setCancellingId(ticket.passengerTicketId)
    setError(null)
    try {
      const cancelled = await cancelTicket(ticket.passengerTicketId, key)
      cancelKeys.current.delete(ticket.passengerTicketId)
      setItems((current) => current.map((item) => (item.passengerTicketId === ticket.passengerTicketId ? cancelled : item)))
      setDetail(null)
    } catch (err) {
      setError(err instanceof ApiError && err.message ? err.message : t("ticket.cancelError", { fallback: "Hủy vé thất bại" }))
    } finally {
      setCancellingId(null)
    }
  }

  const askCancel = (ticket: PassengerTicket) =>
    Alert.alert(
      t("ticket.cancelConfirmTitle", { fallback: "Hủy vé này?" }),
      t("ticket.cancelConfirmDescription", { amount: ticket.pricePaidVnd.toLocaleString("vi-VN"), fallback: "Vé sẽ bị hủy và {{amount}}đ được hoàn lại ngay vào ví của bạn." }),
      [
        { text: t("mobile.keepTicket", { fallback: "Giữ vé" }), style: "cancel" },
        { text: t("ticket.cancelConfirmOk", { fallback: "Hủy vé" }), style: "destructive", onPress: () => void cancel(ticket) },
      ],
    )

  if (loading) {
    return (
      <Card>
        <Skeleton rows={4} />
      </Card>
    )
  }

  const { current, ended } = groupTickets(items, now)
  const shownEnded = showAllEnded ? ended : ended.slice(0, ENDED_PREVIEW)

  return (
    <View style={{ gap: 12 }}>
      {error ? <AlertBox kind="error" message={error} /> : null}
      {items.length === 0 ? (
        <Card style={{ gap: 12 }}>
          <EmptyState icon="schedule" message={t("ticket.myTicketsEmpty", { fallback: "Bạn chưa mua vé nào" })} />
          <Button kind="primary" title={t("ticket.buyTab", { fallback: "Mua vé" })} onPress={onBuy} />
        </Card>
      ) : (
        <>
          <Section title={t("ticket.groupCurrent", { fallback: "Đang dùng" })} empty={t("ticket.groupCurrentEmpty", { fallback: "Chưa có vé đang dùng. Mua vé ở tab Mua vé." })} tickets={current} now={now} onOpen={setDetail} />
          {ended.length > 0 ? (
            <>
              <Section title={t("ticket.groupEnded", { fallback: "Đã hết hạn" })} tickets={shownEnded} now={now} onOpen={setDetail} />
              {ended.length > ENDED_PREVIEW ? (
                <Button
                  kind="link"
                  title={showAllEnded ? t("ticket.endedShowLess", { fallback: "Thu gọn" }) : t("ticket.endedShowAll", { count: ended.length, fallback: "Xem tất cả {{count}} vé" })}
                  onPress={() => setShowAllEnded((value) => !value)}
                />
              ) : null}
            </>
          ) : null}
        </>
      )}

      <Sheet visible={detail != null} title={t("ticket.detailTitle", { fallback: "Chi tiết vé" })} onClose={() => setDetail(null)}>
        {detail ? (
          <View style={{ gap: 12 }}>
            <View style={styles.slip}>
              <Text variant="caption" color="rgba(255,255,255,0.85)">
                {t("ticket.detailKind", { fallback: "Vé liên thông" })}
              </Text>
              <Text variant="title" color={colors.textInverse}>
                {productLabel(t, detail.productCode)}
              </Text>
              <Text variant="caption" color="rgba(255,255,255,0.85)">
                {productHint(t, detail.productCode)}
              </Text>
            </View>
            <Tag tone={TONE[detail.status]} label={ticketStatusLabel(t, detail.status)} />
            <FieldList>
              <Field label={t("ticket.ticketNoLabel", { fallback: "Mã vé" })}>{detail.ticketNo}</Field>
              <Field label={t("ticket.pricePaidLabel", { fallback: "Đã thanh toán" })} strong>
                {formatVnd(detail.pricePaidVnd)}
              </Field>
              <Field label={t("ticket.riderClassLabel", { fallback: "Đối tượng" })}>
                {detail.riderClass === "PRIORITY" ? t("ticket.riderClassPriority", { fallback: "Ưu tiên" }) : t("ticket.riderClassStandard", { fallback: "Phổ thông" })}
              </Field>
              <Field label={t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}>{formatDateTime(detail.purchasedAt)}</Field>
              {detail.validFrom ? <Field label={t("card.validFrom", { fallback: "Bắt đầu" })}>{formatDateTime(detail.validFrom)}</Field> : null}
              {detail.validTo ? <Field label={t("card.validTo", { fallback: "Hết hạn" })}>{formatDateTime(detail.validTo)}</Field> : null}
              <Field label={t("ticket.detailScopeLabel", { fallback: "Phạm vi" })}>{t("ticket.detailScope", { fallback: "Xe buýt và metro trong thành phố" })}</Field>
            </FieldList>
            <Text variant="muted">{ticketStatusNote(t, detail.status)}</Text>
            {detail.status === "ISSUED" ? <Button kind="danger" loading={cancellingId === detail.passengerTicketId} title={t("ticket.cancelAction", { fallback: "Hủy vé" })} onPress={() => askCancel(detail)} /> : null}
          </View>
        ) : null}
      </Sheet>
    </View>
  )
}

function Section({ title, empty, tickets, now, onOpen }: { title: string; empty?: string; tickets: PassengerTicket[]; now: number; onOpen: (ticket: PassengerTicket) => void }) {
  const { t } = useTranslation()
  return (
    <Card style={{ gap: 4 }}>
      <Text variant="label">{`${title.toUpperCase()} (${tickets.length})`}</Text>
      {tickets.length === 0 ? (
        empty ? <Text variant="muted">{empty}</Text> : null
      ) : (
        tickets.map((ticket, index) => {
          const countdown = ticket.status === "ACTIVE" ? formatCountdown(t, ticket.validTo, now) : ""
          return (
            <Pressable key={ticket.passengerTicketId} accessibilityRole="button" onPress={() => onOpen(ticket)} style={[styles.row, index < tickets.length - 1 ? styles.divider : null]}>
              <View style={styles.icon}>
                <Icon name="schedule" size={20} color={colors.primary} />
              </View>
              <View style={{ flex: 1, gap: 2 }}>
                <Text variant="body" style={{ fontWeight: "600" }}>
                  {productLabel(t, ticket.productCode)}
                </Text>
                <Text variant="caption" style={{ fontFamily: "monospace" }}>
                  {ticket.ticketNo}
                </Text>
                {countdown ? (
                  <Text variant="caption" color={colors.primary} style={{ fontWeight: "700" }}>{`${t("ticket.countdownLabel", { fallback: "Còn lại" })}: ${countdown}`}</Text>
                ) : (
                  <Text variant="caption">{`${t("ticket.purchasedAtLabel", { fallback: "Ngày mua" })}: ${formatDateTime(ticket.purchasedAt)}`}</Text>
                )}
              </View>
              <View style={{ alignItems: "flex-end", gap: 4 }}>
                <Tag tone={TONE[ticket.status]} label={ticketStatusLabel(t, ticket.status)} />
                <Text variant="body" color={colors.primary} style={{ fontWeight: "700", fontVariant: ["tabular-nums"] }}>
                  {formatVnd(ticket.pricePaidVnd)}
                </Text>
              </View>
            </Pressable>
          )
        })
      )}
    </Card>
  )
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", gap: 12, paddingVertical: 12, minHeight: 64 },
  divider: { borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.border },
  icon: { width: 40, height: 40, borderRadius: radius.md, backgroundColor: colors.primarySoft, alignItems: "center", justifyContent: "center" },
  slip: { backgroundColor: colors.primary, borderRadius: radius.lg, padding: 18, gap: 4 },
})
