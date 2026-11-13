"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Skeleton } from "antd"
import { FormPanel, FormPanelTitle } from "../../../components/layout/FormPanel"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { fetchMyTransitAccount } from "../../../services/transitAccountService"
import { getSpendingSummary } from "../../../services/spendingService"
import { toRideQuery } from "../../ride/lib/rideFilter"
import type { SpendingSummary } from "../../../types/spending"
import { initialSpendingFilter, SpendingFilters, type SpendingFilterState } from "./SpendingFilters"
import { SpendingKpis } from "./SpendingKpis"
import { SpendingChart } from "./SpendingChart"
import { SpendingByRoute } from "./SpendingByRoute"
import { SpendingRideTable } from "./SpendingRideTable"
import { SpendingTicketTable } from "./SpendingTicketTable"

/**
 * Spending statistics of the passenger: filters (period, bus or metro, route), totals against the period before, a chart,
 * spending per route, the rides with their detail, and the ticket purchases (UNI-89 C4). The amounts come from
 * GET /wallets/{id}/spending-summary; this screen only shows them.
 */
export function SpendingScreen() {
  const { t } = useTranslation()
  const [filter, setFilter] = useState<SpendingFilterState>(() => initialSpendingFilter())
  const [accountId, setAccountId] = useState<string | null>(null)
  const [summary, setSummary] = useState<SpendingSummary | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    fetchMyTransitAccount()
      .then((account) => {
        if (!cancelled) setAccountId(account.transitAccountId)
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof ApiError && err.message ? err.message : t("spending.loadError", { fallback: "Không tải được thống kê chi tiêu" }))
          setLoading(false)
        }
      })
    return () => {
      cancelled = true
    }
  }, [t])

  const { from, to } = filter.range
  const { mode, routeId } = filter
  useEffect(() => {
    if (!accountId) return
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await getSpendingSummary(accountId, {
          from,
          to,
          mode: mode === "ALL" ? undefined : mode,
          routeId: routeId ?? undefined,
        })
        if (!cancelled) setSummary(result)
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof ApiError && err.message ? err.message : t("spending.loadError", { fallback: "Không tải được thống kê chi tiêu" }))
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [accountId, from, to, mode, routeId, t])

  // The ride list asks for the same period, mode and route as the totals above it.
  const rideQuery = useMemo(
    () => ({ ...toRideQuery({ fromDay: from, toDay: to, mode, text: "" }), ...(routeId != null ? { routeId } : {}) }),
    [from, to, mode, routeId],
  )
  const routeShareTotal = summary ? summary.totals.busVnd + summary.totals.metroVnd : 0

  return (
    <div className="flex flex-col gap-4">
      <FormPanel>
        <FormPanelTitle>{t("spending.title", { fallback: "Thống kê chi tiêu" })}</FormPanelTitle>
        <SpendingFilters value={filter} onChange={setFilter} />
        {error ? (
          <div className="p-4 sm:p-5">
            <Alert type="error" showIcon title={error} />
          </div>
        ) : loading || !summary ? (
          <div className="p-4 sm:p-5">
            <Skeleton active paragraph={{ rows: 4 }} />
          </div>
        ) : (
          <>
            <SpendingKpis summary={summary} />
            <SpendingChart summary={summary} />
          </>
        )}
      </FormPanel>

      {summary && !error ? (
        <>
          <FormPanel>
            <FormPanelTitle>{t("spending.byRoute", { fallback: "Chi tiêu theo tuyến" })}</FormPanelTitle>
            <SpendingByRoute
              lines={summary.byRoute}
              totalVnd={routeShareTotal}
              onPick={(picked) => setFilter({ ...filter, routeId: picked })}
            />
          </FormPanel>
          <FormPanel>
            <FormPanelTitle>{t("spending.rides", { fallback: "Chuyến đi trong kỳ" })}</FormPanelTitle>
            <p className="m-0 px-4 pt-3 text-xs text-text-muted sm:px-5">
              {t("spending.ridesNote", { fallback: "Gồm cả chuyến vé thời gian và miễn phí; các chuyến này không tính vào chi tiêu ở trên." })}
            </p>
            <SpendingRideTable query={rideQuery} />
          </FormPanel>
          {accountId && !summary.ticketExcludedByFilter ? (
            <FormPanel>
              <FormPanelTitle>{t("spending.tickets", { fallback: "Mua vé trong kỳ" })}</FormPanelTitle>
              <SpendingTicketTable transitAccountId={accountId} range={filter.range} />
            </FormPanel>
          ) : null}
        </>
      ) : null}
    </div>
  )
}
