import { useCallback, useEffect, useState } from "react"
import { Pressable, StyleSheet, View } from "react-native"
import { AlertBox, Button, Card, EmptyState, Field, FieldList, Segmented, Sheet, Skeleton, Tag, Text, TextField } from "../../components/ui"
import { ApiError } from "../../lib/api/apiClient"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { getWalletLedger } from "../../services/walletService"
import { colors, radius } from "../../theme/tokens"
import type { LedgerCategory, LedgerEntryDto } from "../../types/wallet"
import { formatDateTime } from "../clearing/lib/clearingFormat"
import { formatVnd, ledgerEntryLabel, ledgerStory } from "./lib/ledgerLabel"

const PAGE_SIZE = 10
type Chip = "" | LedgerCategory

/** `dd/mm/yyyy` as a real date, or null. The day is taken in Vietnam time (+07:00), as the web does. */
function parseDay(text: string, endOfDay: boolean): string | null {
  const match = /^(\d{1,2})\/(\d{1,2})\/(\d{4})$/.exec(text.trim())
  if (!match) return null
  const [, day, month, year] = match
  const iso = `${year}-${month.padStart(2, "0")}-${day.padStart(2, "0")}`
  if (Number.isNaN(Date.parse(iso))) return null
  return `${iso}T${endOfDay ? "23:59:59.999" : "00:00:00.000"}+07:00`
}

/**
 * The wallet statement as cards, with the chips All / Top-ups / Spending / Refunds and a date range (UNI-80 Q7). A trip's hold and
 * its release are one card. "Load more" adds the next page.
 */
