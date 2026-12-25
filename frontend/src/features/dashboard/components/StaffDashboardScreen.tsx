"use client"

import { useCallback, useEffect, useMemo, useState } from "react"
import { Alert, Skeleton, Tabs } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { useAuthStore } from "../../../stores/authStore"
import { getStaffAnalytics } from "../../../services/dashboardService"
import { resolveGateNetwork } from "../../gate/lib/routesForStaffOrg"
import { vietnamDay } from "../../wallet/lib/ledgerPresentation"
import type { CurrentUser } from "../../../types/auth"
import type { StaffAnalytics } from "../../../types/dashboard"
import { initialDashboardFilter, isDashboardFilterDefault, toAnalyticsQuery, type DashboardFilter } from "../lib/dashboardFilter"
import { formatWhen } from "../lib/dashboardFormat"
import { dashboardRequest } from "../lib/dashboardRequest"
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

function readStoredFilter(storageKey: string, today: string, lockedMode: ReturnType<typeof resolveGateNetwork>): DashboardFilter | null {
  if (typeof sessionStorage === "undefined") return null
  try {
    const raw = sessionStorage.getItem(storageKey)
    if (!raw) return null
    const parsed = JSON.parse(raw) as DashboardFilter
    if (!parsed.from || !parsed.to || (lockedMode && parsed.mode !== lockedMode)) return null
    return { ...initialDashboardFilter(today, lockedMode), ...parsed }
  } catch {
    return null
  }
}

/**
 * Staff statistics: shared filters and pages (overview, routes, exceptions) by role — no fare amounts here.
 */
export function StaffDashboardScreen() {
  const user = useAuthStore((s) => s.user)
  if (user?.userType !== "STAFF") return null
  const pages = visibleStatsPages(user.roles, user.permissions)
  if (!pages.length) return null
  return <StaffAnalyticsView key={user.userAccountId} user={user} pages={pages} />
}

function StaffAnalyticsView({ user, pages }: { user: CurrentUser; pages: readonly StatsPageKey[] }) {
  const { t } = useTranslation()
  const guessedMode = resolveGateNetwork(user)
  const storageKey = `unipass.dashboard.filter.v2.${user.userAccountId}`
  const today = useMemo(() => vietnamDay(new Date()), [])
  const [draft, setDraft] = useState<DashboardFilter>(() => readStoredFilter(storageKey, today, guessedMode) ?? initialDashboardFilter(today, guessedMode))
  const [applied, setApplied] = useState<DashboardFilter>(draft)
  const [selectedPage, setSelectedPage] = useState<StatsPageKey>(pages[0] ?? "overview")
  const activePage = pages.includes(selectedPage) ? selectedPage : pages[0] ?? "overview"
  const [overviewVisit, setOverviewVisit] = useState(0)
  const [data, setData] = useState<StaffAnalytics | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [openRide, setOpenRide] = useState<number | null>(null)
  const [overviewExporting, setOverviewExporting] = useState(false)

  const baselineLockedMode = useMemo((): ReturnType<typeof resolveGateNetwork> => {
    if (data && !data.modeFilterAllowed && (data.scopeCode === "BUS" || data.scopeCode === "METRO")) {
      return data.scopeCode
    }
    return guessedMode
  }, [data, guessedMode])

  const appliedKey = JSON.stringify(applied)
  const analyticsQuery = useMemo(() => toAnalyticsQuery(JSON.parse(appliedKey) as DashboardFilter), [appliedKey])
  const operatorFilterAllowed = data ? data.modeFilterAllowed : guessedMode === null

  useEffect(() => {
    return dashboardRequest(
      () => getStaffAnalytics(analyticsQuery),
      (result) => {
        setData(result)
        setError(null)
      },
      (err) => setError(err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." })),
    )
  }, [analyticsQuery, overviewVisit, t])

  function changePage(key: string) {
    // The shared header stays mounted across tabs. Refresh its overview only on returning to that tab.
    if (key === "overview" && activePage !== "overview") {
      setOverviewVisit((visit) => visit + 1)
    }
    setSelectedPage(key as StatsPageKey)
  }

  const dirty = JSON.stringify(draft) !== appliedKey
  const resetDisabled = !dirty && isDashboardFilterDefault(applied, today, baselineLockedMode)

  const apply = useCallback(() => {
    setData(null)
    setApplied(draft)
    sessionStorage.setItem(storageKey, JSON.stringify(draft))
  }, [draft, storageKey])
  const reset = useCallback(() => {
    const next = initialDashboardFilter(today, baselineLockedMode)
    if (!isDashboardFilterDefault(applied, today, baselineLockedMode)) {
      setError(null)
      setData(null)
      setApplied(next)
      sessionStorage.setItem(storageKey, JSON.stringify(next))
    }
    setDraft(next)
  }, [applied, baselineLockedMode, storageKey, today])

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
              query={analyticsQuery}
              filter={applied}
              selectedRideId={openRide}
              onOpenRide={setOpenRide}
              onCloseDrill={() => setOpenRide(null)}
            />
          )
        } else if (page === "exceptions") {
          children = <ExceptionsTab key={appliedKey} query={analyticsQuery} filter={applied} onOpenRide={setOpenRide} />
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
                  query={analyticsQuery}
                  selectedRideId={openRide}
                  onOpenRide={setOpenRide}
                  onCloseDrill={() => setOpenRide(null)}
                />
              </div>
            </>
          )
        }
        return { key: page, label, children: <div className="pt-2">{children}</div> }
      }),
    [applied, appliedKey, data, onOverviewExport, openRide, overviewExporting, pages, analyticsQuery, t],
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

      <Tabs activeKey={activePage} destroyOnHidden onChange={changePage} items={tabItems} />
      <JourneyDrawer rideId={openRide} onClose={() => setOpenRide(null)} />
    </div>
  )
}
