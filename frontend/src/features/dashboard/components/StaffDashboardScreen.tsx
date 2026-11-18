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
import { initialDashboardFilter, toAnalyticsQuery, type DashboardFilter } from "../lib/dashboardFilter"
import { formatWhen } from "../lib/dashboardFormat"
import { DashboardFilters } from "./DashboardFilters"
import { DashboardKpis } from "./DashboardKpis"
import { ExceptionsTab } from "./ExceptionsTab"
import { JourneyDrawer, JourneysTab } from "./JourneysTab"
import { OverviewTab } from "./OverviewTab"
import { TapEventsTab } from "./TapEventsTab"

/**
 * The staff tap dashboard (UNI-89 SPECS 4.11): the scope and the period at the top, filters, eight key figures, and four tabs:
 * overview, rides, taps, things to check. One filter drives every part; nothing is asked of the server until Apply. Transeco
 * and Metro staff see their own mode; Fare Management Center staff see the whole network and may filter by mode.
 */
export function StaffDashboardScreen() {
  const { t } = useTranslation()
  const user = useAuthStore((s) => s.user)
  const guessedMode = resolveGateNetwork({ organizationType: user?.organizationType, organizationCode: user?.organizationCode, email: user?.email })
  const today = useMemo(() => vietnamDay(new Date()), [])
  const [draft, setDraft] = useState<DashboardFilter>(() => initialDashboardFilter(today, guessedMode))
  const [applied, setApplied] = useState<DashboardFilter>(draft)
  const [data, setData] = useState<StaffAnalytics | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [openRide, setOpenRide] = useState<number | null>(null)

  const appliedKey = JSON.stringify(applied)
  const query = useMemo(() => toAnalyticsQuery(JSON.parse(appliedKey) as DashboardFilter), [appliedKey])

  useEffect(() => {
    let cancelled = false
    getStaffAnalytics(query)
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
  }, [query, t])

  const apply = useCallback(() => {
    setData(null)
    setApplied(draft)
  }, [draft])
  const reset = useCallback(() => {
    const next = initialDashboardFilter(today, guessedMode)
    setDraft(next)
    setData(null)
    setApplied(next)
  }, [today, guessedMode])

  const dirty = JSON.stringify(draft) !== appliedKey

  return (
    <div className="flex flex-col gap-4">
      <header className="flex flex-wrap items-end justify-between gap-2">
        <div>
          <h2 className="m-0 text-lg font-bold text-text">{t("dashboard.stats.title", { fallback: "Thống kê quẹt thẻ và chuyến đi" })}</h2>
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
        lockedMode={data ? (data.modeFilterAllowed ? null : (data.scopeCode as "BUS" | "METRO")) : guessedMode}
        today={today}
        dirty={dirty}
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
      ) : data == null ? (
        <Skeleton active paragraph={{ rows: 6 }} />
      ) : (
        <>
          <DashboardKpis data={data} />
          <Tabs
            items={[
              { key: "overview", label: t("dashboard.stats.tab.overview", { fallback: "Tổng quan" }), children: <OverviewTab data={data} /> },
              { key: "journeys", label: t("dashboard.stats.tab.journeys", { fallback: "Chuyến đi" }), children: <JourneysTab query={query} initialStatus={null} onOpen={setOpenRide} /> },
              { key: "taps", label: t("dashboard.stats.tab.taps", { fallback: "Giao dịch quẹt" }), children: <TapEventsTab query={query} /> },
              {
                key: "check",
                label: t("dashboard.stats.tab.check", { fallback: "Cần kiểm tra" }),
                children: <ExceptionsTab query={query} onOpenRide={setOpenRide} />,
              },
            ]}
          />
        </>
      )}
      <JourneyDrawer rideId={openRide} onClose={() => setOpenRide(null)} />
    </div>
  )
}
