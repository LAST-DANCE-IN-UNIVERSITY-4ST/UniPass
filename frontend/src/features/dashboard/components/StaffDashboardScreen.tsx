"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { Alert, Skeleton, Tabs } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { useAuthStore } from "../../../stores/authStore"
import { getStaffAnalytics } from "../../../services/dashboardService"
import { resolveGateNetwork } from "../../gate/lib/routesForStaffOrg"
import { vietnamDay } from "../../wallet/lib/ledgerPresentation"
import type { StaffAnalytics } from "../../../types/dashboard"
import { initialDashboardFilter, isDashboardFilterDefault, toAnalyticsQuery, type DashboardFilter } from "../lib/dashboardFilter"
import { formatWhen } from "../lib/dashboardFormat"
import { statsPageLabelKey, visibleStatsPages, type StatsPageKey } from "../lib/statsPageAccess"
import { DashboardFilters } from "./DashboardFilters"
import { ExceptionsTab } from "./ExceptionsTab"
import { JourneyDrawer } from "./JourneysTab"
import { OverviewKpis } from "./OverviewKpis"
import { OverviewTab } from "./OverviewTab"
import { RoutesStopsTab } from "./RoutesStopsTab"
import { TableExportModal } from "./TableExportModal"
import { exportOverviewReport, overviewHasExportData } from "../lib/statsExport"
import type { TableExportFormat } from "../lib/tableExport"

const FILTER_STORAGE_KEY = "unipass.dashboard.filter.v2"

