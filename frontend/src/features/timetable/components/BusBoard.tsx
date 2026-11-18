"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Empty, Spin } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getTimetable, listTimetables } from "../../../services/timetableService"
import type { TimetableDetail, TimetableRoute } from "../../../types/timetable"
import { formatSlash, isoDate, minutesOf, periodOf, type Period } from "../lib/schedule"
import { EndsMap } from "./EndsMap"
import { ChoiceChip, TripSheet, TripTimeline, type TimelineTrip, type TripFact } from "./ScheduleParts"

type Direction = "A" | "B"

/** Transerco terminal board. Clocks are departures from the two ends, not times at each stop. */
export function BusBoard({
  day,
  period,
  upcomingOnly,
  query,
  nowMinutes,
}: {
  day: Date
  period: Period
  upcomingOnly: boolean
  query: string
  nowMinutes: number
}) {
  const { t } = useTranslation()
  const [routes, setRoutes] = useState<TimetableRoute[]>([])
  const [selectedCode, setSelectedCode] = useState<string | null>(null)
  const [detail, setDetail] = useState<TimetableDetail | null>(null)
  const [direction, setDirection] = useState<Direction>("A")
  const [listLoading, setListLoading] = useState(true)
  const [detailLoading, setDetailLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [selected, setSelected] = useState<TripFact | null>(null)

  useEffect(() => {
    let cancelled = false
    listTimetables()
      .then((data) => {
        if (cancelled) return
        setRoutes(data)
        setSelectedCode((current) => current ?? data[0]?.routeCode ?? null)
      })
      .catch((err: unknown) => {
        if (!cancelled) {
          setError(err instanceof ApiError ? err.message : t("recommendation.loadError", { fallback: "Không tải được giờ xuất bến." }))
        }
      })
      .finally(() => {
        if (!cancelled) setListLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [t])

  useEffect(() => {
    if (!selectedCode) {
      setDetail(null)
      return
    }
    let cancelled = false
    setDetailLoading(true)
    getTimetable(selectedCode)
      .then((data) => {
        if (!cancelled) setDetail(data)
      })
      .catch((err: unknown) => {
        if (!cancelled) {
          setDetail(null)
          setError(err instanceof ApiError ? err.message : t("recommendation.loadError", { fallback: "Không tải được giờ xuất bến." }))
        }
      })
      .finally(() => {
        if (!cancelled) setDetailLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [selectedCode, t])

  const needle = query.trim().toLowerCase()
  const visibleRoutes = useMemo(
    () =>
      routes.filter((route) => {
        if (!needle) return true
        return (
          route.routeCode.toLowerCase().includes(needle) ||
          route.routeName.toLowerCase().includes(needle) ||
          route.terminalAName.toLowerCase().includes(needle) ||
          route.terminalBName.toLowerCase().includes(needle)
        )
      }),
    [routes, needle],
  )

  useEffect(() => {
    if (visibleRoutes.length === 0) return
    if (!visibleRoutes.some((route) => route.routeCode === selectedCode)) {
      setSelectedCode(visibleRoutes[0]?.routeCode ?? null)
    }
  }, [visibleRoutes, selectedCode])

  const isToday = isoDate(day) === isoDate(new Date())
  const fromName = detail ? (direction === "A" ? detail.terminalAName : detail.terminalBName) : ""
  const toName = detail ? (direction === "A" ? detail.terminalBName : detail.terminalAName) : ""
  const fromLatitude = detail ? (direction === "A" ? detail.terminalALatitude : detail.terminalBLatitude) : null
  const fromLongitude = detail ? (direction === "A" ? detail.terminalALongitude : detail.terminalBLongitude) : null
  const toLatitude = detail ? (direction === "A" ? detail.terminalBLatitude : detail.terminalALatitude) : null
  const toLongitude = detail ? (direction === "A" ? detail.terminalBLongitude : detail.terminalALongitude) : null
  const directionStops = (detail?.stops ?? []).filter((stop) => stop.directionCode === direction)

  const trips = useMemo(() => {
    if (!detail) return []
    const rows = detail.departures.filter((row) => row.directionCode === direction)
    return rows
      .filter((row) => period === "all" || periodOf(row.departTime) === period)
      .map((row) => {
        const wait = isToday ? minutesOf(row.departTime) - nowMinutes : null
        const past = wait != null && wait < 0
        const fact: TripFact = {
          id: `${detail.routeCode}-${direction}-${row.vehicleNo}-${row.sortOrder}`,
          mode: "bus",
          lineCode: detail.routeCode,
          lineName: detail.routeName,
          time: row.departTime,
          dateIso: isoDate(day),
          weekdayIndex: day.getDay(),
          dayType: null,
          boardPlace: fromName,
          destination: toName,
          boardLatitude: fromLatitude,
          boardLongitude: fromLongitude,
          destinationLatitude: toLatitude,
          destinationLongitude: toLongitude,
          stops: directionStops,
          runFrom: fromName,
          runTo: toName,
          extras: [
            { label: t("recommendation.dutyLabel", { fallback: "Nốt xe" }), value: String(row.vehicleNo) },
            {
              label: t("recommendation.windowLabel", { fallback: "Khung giờ" }),
              value: `${direction === "A" ? detail.terminalAFirst : detail.terminalBFirst}–${direction === "A" ? detail.terminalALast : detail.terminalBLast}`,
            },
          ],
          note: t("recommendation.notice", {
            notice: detail.noticeNumber,
            date: formatSlash(detail.effectiveFrom),
            fallback: "Đây là giờ xe rời hai đầu tuyến, không phải giờ từng điểm dừng. Nguồn: thông báo Transerco số {{notice}}, hiệu lực {{date}}.",
          }),
          sourceUrl: detail.sourceUrl,
          waitMinutes: wait,
        }
        const item: TimelineTrip = {
          id: fact.id,
          time: row.departTime,
          title: t("recommendation.fromTo", { from: fromName, to: toName, fallback: "{{from}} → {{to}}" }),
          subtitle: t("recommendation.duty", { no: row.vehicleNo, fallback: "Nốt {{no}}" }),
          past,
          next: false,
          fact,
        }
        return item
      })
      .filter((item) => !upcomingOnly || !item.past)
  }, [detail, direction, period, isToday, nowMinutes, day, fromName, toName, fromLatitude, fromLongitude, toLatitude, toLongitude, directionStops, upcomingOnly, t])

  const nextIndex = trips.findIndex((item) => !item.past)
  const timeline = trips.map((item, index) => ({ ...item, next: isToday && index === nextIndex && nextIndex >= 0 }))
  const nextTrip = timeline.find((item) => item.next) ?? (!isToday ? timeline[0] ?? null : null)

  return (
    <div className="grid gap-0 lg:grid-cols-[minmax(240px,300px)_minmax(0,1fr)]">
      <div className="flex gap-2 overflow-x-auto border-b border-border p-3 lg:flex-col lg:overflow-visible lg:border-b-0 lg:border-r">
        {listLoading ? (
          <div className="flex justify-center py-8 lg:col-span-1">
            <Spin />
          </div>
        ) : visibleRoutes.length === 0 ? (
          <Empty description={t("recommendation.empty", { fallback: "Chưa có biểu đồ giờ xuất bến." })} />
        ) : (
          visibleRoutes.map((route) => {
            const active = route.routeCode === selectedCode
            return (
              <button
                key={route.routeCode}
                type="button"
                aria-pressed={active}
                onClick={() => {
                  setSelectedCode(route.routeCode)
                  setDirection("A")
                }}
                className={`min-w-[220px] rounded-xl border px-3 py-2 text-left lg:min-w-0 ${
                  active ? "border-warning bg-warning-soft" : "border-border bg-surface hover:border-primary-border"
                }`}
              >
                <span className="flex items-center gap-2">
                  <span className="h-2 w-2 shrink-0 rounded-full bg-bus" aria-hidden />
                  <span className="text-sm font-bold text-text">{route.routeCode}</span>
                </span>
                <span className="mt-0.5 block text-xs text-text-muted">
                  {route.terminalAName} → {route.terminalBName}
                </span>
                <span className="mt-1 block text-xs font-semibold text-text">
                  {route.terminalAFirst}–{route.terminalALast}
                </span>
              </button>
            )
          })
        )}
      </div>

      <div className="min-w-0 px-4 py-4 sm:px-5">
        {error ? <Alert type="error" showIcon message={error} className="mb-3" /> : null}
        {detailLoading ? (
          <div className="flex justify-center py-10">
            <Spin />
          </div>
        ) : !detail ? null : (
          <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,1fr)_320px]">
          <div className="flex min-w-0 flex-col gap-4 xl:col-start-1">
            <div>
              <h3 className="m-0 text-base font-bold text-text">
                {detail.routeCode} · {detail.routeName}
              </h3>
              <p className="m-0 mt-1 text-sm text-text-muted">
                {detail.headwayMinutes
                  ? t("recommendation.headway", { value: detail.headwayMinutes, fallback: "Tần suất {{value}} phút" })
                  : t("recommendation.noHeadway", { fallback: "Không công bố tần suất" })}
                {" · "}
                {t("recommendation.trips", { count: detail.tripsPerDay, fallback: "{{count}} lượt/ngày" })}
              </p>
            </div>

            <div className="flex flex-wrap gap-2">
              {(["A", "B"] as const).map((value) => {
                const from = value === "A" ? detail.terminalAName : detail.terminalBName
                const to = value === "A" ? detail.terminalBName : detail.terminalAName
                return (
                  <ChoiceChip key={value} active={direction === value} onClick={() => setDirection(value)}>
                    {t("recommendation.fromTo", { from, to, fallback: "{{from}} → {{to}}" })}
                  </ChoiceChip>
                )
              })}
            </div>

            {nextTrip ? (
              <button
                type="button"
                onClick={() => setSelected(nextTrip.fact)}
                className="rounded-2xl border border-primary-border bg-primary-soft px-4 py-3 text-left"
              >
                <span className="block text-xs font-semibold text-primary-dark">
                  {isToday
                    ? t("recommendation.nextBanner", { fallback: "Chuyến kế tiếp" })
                    : t("recommendation.firstOfDay", { fallback: "Chuyến đầu ngày" })}
                </span>
                <span className="mt-1 block text-3xl font-bold tabular-nums text-text">{nextTrip.time}</span>
                <span className="mt-1 block text-sm text-text">{nextTrip.title}</span>
              </button>
            ) : null}
          </div>
          <div className="xl:col-start-2 xl:row-span-2 xl:row-start-1">
            <EndsMap
              fromName={fromName}
              toName={toName}
              fromLatitude={fromLatitude}
              fromLongitude={fromLongitude}
              toLatitude={toLatitude}
              toLongitude={toLongitude}
              stops={directionStops}
              mode="bus"
            />
          </div>
          <div className="min-w-0 xl:col-start-1">
            {timeline.length === 0 ? (
              <Empty description={t("recommendation.noTrips", { fallback: "Không có chuyến khớp bộ lọc." })} />
            ) : (
              <TripTimeline trips={timeline} onSelect={setSelected} />
            )}
          </div>
          </div>
        )}
      </div>

      <TripSheet trip={selected} onClose={() => setSelected(null)} />
    </div>
  )
}
