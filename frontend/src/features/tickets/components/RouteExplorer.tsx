"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Empty, Input, Pagination, Spin } from "antd"
import { ClockCircleOutlined, EnvironmentOutlined, RightOutlined, SearchOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { shortDashes } from "../../../lib/util/shortDashes"
import { ApiError } from "../../../lib/api/apiClient"
import { listRoutes } from "../../../services/networkCatalogService"
import { getMetroStation, getTimetable, listMetroLines, listTimetables } from "../../../services/timetableService"
import type { RouteDto } from "../../../types/network"
import {
  addDays,
  dayTypeOf,
  formatSlash,
  isoDate,
  nextBusTrip,
  nextMetroTrip,
  publishedBusCode,
  publishedMetroCode,
  startOfToday,
  type NextTrip,
} from "../../timetable/lib/schedule"
import { RouteDetailModal } from "./RouteDetailModal"

type ModeFilter = "all" | "bus" | "metro"

const PAGE_SIZE = 6

function isMetro(route: RouteDto): boolean {
  return route.modeId === 2 || route.routeCode.toUpperCase().startsWith("METRO")
}

function FilterChip({
  active,
  tone,
  onClick,
  children,
}: {
  active: boolean
  tone: ModeFilter
  onClick: () => void
  children: string
}) {
  const activeClass =
    tone === "bus"
      ? "border-warning bg-warning-soft text-warning"
      : tone === "metro"
        ? "border-metro bg-primary-soft text-primary-dark"
        : "border-primary bg-primary-soft text-primary-dark"
  return (
    <button
      type="button"
      aria-pressed={active}
      onClick={onClick}
      className={`rounded-full border px-3 py-1 text-xs font-semibold transition ${
        active ? activeClass : "border-border bg-surface text-text-muted hover:border-primary-border hover:text-text"
      }`}
    >
      {children}
    </button>
  )
}

/** Search state owned by the trips screen, so one search box and one mode filter drive both views (UNI-80 Q9). */
export interface EmbeddedRouteSearch {
  mode: "bus" | "metro"
  query: string
}

/** Passenger search of routes; opens stop+map modal like gate staff. */
export function RouteExplorer({ embedded }: { embedded?: EmbeddedRouteSearch }) {
  const { t } = useTranslation()
  const [routes, setRoutes] = useState<RouteDto[]>([])
  const [ownQuery, setQuery] = useState("")
  const [ownMode, setMode] = useState<ModeFilter>("all")
  const query = embedded?.query ?? ownQuery
  const mode: ModeFilter = embedded?.mode ?? ownMode
  const [page, setPage] = useState(1)
  const searchKey = `${mode}|${query}`
  const [prevSearchKey, setPrevSearchKey] = useState(searchKey)
  if (searchKey !== prevSearchKey) {
    setPrevSearchKey(searchKey)
    setPage(1)
  }
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [selectedRouteId, setSelectedRouteId] = useState<number | null>(null)
  const [hints, setHints] = useState<Record<string, { when: string; time: string; path: string }>>({})

  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        const data = await listRoutes()
        if (!cancelled) {
          setRoutes(
            data
              .filter((r) => (r.status === "ACTIVE" || !r.status) && !r.routeCode.toUpperCase().startsWith("DEMO-"))
              .map((route) => ({ ...route, routeName: shortDashes(route.routeName) })),
          )
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof ApiError
              ? err.message
              : t("ticket.routeLoadError", { fallback: "Không tải được danh sách tuyến." }),
          )
        }
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [t])

  useEffect(() => {
    let cancelled = false
    const describe = (trip: NextTrip): { when: string; time: string; path: string } => {
      const today = startOfToday()
      const date = trip.when === "tomorrow" ? addDays(today, 1) : today
      const when =
        trip.when === "today"
          ? t("ticket.routeWhenToday", { date: formatSlash(isoDate(date)), fallback: "Hôm nay {{date}}" })
          : trip.when === "tomorrow"
            ? t("ticket.routeWhenTomorrow", { date: formatSlash(isoDate(date)), fallback: "Ngày mai {{date}}" })
            : t("ticket.routeWhenFinished", { fallback: "Hết chuyến hôm nay" })
      return {
        when,
        time: trip.time,
        path: t("recommendation.fromTo", { from: trip.from, to: trip.to, fallback: "{{from}} → {{to}}" }),
      }
    }
    ;(async () => {
      try {
        const now = new Date()
        const nowMin = now.getHours() * 60 + now.getMinutes()
        const tomorrowSame = dayTypeOf(startOfToday()) === dayTypeOf(addDays(startOfToday(), 1))
        const [busRows, metroLines] = await Promise.all([listTimetables(), listMetroLines()])
        const busHints = await Promise.all(
          busRows.map(async (row) => {
            const detail = await getTimetable(row.routeCode)
            const next = nextBusTrip(detail, nowMin, tomorrowSame)
            return next ? ([`bus:${row.routeCode.toUpperCase()}`, describe(next)] as const) : null
          }),
        )
        const dayType = dayTypeOf(startOfToday())
        const metroHints = await Promise.all(
          metroLines.map(async (line) => {
            const station = line.stations[0]
            if (!station) return null
            const board = await getMetroStation(line.lineCode, station.stationSlug, dayType)
            const next = nextMetroTrip(board, station.stationName, nowMin, tomorrowSame)
            return next ? ([`metro:${line.lineCode}`, describe(next)] as const) : null
          }),
        )
        if (cancelled) return
        const nextHints: Record<string, { when: string; time: string; path: string }> = {}
        for (const item of [...busHints, ...metroHints]) {
          if (item) nextHints[item[0]] = item[1]
        }
        setHints(nextHints)
      } catch {
        if (!cancelled) setHints({})
      }
    })()
    return () => {
      cancelled = true
    }
  }, [t])

  const filtered = useMemo(() => {
    const byMode = routes.filter((route) => {
      if (mode === "all") return true
      return mode === "metro" ? isMetro(route) : !isMetro(route)
    })
    const q = shortDashes(query).trim().toLowerCase()
    if (!q) return byMode
    return byMode.filter(
      (r) =>
        r.routeCode.toLowerCase().includes(q) ||
        r.routeName.toLowerCase().includes(q) ||
        r.routeKind.toLowerCase().includes(q),
    )
  }, [routes, query, mode])

  const pageCount = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE))
  const currentPage = Math.min(page, pageCount)
  const visible = filtered.slice((currentPage - 1) * PAGE_SIZE, currentPage * PAGE_SIZE)

  return (
    <section className="overflow-hidden rounded-2xl border border-border bg-surface shadow-card">
      {embedded ? null : (
      <div className="border-b border-border bg-surface-muted px-5 py-4 sm:px-6">
        <div className="flex items-start gap-3">
          <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-info-soft text-info">
            <EnvironmentOutlined aria-hidden />
          </span>
          <div className="min-w-0">
            <h2 className="m-0 text-base font-bold text-text sm:text-lg">
              {t("ticket.routeExplorerTitle", { fallback: "Tra cứu tuyến & điểm dừng" })}
            </h2>
            <p className="mb-0 mt-1 text-sm leading-relaxed text-text-muted">
              {t("ticket.routeExplorerHint", {
                fallback: "Danh sách tuyến đang chạy. Lọc theo buýt hoặc metro, rồi mở sơ đồ điểm dừng và bản đồ.",
              })}
            </p>
          </div>
        </div>

        <div className="mt-4 flex flex-col gap-3 lg:flex-row lg:items-center">
          <Input
            allowClear
            size="large"
            prefix={<SearchOutlined className="text-text-muted" />}
            value={query}
            onChange={(e) => {
              setQuery(e.target.value)
              setPage(1)
            }}
            placeholder={t("ticket.routeSearchPlaceholder", {
              fallback: "Tìm theo mã hoặc tên tuyến…",
            })}
            aria-label={t("ticket.routeSearchPlaceholder", { fallback: "Tìm theo mã hoặc tên tuyến…" })}
            className="lg:max-w-md"
          />
          <div className="flex flex-wrap gap-2" role="group">
            <FilterChip
              tone="all"
              active={mode === "all"}
              onClick={() => {
                setMode("all")
                setPage(1)
              }}
            >
              {t("ticket.routeFilterAll", { fallback: "Tất cả" })}
            </FilterChip>
            <FilterChip
              tone="bus"
              active={mode === "bus"}
              onClick={() => {
                setMode("bus")
                setPage(1)
              }}
            >
              {t("ticket.routeFilterBus", { fallback: "Xe buýt" })}
            </FilterChip>
            <FilterChip
              tone="metro"
              active={mode === "metro"}
              onClick={() => {
                setMode("metro")
                setPage(1)
              }}
            >
              {t("ticket.routeFilterMetro", { fallback: "Metro" })}
            </FilterChip>
          </div>
        </div>
      </div>
      )}

      <div className="px-5 py-4 sm:px-6">
        {error ? <Alert type="error" showIcon title={error} className="mb-3" /> : null}

        {loading ? (
          <div className="flex justify-center py-10">
            <Spin />
          </div>
        ) : filtered.length === 0 ? (
          <Empty
            description={t("ticket.routeSearchEmpty", {
              fallback: "Không có tuyến khớp từ khóa.",
            })}
          />
        ) : (
          <ul className="m-0 grid list-none grid-cols-1 gap-3 p-0 md:grid-cols-2">
            {visible.map((route) => {
              const metro = isMetro(route)
              const busCode = publishedBusCode(route.routeCode)
              const metroCode = publishedMetroCode(route.routeCode)
              const hint = busCode ? hints[`bus:${busCode}`] : metroCode ? hints[`metro:${metroCode}`] : undefined
              return (
                <li key={route.routeId}>
                  <button
                    type="button"
                    onClick={() => setSelectedRouteId(route.routeId)}
                    aria-label={`${route.routeCode} ${route.routeName}`}
                    className="group flex w-full items-stretch overflow-hidden rounded-xl border border-border bg-surface text-left transition hover:border-primary-border hover:shadow-card"
                  >
                    <span className={`w-1.5 shrink-0 ${metro ? "bg-metro" : "bg-bus"}`} aria-hidden />
                    <span className="flex min-w-0 flex-1 items-center gap-3 px-4 py-3">
                      <span
                        className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-lg text-sm font-bold ${
                          metro ? "bg-primary-soft text-primary-dark" : "bg-warning-soft text-warning"
                        }`}
                        aria-hidden
                      >
                        {metro ? "M" : "B"}
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className="flex flex-wrap items-center gap-2">
                          <span className="text-sm font-bold text-text">{route.routeCode}</span>
                          <span className="text-xs text-text-muted">
                            {metro
                              ? t("ticket.routeModeMetro", { fallback: "Metro" })
                              : t("ticket.routeModeBus", { fallback: "Xe buýt" })}
                          </span>
                        </span>
                        <span className="mt-0.5 block truncate text-sm text-text-muted">{route.routeName}</span>
                        {hint ? (
                          <span className="mt-2 flex items-center gap-2 rounded-lg bg-surface-muted px-2 py-1.5">
                            <ClockCircleOutlined className={metro ? "text-primary-dark" : "text-warning"} aria-hidden />
                            <span className="min-w-0">
                              <span className="block text-xs text-text-muted">{hint.when}</span>
                              <span className="block truncate text-sm font-bold tabular-nums text-text">
                                {hint.time} · {shortDashes(hint.path)}
                              </span>
                            </span>
                          </span>
                        ) : null}
                      </span>
                      <span className="hidden text-xs font-medium text-text-muted group-hover:text-primary sm:inline">
                        {t("ticket.routeOpen", { fallback: "Xem bản đồ" })}
                      </span>
                      <RightOutlined className="text-text-muted group-hover:text-primary" />
                    </span>
                  </button>
                </li>
              )
            })}
          </ul>
        )}

        {!loading && filtered.length > PAGE_SIZE ? (
          <div className="mt-4 flex justify-end">
            <Pagination
              current={currentPage}
              pageSize={PAGE_SIZE}
              total={filtered.length}
              showSizeChanger={false}
              onChange={setPage}
              showTotal={(total) => t("ticket.routeResultCount", { fallback: "{{count}} tuyến", count: total })}
            />
          </div>
        ) : null}
      </div>

      <RouteDetailModal
        open={selectedRouteId != null}
        routeId={selectedRouteId}
        onClose={() => setSelectedRouteId(null)}
      />
    </section>
  )
}
