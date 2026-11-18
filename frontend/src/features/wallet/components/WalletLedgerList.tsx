"use client"

import { useCallback, useEffect, useRef, useState } from "react"
import { useRouter } from "next/navigation"
import { Alert, Button, DatePicker, Empty, Skeleton, Tag } from "antd"
import dayjs, { type Dayjs } from "dayjs"
import { FormPanel } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getWalletLedger } from "../../../services/walletService"
import { formatVnd, ledgerEntryLabel, ledgerStory } from "../lib/ledgerLabel"
import { groupByDay, ledgerDisplayAmount, ledgerStatus, type LedgerDayGroup } from "../lib/ledgerPresentation"
import { LedgerCategoryChips, type LedgerChip } from "./LedgerCategoryChips"
import { LedgerEntryIcon } from "./LedgerEntryIcon"
import { statusLabel } from "./StatementBillScreen"
import { rememberLedgerEntry } from "../lib/ledgerBillCache"
import type { LedgerEntryDto } from "../../../types/wallet"

const PAGE_SIZE = 15

type QuickRange = "today" | "last7" | "thisMonth"

export interface WalletLedgerListProps {
  transitAccountId: string
  /** Bumped by the parent after a successful top-up, to refresh page 1 without prop drilling the whole list. */
  refreshToken: number
}

function quickRange(kind: QuickRange): [Dayjs, Dayjs] {
  const now = dayjs()
  if (kind === "today") return [now.startOf("day"), now.endOf("day")]
  if (kind === "last7") return [now.subtract(6, "day").startOf("day"), now.endOf("day")]
  return [now.startOf("month"), now.endOf("day")]
}

/**
 * The wallet statement as the big wallet apps show it (UNI-89 S1 to S4): lines grouped under their day, an icon, a signed
 * amount, a status, quick filters and "load more". A hold and its release arrive as one card from the server. A line opens
 * the detail drawer. Amounts are the numbers the API sent.
 */