function readStoredFilter(today: string, lockedMode: ReturnType<typeof resolveGateNetwork>): DashboardFilter | null {
  if (typeof sessionStorage === "undefined") return null
  try {
    const raw = sessionStorage.getItem(FILTER_STORAGE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as DashboardFilter
    if (!parsed.from || !parsed.to) return null
    return { ...initialDashboardFilter(today, lockedMode), ...parsed }
  } catch {
    return null
  }
}

/**
 * Staff statistics: shared filters and pages (overview, routes, exceptions) by role — no fare amounts here.
 */
export function StaffDashboardScreen() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const roles = user?.roles ?? []
  const pages = useMemo(() => visibleStatsPages(roles), [roles])
  const guessedMode = resolveGateNetwork({ organizationType: user?.organizationType, organizationCode: user?.organizationCode, email: user?.email })
  const today = useMemo(() => vietnamDay(new Date()), [])
  const [draft, setDraft] = useState<DashboardFilter>(() => readStoredFilter(today, guessedMode) ?? initialDashboardFilter(today, guessedMode))
  const [applied, setApplied] = useState<DashboardFilter>(draft)
  const [activePage, setActivePage] = useState<StatsPageKey>(pages[0] ?? "overview")
  const [data, setData] = useState<StaffAnalytics | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [openRide, setOpenRide] = useState<number | null>(null)
  const [overviewExporting, setOverviewExporting] = useState(false)

  useEffect(() => {
    if (!pages.includes(activePage)) {
      setActivePage(pages[0] ?? "overview")
    }
  }, [activePage, pages])

  const baselineLockedMode = useMemo((): ReturnType<typeof resolveGateNetwork> => {
    if (data && !data.modeFilterAllowed && (data.scopeCode === "BUS" || data.scopeCode === "METRO")) {
      return data.scopeCode
    }
    return guessedMode
  }, [data, guessedMode])

  const appliedKey = JSON.stringify(applied)
  const query = useMemo(() => toAnalyticsQuery(JSON.parse(appliedKey) as DashboardFilter), [appliedKey])
  const operatorFilterAllowed = data ? data.modeFilterAllowed : guessedMode === null

  useEffect(() => {
    let cancelled = false
    const analyticsQuery = toAnalyticsQuery(JSON.parse(appliedKey) as DashboardFilter)
    getStaffAnalytics(analyticsQuery)
      .then((result) => {
        if (!cancelled) {
          setData(result)
          setError(null)
        }
      })
      .catch((err) => {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))
      })
    return () => {
      cancelled = true
    }
  }, [appliedKey, t])

  const dirty = JSON.stringify(draft) !== appliedKey
  const resetDisabled = !dirty && isDashboardFilterDefault(applied, today, baselineLockedMode)

  const apply = useCallback(() => {
    setData(null)
    setApplied(draft)
    sessionStorage.setItem(FILTER_STORAGE_KEY, JSON.stringify(draft))
  }, [draft])
  const reset = useCallback(() => {
    const next = initialDashboardFilter(today, baselineLockedMode)
    if (!isDashboardFilterDefault(applied, today, baselineLockedMode) || dirty) {
      setError(null)
      setData(null)
      setDraft(next)
      setApplied(next)
      sessionStorage.setItem(FILTER_STORAGE_KEY, JSON.stringify(next))
    }
  }, [applied, baselineLockedMode, dirty, today])

  const onOverviewExport = useCallback(
    async (format: TableExportFormat) => {
      if (data == null) return
      setOverviewExporting(true)
      try {
        await exportOverviewReport(data, applied, t, format)
      } finally {
        setOverviewExporting(false)
      }
    },
    [applied, data, t],
  )

  const tabItems = useMemo(
    () =>
      pages.map((page) => {
        const label = t(statsPageLabelKey(page), {
          fallback:
            page === "overview"
              ? "Tổng quan"
              : page === "routes"
                ? "Tuyến và ga"
                : "Ngoại lệ",
        })
        let children: React.ReactNode = null
        if (page === "routes") {
          children = (
            <RoutesStopsTab
              query={query}
              filter={applied}
              selectedRideId={openRide}
              onOpenRide={setOpenRide}
              onCloseDrill={() => setOpenRide(null)}
            />
          )
        } else if (data == null) {
          children = <Skeleton active paragraph={{ rows: 6 }} />
        } else if (page === "overview") {
          children = (
            <>
              <div className="mb-3 flex flex-wrap items-center justify-end gap-2">
                <TableExportModal
                  disabled={!overviewHasExportData(data)}
                  loading={overviewExporting}
                  hint={t("dashboard.stats.exportModalHintOverview", {
                    fallback:
                      "File gồm chỉ tiêu, phương tiện, nhóm miễn giảm và top tuyến/cặp ga theo bộ lọc hiện tại.",
                  })}
                  onExport={onOverviewExport}
                />
              </div>
              <OverviewKpis data={data} />
              <div className="mt-4">
                <OverviewTab
                  data={data}
                  query={query}
                  selectedRideId={openRide}
                  onOpenRide={setOpenRide}
                  onCloseDrill={() => setOpenRide(null)}
                />
              </div>
            </>
          )
        } else {
          children = <ExceptionsTab query={query} filter={applied} onOpenRide={setOpenRide} />
        }
        return { key: page, label, children: <div className="pt-2">{children}</div> }
      }),
    [applied, data, onOverviewExport, openRide, overviewExporting, pages, query, t],
  )

  return (
    <div className="flex flex-col gap-4">
      <header className="flex flex-wrap items-end justify-between gap-2">
        <div>
          <h2 className="m-0 text-lg font-bold text-text">{t("dashboard.stats.title", { fallback: "Thống kê vận hành và đối soát" })}</h2>
          <p className="m-0 text-sm text-text-muted">
            {data ? data.scopeLabel : "—"} · {t("dashboard.stats.period", { from: (data?.from ?? applied.from).split("-").reverse().join("/"), to: (data?.to ?? applied.to).split("-").reverse().join("/"), fallback: "Kỳ {{from}} – {{to}}" })}
          </p>
        </div>
        {data ? (
          <p className="m-0 text-xs text-text-muted">
            {t("dashboard.stats.updatedAt", { time: formatWhen(data.generatedAt), fallback: "Cập nhật {{time}} (giờ Việt Nam)" })}
          </p>
        ) : null}
      </header>

      <DashboardFilters
        value={draft}
        onChange={setDraft}
        onApply={apply}
        onReset={reset}
        modeFilterAllowed={data ? data.modeFilterAllowed : guessedMode === null}
        operatorFilterAllowed={operatorFilterAllowed}
        lockedMode={data ? (data.modeFilterAllowed ? null : (data.scopeCode as "BUS" | "METRO")) : guessedMode}
        today={today}
        dirty={dirty}
        resetDisabled={resetDisabled}
      />

      {data && (data.from !== applied.from || data.to !== applied.to) ? (
        <Alert
          type="info"
          showIcon
          title={t("dashboard.stats.cappedNote", { days: 90, fallback: "Mỗi lần xem tối đa {{days}} ngày, và không vượt quá hôm nay: màn hiển thị kỳ gần nhất trong giới hạn đó." })}
        />
      ) : null}
      {error ? (
        <Alert type="error" showIcon title={error} />
      ) : null}

      <Tabs activeKey={activePage} destroyOnHidden onChange={(key) => setActivePage(key as StatsPageKey)} items={tabItems} />
      <JourneyDrawer rideId={openRide} onClose={() => setOpenRide(null)} />
    </div>
  )
}