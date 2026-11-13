"use client"

import { useEffect, useState } from "react"
import { Alert, Empty, Pagination, Skeleton } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getWalletLedger } from "../../../services/walletService"
import { formatVnd } from "../../wallet/lib/ledgerLabel"
import type { LedgerEntryDto } from "../../../types/wallet"
import type { SpendingRange } from "../lib/spendingRange"

const PAGE_SIZE = 10
const VIETNAM_OFFSET = "+07:00"

/** The ticket purchases of the period, read from the wallet statement (`entryType=TICKET_PURCHASE`). UNI-89 4.8. */
export function SpendingTicketTable({ transitAccountId, range }: { transitAccountId: string; range: SpendingRange }) {
  const { t } = useTranslation()
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [items, setItems] = useState<LedgerEntryDto[]>([])
  const [total, setTotal] = useState(0)

  // A new period starts again from the first page.
  const periodKey = `${range.from}|${range.to}`
  const [prevPeriodKey, setPrevPeriodKey] = useState(periodKey)
  if (periodKey !== prevPeriodKey) {
    setPrevPeriodKey(periodKey)
    setPage(0)
  }

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await getWalletLedger(transitAccountId, {
          page,
          size: PAGE_SIZE,
          entryType: "TICKET_PURCHASE",
          from: `${range.from}T00:00:00${VIETNAM_OFFSET}`,
          to: `${range.to}T23:59:59${VIETNAM_OFFSET}`,
        })
        if (cancelled) return
        setItems(result.items)
        setTotal(result.totalElements)
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("spending.ticketLoadError", { fallback: "Không tải được danh sách mua vé" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [transitAccountId, range.from, range.to, page, t])

  if (loading) {
    return (
      <div className="p-4 sm:p-5">
        <Skeleton active paragraph={{ rows: 2 }} />
      </div>
    )
  }
  if (error) {
    return (
      <div className="p-4 sm:p-5">
        <Alert type="error" showIcon title={error} />
      </div>
    )
  }
  if (items.length === 0) {
    return (
      <div className="p-4 sm:p-5">
        <Empty description={t("spending.ticketEmpty", { fallback: "Chưa mua vé nào trong kỳ này" })} />
      </div>
    )
  }
  return (
    <div>
      <ul className="m-0 list-none p-0">
        {items.map((entry) => (
          <li
            key={entry.ledgerEntryId}
            className="flex items-center justify-between gap-3 px-4 py-3 sm:px-5"
            style={{ borderTop: "1px solid var(--color-border)" }}
          >
            <span className="text-sm text-text">{new Date(entry.postedAt).toLocaleString("vi-VN")}</span>
            <span className="font-semibold tabular-nums text-primary">{formatVnd(entry.amountVnd)}</span>
          </li>
        ))}
      </ul>
      <div className="flex justify-end px-4 py-3 sm:px-5" style={{ borderTop: "1px solid var(--color-border)" }}>
        <Pagination current={page + 1} pageSize={PAGE_SIZE} total={total} showSizeChanger={false} onChange={(next) => setPage(next - 1)} />
      </div>
    </div>
  )
}