export function WalletLedgerList({ transitAccountId, refreshToken }: WalletLedgerListProps) {
  const { t, locale } = useTranslation()
  // The error text is read through a ref so a new translate function never starts the request again.
  const translate = useRef(t)
  useEffect(() => {
    translate.current = t
  })
  const [page, setPage] = useState(0)
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null)
  const [quick, setQuick] = useState<QuickRange | null>(null)
  const [category, setCategory] = useState<LedgerChip>("")
  const [loading, setLoading] = useState(true)
  const [loadingMore, setLoadingMore] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [items, setItems] = useState<LedgerEntryDto[]>([])
  const [total, setTotal] = useState(0)
  const router = useRouter()
  // A line opens its bill on a page of its own (UNI-89 S3).
  const openBill = useCallback(
    (entry: LedgerEntryDto) => {
      rememberLedgerEntry(entry)
      router.push(`/wallet/transactions/${entry.ledgerEntryId}`)
    },
    [router],
  )

  // Any change of the filter or a refresh from the parent starts again from the first page.
  const resetKey = `${refreshToken}|${category}|${range ? range.map((d) => d.valueOf()).join(",") : ""}`
  const [prevResetKey, setPrevResetKey] = useState(resetKey)
  if (resetKey !== prevResetKey) {
    setPrevResetKey(resetKey)
    setPage(0)
  }

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      if (page === 0) setLoading(true)
      else setLoadingMore(true)
      setError(null)
      try {
        const result = await getWalletLedger(transitAccountId, {
          page,
          size: PAGE_SIZE,
          from: range?.[0]?.startOf("day").toISOString(),
          to: range?.[1]?.endOf("day").toISOString(),
          category: category === "" ? undefined : category,
        })
        if (cancelled) return
        setItems((previous) => {
          if (page === 0) return result.items
          const seen = new Set(previous.map((line) => line.ledgerEntryId))
          return [...previous, ...result.items.filter((line) => !seen.has(line.ledgerEntryId))]
        })
        setTotal(result.totalElements)
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : translate.current("wallet.loadError", { fallback: "Không tải được thông tin ví" }))
      } finally {
        if (!cancelled) {
          setLoading(false)
          setLoadingMore(false)
        }
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [transitAccountId, page, range, category, refreshToken])

  const pick = useCallback((kind: QuickRange | null) => {
    setQuick(kind)
    setRange(kind ? quickRange(kind) : null)
  }, [])

  const groups = groupByDay(items)
  const hasMore = items.length < total
  const filtered = category !== "" || range != null

  return (
    <FormPanel>
      <div className="flex flex-col gap-3 px-4 py-3.5 sm:px-5" style={{ borderBottom: "1px solid var(--color-border)" }}>
        <div className="flex flex-wrap items-center justify-between gap-2">
          <h2 className="m-0 text-base font-bold sm:text-lg" style={{ color: "var(--color-text)" }}>
            {t("wallet.ledgerTitle", { fallback: "Lịch sử giao dịch" })}
          </h2>
          {!loading && !error ? (
            <span className="text-sm text-text-muted">{t("wallet.ledgerCount", { count: total, fallback: "{{count}} giao dịch" })}</span>
          ) : null}
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <LedgerCategoryChips value={category} onChange={setCategory} />
        </div>
        <div className="flex flex-wrap items-center gap-2">
          {(["today", "last7", "thisMonth"] as const).map((kind) => (
            <Button key={kind} size="small" type={quick === kind ? "primary" : "default"} onClick={() => pick(quick === kind ? null : kind)}>
              {t(`wallet.quick.${kind}`, { fallback: kind === "today" ? "Hôm nay" : kind === "last7" ? "7 ngày" : "Tháng này" })}
            </Button>
          ))}
          <DatePicker.RangePicker
            size="small"
            value={range}
            onChange={(value) => {
              setQuick(null)
              setRange(value as [Dayjs, Dayjs] | null)
            }}
            placeholder={[t("wallet.filterFrom", { fallback: "Từ ngày" }), t("wallet.filterTo", { fallback: "Đến ngày" })]}
          />
          {filtered ? (
            <Button
              size="small"
              type="link"
              onClick={() => {
                setCategory("")
                pick(null)
              }}
            >
              {t("wallet.clearFilter", { fallback: "Xóa lọc" })}
            </Button>
          ) : null}
        </div>
      </div>

      <div>
        {error ? <Alert type="error" showIcon title={error} className="m-4" /> : null}

        {loading ? (
          <div className="p-4 sm:p-5">
            <Skeleton active paragraph={{ rows: 5 }} />
          </div>
        ) : items.length === 0 ? (
          <div className="p-6">
            <Empty
              description={
                filtered
                  ? t("wallet.ledgerEmptyFiltered", { fallback: "Không có giao dịch nào khớp bộ lọc" })
                  : t("wallet.ledgerEmpty", { fallback: "Chưa có giao dịch nào" })
              }
            />
          </div>
        ) : (
          <>
            {groups.map((group) => (
              <DayGroup key={group.day} group={group} locale={locale} onOpen={openBill} />
            ))}
            {hasMore ? (
              <div className="flex justify-center px-4 py-4">
                <Button loading={loadingMore} onClick={() => setPage((current) => current + 1)}>
                  {t("wallet.loadMore", { fallback: "Xem thêm" })}
                </Button>
              </div>
            ) : null}
          </>
        )}
      </div>

    </FormPanel>
  )
}