export function LedgerList({ transitAccountId, refreshToken }: { transitAccountId: string; refreshToken: number }) {
  const { t } = useTranslation()
  const [chip, setChip] = useState<Chip>("")
  const [fromText, setFromText] = useState("")
  const [toText, setToText] = useState("")
  const [items, setItems] = useState<LedgerEntryDto[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [more, setMore] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [detail, setDetail] = useState<LedgerEntryDto | null>(null)

  const from = parseDay(fromText, false)
  const to = parseDay(toText, true)
  const rangeError = (fromText && !from) || (toText && !to)

  const load = useCallback(
    async (nextPage: number) => {
      if (rangeError) return
      if (nextPage === 0) setLoading(true)
      else setMore(true)
      setError(null)
      try {
        const result = await getWalletLedger(transitAccountId, {
          page: nextPage,
          size: PAGE_SIZE,
          from: from ?? undefined,
          to: to ?? undefined,
          category: chip === "" ? undefined : chip,
        })
        setItems((current) => (nextPage === 0 ? result.items : [...current, ...result.items]))
        setTotal(result.totalElements)
        setPage(nextPage)
      } catch (err) {
        setError(err instanceof ApiError && err.message ? err.message : t("wallet.loadError", { fallback: "Không tải được thông tin ví" }))
      } finally {
        setLoading(false)
        setMore(false)
      }
    },
    [transitAccountId, from, to, chip, rangeError, t],
  )

  useEffect(() => {
    void load(0)
  }, [load, refreshToken])

  return (
    <View style={{ gap: 12 }}>
      <Text variant="heading">{t("wallet.ledgerTitle", { fallback: "Lịch sử giao dịch" })}</Text>
      <Segmented<Chip>
        value={chip}
        onChange={setChip}
        options={[
          { value: "", label: t("wallet.filterAll", { fallback: "Tất cả" }) },
          { value: "TOPUP", label: t("wallet.chipTopup", { fallback: "Nạp" }) },
          { value: "SPEND", label: t("wallet.chipSpend", { fallback: "Chi tiêu" }) },
          { value: "REFUND", label: t("wallet.chipRefund", { fallback: "Hoàn" }) },
        ]}
      />
      <View style={styles.range}>
        <View style={{ flex: 1 }}>
          <TextField label={t("wallet.filterFrom", { fallback: "Từ ngày" })} value={fromText} onChangeText={setFromText} placeholder="dd/mm/yyyy" keyboardType="numbers-and-punctuation" maxLength={10} />
        </View>
        <View style={{ flex: 1 }}>
          <TextField label={t("wallet.filterTo", { fallback: "Đến ngày" })} value={toText} onChangeText={setToText} placeholder="dd/mm/yyyy" keyboardType="numbers-and-punctuation" maxLength={10} />
        </View>
      </View>
      {rangeError ? <AlertBox kind="warning" message={t("mobile.dateFormat", { fallback: "Nhập ngày theo dạng dd/mm/yyyy, ví dụ 05/11/2026." })} /> : null}
      {error ? <AlertBox kind="error" message={error} /> : null}

      {loading ? (
        <Skeleton rows={4} />
      ) : items.length === 0 ? (
        <EmptyState message={t("wallet.ledgerEmpty", { fallback: "Chưa có giao dịch nào" })} />
      ) : (
        <>
          {items.map((entry) => (
            <StatementRow key={`${entry.ledgerEntryId}-${entry.cardKind}`} entry={entry} onOpen={() => setDetail(entry)} />
          ))}
          {items.length < total ? <Button loading={more} title={t("mobile.loadMore", { fallback: "Xem thêm" })} onPress={() => void load(page + 1)} /> : null}
        </>
      )}

      <Sheet visible={detail != null} title={t("wallet.detailTitle", { fallback: "Chi tiết giao dịch" })} onClose={() => setDetail(null)}>
        {detail ? <StatementDetail entry={detail} /> : null}
      </Sheet>
    </View>
  )
}

function StatementRow({ entry, onOpen }: { entry: LedgerEntryDto; onOpen: () => void }) {
  const { t } = useTranslation()
  const story = ledgerStory(t, entry.summaryCode)
  const title = entry.cardKind === "TRIP" ? (entry.routeName ?? t("wallet.tripTitle", { fallback: "Một chuyến" })) : ledgerEntryLabel(t, entry.entryType)
  const credit = entry.direction === "CR"
  return (
    <Pressable accessibilityRole="button" onPress={onOpen} style={styles.row}>
      <View style={{ flex: 1, gap: 2 }}>
        <Text variant="body" style={{ fontWeight: "600" }}>
          {title}
        </Text>
        {entry.boardingStopName || entry.alightingStopName ? (
          <Text variant="caption">{`${entry.boardingStopName ?? t("wallet.unknownStop", { fallback: "Không rõ điểm" })} → ${entry.alightingStopName ?? t("wallet.notYetAlighted", { fallback: "Chưa quẹt xuống" })}`}</Text>
        ) : null}
        {story ? <Text variant="caption">{story}</Text> : null}
        <Text variant="caption">{formatDateTime(entry.postedAt)}</Text>
      </View>
      {entry.cardKind === "TRIP" && entry.heldVnd != null ? (
        <View style={styles.amounts}>
          <Text variant="caption">{`${t("wallet.heldLabel", { fallback: "Đã giữ" })}: ${formatVnd(entry.heldVnd)}`}</Text>
          <Text variant="caption">{`${t("wallet.releasedLabel", { fallback: "Đã hoàn" })}: ${entry.releasedVnd != null ? formatVnd(entry.releasedVnd) : "—"}`}</Text>
          <Text variant="body" style={{ fontWeight: "700" }}>{`${t("wallet.paidLabel", { fallback: "Thực trả" })}: ${entry.paidVnd != null ? formatVnd(entry.paidVnd) : "—"}`}</Text>
        </View>
      ) : (
        <View style={styles.amounts}>
          <Tag tone={credit ? "success" : "danger"} label={`${credit ? "+" : "-"}${formatVnd(entry.amountVnd)}`} />
          <Text variant="caption">{formatVnd(entry.balanceAfterVnd)}</Text>
        </View>
      )}
    </Pressable>
  )
}

function StatementDetail({ entry }: { entry: LedgerEntryDto }) {
  const { t } = useTranslation()
  const story = ledgerStory(t, entry.summaryCode)
  return (
    <FieldList>
      {story ? <Field label={t("wallet.detailStory", { fallback: "Diễn giải" })}>{story}</Field> : null}
      {entry.routeName ? <Field label={t("wallet.routeLabel", { fallback: "Tuyến" })}>{entry.routeName}</Field> : null}
      {entry.boardingStopName ? <Field label={t("wallet.boardingLabel", { fallback: "Điểm lên" })}>{entry.boardingStopName}</Field> : null}
      {entry.routeName || entry.alightingStopName ? (
        <Field label={t("wallet.alightingLabel", { fallback: "Điểm xuống" })}>{entry.alightingStopName ?? t("wallet.notYetAlighted", { fallback: "Chưa quẹt xuống" })}</Field>
      ) : null}
      {entry.cardKind === "TRIP" && entry.heldVnd != null ? (
        <>
          <Field label={t("wallet.heldLabel", { fallback: "Đã giữ" })}>{formatVnd(entry.heldVnd)}</Field>
          <Field label={t("wallet.releasedLabel", { fallback: "Đã hoàn" })}>{entry.releasedVnd != null ? formatVnd(entry.releasedVnd) : "—"}</Field>
          <Field label={t("wallet.paidLabel", { fallback: "Thực trả" })}>{entry.paidVnd != null ? formatVnd(entry.paidVnd) : "—"}</Field>
        </>
      ) : (
        <>
          <Field label={t("wallet.detailEntryType", { fallback: "Loại giao dịch" })}>{ledgerEntryLabel(t, entry.entryType)}</Field>
          <Field label={t("wallet.detailAmount", { fallback: "Số tiền" })} strong>{`${entry.direction === "CR" ? "+" : "-"}${formatVnd(entry.amountVnd)}`}</Field>
        </>
      )}
      <Field label={t("wallet.detailBalanceAfter", { fallback: "Số dư sau giao dịch" })}>{formatVnd(entry.balanceAfterVnd)}</Field>
      <Field label={t("wallet.detailPostedAt", { fallback: "Thời điểm ghi nhận" })}>{formatDateTime(entry.postedAt)}</Field>
      <Field label={t("wallet.detailEntryId", { fallback: "Mã giao dịch" })}>{String(entry.ledgerEntryId)}</Field>
    </FieldList>
  )
}

const styles = StyleSheet.create({
  range: { flexDirection: "row", gap: 10 },
  row: { flexDirection: "row", gap: 10, padding: 12, borderRadius: radius.md, borderWidth: 1, borderColor: colors.border, backgroundColor: colors.surface },
  amounts: { alignItems: "flex-end", gap: 2, maxWidth: "46%" },
})
