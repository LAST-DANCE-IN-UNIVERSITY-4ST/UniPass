"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Empty, Spin } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { getMetroStation, listMetroLines } from "../../../services/timetableService"
import type { MetroLine, MetroStationTimetable } from "../../../types/timetable"
import { catalogRouteCode, dayTypeOf, formatSlash, isoDate, minutesOf, periodOf, type Period } from "../lib/schedule"
import { CatalogLineMap } from "./CatalogLineMap"
import { ChoiceChip, TripSheet, TripTimeline, type TimelineTrip, type TripFact } from "./ScheduleParts"

type Direction = "outbound" | "inbound"

/** Published trains at one Hanoi Metro station. Display and trip suggestion only. */
export function MetroBoard({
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
  const [lines, setLines] = useState<MetroLine[]>([])
  const [lineCode, setLineCode] = useState<string | null>(null)
  const [slug, setSlug] = useState<string | null>(null)
  const [direction, setDirection] = useState<Direction>("outbound")
  const [detail, setDetail] = useState<MetroStationTimetable | null>(null)
  const [listLoading, setListLoading] = useState(true)
  const [detailLoading, setDetailLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [selected, setSelected] = useState<TripFact | null>(null)

  const dayType = dayTypeOf(day)

  useEffect(() => {
    let cancelled = false
    listMetroLines()
      .then((rows) => {
        if (cancelled) return
        setLines(rows)
        setLineCode((current) => current ?? rows[0]?.lineCode ?? null)
        setSlug((current) => current ?? rows[0]?.stations[0]?.stationSlug ?? null)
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

  const needle = query.trim().toLowerCase()
  const visibleLines = lines.filter((line) => {
    if (!needle) return true
    return (
      line.lineCode.toLowerCase().includes(needle) ||
      line.lineName.toLowerCase().includes(needle) ||
      line.stations.some((station) => station.stationName.toLowerCase().includes(needle))
    )
  })
  const line = visibleLines.find((item) => item.lineCode === lineCode) ?? visibleLines[0] ?? null

  useEffect(() => {
    if (!line) return
    if (line.lineCode !== lineCode) setLineCode(line.lineCode)
    if (!line.stations.some((station) => station.stationSlug === slug)) {
      setSlug(line.stations[0]?.stationSlug ?? null)
    }
  }, [line, lineCode, slug])

  useEffect(() => {
    if (!needle || !line) return
    const hit = line.stations.find((station) => station.stationName.toLowerCase().includes(needle))
    if (hit) setSlug(hit.stationSlug)
  }, [needle, line])

  useEffect(() => {
    if (!lineCode || !slug) return
    let cancelled = false
    setDetailLoading(true)
    getMetroStation(lineCode, slug, dayType)
      .then((board) => {
        if (cancelled) return
        setDetail(board)
        setError(null)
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
  }, [lineCode, slug, dayType, t])

  useEffect(() => {
    if (!detail) return
    if (detail.departures.some((row) => row.directionCode === direction)) return
    const other = detail.departures.find((row) => row.directionCode !== direction)
    if (other) setDirection(other.directionCode)
  }, [detail, direction])

  const isToday = isoDate(day) === isoDate(new Date())
  const stationName = detail?.stationName ?? ""

  const destOf = (value: Direction): string =>
    detail?.departures.find((row) => row.directionCode === value && row.destName)?.destName ?? ""

  const trips = useMemo(() => {
    if (!detail) return []
    return detail.departures
      .filter((row) => row.directionCode === direction)
      .filter((row) => period === "all" || periodOf(row.departTime) === period)
      .map((row) => {
        const wait = isToday ? minutesOf(row.departTime) - nowMinutes : null
        const past = wait != null && wait < 0
        const amenities = [
          detail.hasElevator ? t("recommendation.metroAmenityElevator", { fallback: "Thang máy" }) : null,
          detail.hasWc ? t("recommendation.metroAmenityWc", { fallback: "Nhà vệ sinh" }) : null,
          detail.hasParking ? t("recommendation.metroAmenityParking", { fallback: "Bãi xe" }) : null,
          detail.hasWifi ? t("recommendation.metroAmenityWifi", { fallback: "Wifi" }) : null,
        ].filter((item): item is string => item !== null)
        const fact: TripFact = {
          id: `${detail.lineCode}-${detail.stationSlug}-${dayType}-${row.directionCode}-${row.sortOrder}-${row.departTime}`,
          mode: "metro",
          lineCode: detail.lineCode,
          lineName: detail.lineName,
          time: row.departTime,
          dateIso: isoDate(day),
          weekdayIndex: day.getDay(),
          dayType,
          boardPlace: stationName,
          destination: row.destName ?? "",
          boardLatitude: null,
          boardLongitude: null,
          destinationLatitude: null,
          destinationLongitude: null,
          stops: [],
          runFrom: row.originName ?? stationName,
          runTo: row.destName ?? "",
          extras: [
            detail.hoursStart && detail.hoursEnd
              ? {
                  label: t("recommendation.metroHours", {
                    start: detail.hoursStart,
                    end: detail.hoursEnd,
                    fallback: "Ga mở {{start}}–{{end}}",
                  }),
                  value: `${detail.hoursStart}–${detail.hoursEnd}`,
                }
              : null,
            detail.frequencyText
              ? { label: t("recommendation.frequencyLabel", { fallback: "Tần suất" }), value: detail.frequencyText }
              : null,
            amenities.length > 0
              ? { label: t("recommendation.amenities", { fallback: "Tiện nghi" }), value: amenities.join(" · ") }
              : null,
          ].filter((item): item is { label: string; value: string } => item !== null),
          note: t("recommendation.metroSource", {
            date: line ? formatSlash(line.fetchedOn) : "",
            fallback: "Nguồn metrohanoi.vn, chụp ngày {{date}}. Giờ tại ga, không dùng để tính cước.",
          }),
          sourceUrl: detail.sourceUrl,
          waitMinutes: wait,
        }
        const item: TimelineTrip = {
          id: fact.id,
          time: row.departTime,
          title: row.destName
            ? t("recommendation.towardsDest", { dest: row.destName, fallback: "Đi {{dest}}" })
            : stationName,
          subtitle: stationName,
          past,
          next: false,
          fact,
        }
        return item
      })
      .filter((item) => !upcomingOnly || !item.past)
  }, [detail, direction, period, isToday, nowMinutes, day, dayType, stationName, upcomingOnly, line, t])

  const nextIndex = trips.findIndex((item) => !item.past)
  const timeline = trips.map((item, index) => ({ ...item, next: isToday && index === nextIndex && nextIndex >= 0 }))
  const nextTrip = timeline.find((item) => item.next) ?? (!isToday ? timeline[0] ?? null : null)

  return (
    <div className="flex flex-col gap-4 px-4 py-4 sm:px-5">
      {error ? <Alert type="error" showIcon message={error} /> : null}
      {listLoading ? (
        <div className="flex justify-center py-10">
          <Spin />
        </div>
      ) : visibleLines.length === 0 ? (
        <Empty description={t("recommendation.empty", { fallback: "Chưa có biểu đồ giờ xuất bến." })} />
      ) : (
        <>
          <div className="flex flex-wrap gap-2">
            {visibleLines.map((item) => (
              <ChoiceChip
                key={item.lineCode}
                active={item.lineCode === line?.lineCode}
                onClick={() => {
                  setLineCode(item.lineCode)
                  setSlug(item.stations[0]?.stationSlug ?? null)
                  setDirection("outbound")
                }}
              >
                {`${item.lineCode} · ${item.lineName}`}
              </ChoiceChip>
            ))}
          </div>

          <div className="overflow-x-auto pb-1">
            <div className="flex min-w-max">
              {(line?.stations ?? []).map((station, index, stations) => {
                const active = station.stationSlug === slug
                return (
                  <button
                    key={station.stationSlug}
                    type="button"
                    aria-pressed={active}
                    onClick={() => setSlug(station.stationSlug)}
                    className="flex w-20 shrink-0 flex-col items-center text-center"
                  >
                    <span className="relative flex h-4 w-full items-center justify-center">
                      {index > 0 ? <span className="absolute left-0 right-1/2 top-1/2 h-0.5 -translate-y-1/2 bg-primary-border" aria-hidden /> : null}
                      {index < stations.length - 1 ? (
                        <span className="absolute left-1/2 right-0 top-1/2 h-0.5 -translate-y-1/2 bg-primary-border" aria-hidden />
                      ) : null}
                      <span className={`relative z-10 h-3 w-3 rounded-full border-2 border-metro ${active ? "bg-metro" : "bg-surface"}`} aria-hidden />
                    </span>
                    <span className={`mt-1 line-clamp-2 px-1 text-xs font-semibold ${active ? "text-primary-dark" : "text-text-muted"}`}>
                      {station.stationName}
                    </span>
                  </button>
                )
              })}
            </div>
          </div>

          {detailLoading ? (
            <div className="flex justify-center py-10">
              <Spin />
            </div>
          ) : !detail ? null : (
            <div className="grid items-start gap-4 xl:grid-cols-[minmax(0,1fr)_320px]">
            <div className="flex min-w-0 flex-col gap-4 xl:col-start-1">
              <div>
                <h3 className="m-0 text-base font-bold text-text">
                  {detail.lineCode} · {detail.stationName}
                </h3>
                {detail.address ? <p className="m-0 mt-1 text-sm text-text-muted">{detail.address}</p> : null}
              </div>
              <div className="flex flex-wrap gap-2">
                {(["outbound", "inbound"] as const).map((value) => (
                  <ChoiceChip key={value} active={direction === value} onClick={() => setDirection(value)}>
                    {t(value === "outbound" ? "recommendation.metroOutbound" : "recommendation.metroInbound", {
                      dest: destOf(value),
                      fallback: value === "outbound" ? "Chiều đi · {{dest}}" : "Chiều về · {{dest}}",
                    })}
                  </ChoiceChip>
                ))}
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
              <CatalogLineMap catalogRouteCode={catalogRouteCode("metro", detail.lineCode)} />
            </div>
            <div className="min-w-0 xl:col-start-1">
              {timeline.length === 0 ? (
                <Empty description={t("recommendation.metroEmptyDirection", { fallback: "Chiều này không có chuyến tại ga." })} />
              ) : (
                <TripTimeline trips={timeline} onSelect={setSelected} />
              )}
            </div>
            </div>
          )}
        </>
      )}
      <TripSheet trip={selected} onClose={() => setSelected(null)} />
    </div>
  )
}