function DayGroup({ group, locale, onOpen }: { group: LedgerDayGroup; locale: string; onOpen: (entry: LedgerEntryDto) => void }) {
  const { t } = useTranslation()
  const date = new Date(`${group.day}T00:00:00+07:00`)
  const long = date.toLocaleDateString(locale === "en" ? "en-GB" : "vi-VN", { weekday: "long", day: "2-digit", month: "2-digit", year: "numeric" })
  const heading =
    group.kind === "today"
      ? t("wallet.dayToday", { fallback: "Hôm nay" })
      : group.kind === "yesterday"
        ? t("wallet.dayYesterday", { fallback: "Hôm qua" })
        : long
  return (
    <section aria-label={heading}>
      <h3 className="sticky top-0 z-10 m-0 bg-surface-muted px-4 py-2 text-xs font-semibold uppercase tracking-wide text-text-muted sm:px-5">
        {heading}
        {group.kind !== "date" ? <span className="ml-2 font-normal normal-case">{long}</span> : null}
      </h3>
      <ul className="m-0 list-none p-0">
        {group.items.map((entry) => (
          <li key={entry.ledgerEntryId} style={{ borderBottom: "1px solid var(--color-border)" }}>
            <StatementRow entry={entry} onOpen={() => onOpen(entry)} />
          </li>
        ))}
      </ul>
    </section>
  )
}

function StatementRow({ entry, onOpen }: { entry: LedgerEntryDto; onOpen: () => void }) {
  const { t } = useTranslation()
  const shown = ledgerDisplayAmount(entry)
  const status = ledgerStatus(entry)
  const story = ledgerStory(t, entry.summaryCode)
  const title =
    entry.cardKind === "TRIP" ? (entry.routeName ?? t("wallet.tripTitle", { fallback: "Một chuyến" })) : ledgerEntryLabel(t, entry.entryType)
  const stops =
    entry.boardingStopName || entry.alightingStopName
      ? `${entry.boardingStopName ?? t("wallet.unknownStop", { fallback: "Không rõ điểm" })} → ${entry.alightingStopName ?? t("wallet.notYetAlighted", { fallback: "Chưa quẹt xuống" })}`
      : null
  const time = new Date(entry.postedAt).toLocaleTimeString("vi-VN", { hour: "2-digit", minute: "2-digit", hour12: false, timeZone: "Asia/Ho_Chi_Minh" })
  const trip = entry.cardKind === "TRIP" && entry.heldVnd != null

  return (
    <button
      type="button"
      onClick={onOpen}
      className="flex w-full cursor-pointer items-center gap-3 bg-surface px-4 py-3 text-left transition-colors hover:bg-primary-soft sm:px-5"
    >
      <LedgerEntryIcon entry={entry} />
      <span className="min-w-0 flex-1">
        <span className="block truncate font-semibold text-text">{title}</span>
        {stops ? <span className="block truncate text-xs text-text-muted">{stops}</span> : null}
        {!stops && story ? <span className="block truncate text-xs text-text-muted">{story}</span> : null}
        <span className="mt-0.5 flex flex-wrap items-center gap-x-2 text-xs text-text-muted">
          <span className="tabular-nums">{time}</span>
          {status !== "success" ? (
            <Tag color={status === "holding" ? "warning" : "default"} className="m-0 text-[11px]">
              {statusLabel(t, status)}
            </Tag>
          ) : null}
        </span>
      </span>
      <span className="shrink-0 text-right">
        <span className={`block font-bold tabular-nums ${shown.tone === "in" ? "text-primary" : "text-text"}`}>
          {shown.sign}
          {formatVnd(shown.amountVnd)}
        </span>
        {trip ? (
          <span className="block text-[11px] tabular-nums text-text-muted">
            {t("wallet.heldShort", { amount: formatVnd(entry.heldVnd ?? 0), fallback: "Giữ {{amount}}" })}
            {entry.releasedVnd != null && entry.releasedVnd > 0
              ? ` · ${t("wallet.releasedShort", { amount: formatVnd(entry.releasedVnd), fallback: "hoàn {{amount}}" })}`
              : ""}
          </span>
        ) : null}
        <span className="block text-[11px] tabular-nums text-text-muted">
          {t("wallet.balanceShort", { amount: formatVnd(entry.balanceAfterVnd), fallback: "Dư {{amount}}" })}
        </span>
      </span>
    </button>
  )
}
