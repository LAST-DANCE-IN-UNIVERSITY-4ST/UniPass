"use client"

import { useEffect, useState } from "react"
import { Alert, Button, Empty, Pagination, Skeleton, Tag } from "antd"
import { DownloadOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listMyRides } from "../../../services/rideService"
import type { RideQuery } from "../../ride/lib/rideFilter"
import { RideDetailModal } from "../../ride/components/RideHistoryList"
import { formatVnd } from "../../wallet/lib/ledgerLabel"
import type { RideHistory } from "../../../types/ride"
import { buildSpendingCsv } from "../lib/csv"

const PAGE_SIZE = 10
const EXPORT_PAGE_SIZE = 100
const EXPORT_MAX_PAGES = 20

function localeTag(locale: string): string {
  return locale === "en" ? "en-GB" : "vi-VN"
}

/** The rides of the period and filter; a row opens the ride detail and the timeline; the rides can be exported as CSV (UNI-89 4.8, Q16). */
export function SpendingRideTable({ query }: { query: RideQuery }) {
  const { t, locale } = useTranslation()
  const tag = localeTag(locale)
  const queryKey = JSON.stringify(query)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [items, setItems] = useState<RideHistory[]>([])
  const [total, setTotal] = useState(0)
  const [selected, setSelected] = useState<RideHistory | null>(null)
  const [exporting, setExporting] = useState(false)

  // A new filter starts again from the first page.
  const [prevQueryKey, setPrevQueryKey] = useState(queryKey)
  if (queryKey !== prevQueryKey) {
    setPrevQueryKey(queryKey)
    setPage(0)
  }

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await listMyRides(page, PAGE_SIZE, JSON.parse(queryKey) as RideQuery)
        if (cancelled) return
        setItems(result.items)
        setTotal(result.totalElements)
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("ride.loadError", { fallback: "Không tải được lịch sử chuyến đi" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [page, queryKey, t])

  const exportCsv = async () => {
    setExporting(true)
    try {
      const all: RideHistory[] = []
      for (let next = 0; next < EXPORT_MAX_PAGES; next += 1) {
        const result = await listMyRides(next, EXPORT_PAGE_SIZE, JSON.parse(queryKey) as RideQuery)
        all.push(...result.items)
        if (all.length >= result.totalElements || result.items.length === 0) break
      }
      const headers = ["rideId", "boardedAt", "alightedAt", "mode", "routeCode", "originStop", "destinationStop", "distanceM", "fareVnd", "coverage", "status"]
      const blob = new Blob(["﻿", buildSpendingCsv(all, headers)], { type: "text/csv;charset=utf-8" })
      const url = URL.createObjectURL(blob)
      const link = document.createElement("a")
      link.href = url
      link.download = "unipass-rides.csv"
      link.click()
      URL.revokeObjectURL(url)
    } catch {
      setError(t("spending.exportError", { fallback: "Không xuất được tệp CSV. Hãy thử lại." }))
    } finally {
      setExporting(false)
    }
  }

  return (
    <div>
      <div className="flex items-center justify-between gap-3 px-4 py-3 sm:px-5">
        <span className="text-sm text-text-muted">{t("ride.tripCount", { count: total, fallback: "{{count}} chuyến" })}</span>
        <Button size="small" icon={<DownloadOutlined aria-hidden />} loading={exporting} disabled={total === 0} onClick={() => void exportCsv()}>
          {t("spending.exportCsv", { fallback: "Xuất CSV" })}
        </Button>
      </div>
      {loading ? (
        <div className="p-4 sm:p-5">
          <Skeleton active paragraph={{ rows: 4 }} />
        </div>
      ) : error ? (
        <div className="p-4 sm:p-5">
          <Alert type="error" showIcon title={error} />
        </div>
      ) : items.length === 0 ? (
        <div className="p-4 sm:p-5">
          <Empty description={t("ride.emptyFiltered", { fallback: "Không có chuyến nào khớp bộ lọc" })} />
        </div>
      ) : (
        <>
          <ul className="m-0 list-none p-0">
            {items.map((ride) => (
              <li
                key={ride.rideId}
                className="flex items-center justify-between gap-3 px-4 py-3 sm:px-5"
                style={{ borderTop: "1px solid var(--color-border)" }}
              >
                <div className="min-w-0">
                  <p className="m-0 truncate text-sm font-semibold text-text">
                    {ride.routeCode ?? "—"} · {ride.originStopName ?? "—"} → {ride.destinationStopName ?? t("ride.notYetAlighted", { fallback: "Chưa quẹt xuống" })}
                  </p>
                  <p className="m-0 mt-0.5 text-xs text-text-muted">{new Date(ride.boardedAt).toLocaleString(tag)}</p>
                </div>
                <div className="flex shrink-0 items-center gap-2">
                  <Tag className="m-0">{t(`ride.status.${ride.status}`, { fallback: ride.status })}</Tag>
                  <span className="font-semibold tabular-nums text-primary">{ride.fareAmountVnd != null ? formatVnd(ride.fareAmountVnd) : "—"}</span>
                  <Button size="small" onClick={() => setSelected(ride)}>
                    {t("ride.viewDetail", { fallback: "Xem chi tiết" })}
                  </Button>
                </div>
              </li>
            ))}
          </ul>
          <div className="flex justify-end px-4 py-3 sm:px-5" style={{ borderTop: "1px solid var(--color-border)" }}>
            <Pagination current={page + 1} pageSize={PAGE_SIZE} total={total} showSizeChanger={false} onChange={(next) => setPage(next - 1)} />
          </div>
        </>
      )}
      <RideDetailModal ride={selected} tag={tag} t={t} onClose={() => setSelected(null)} />
    </div>
  )
}
