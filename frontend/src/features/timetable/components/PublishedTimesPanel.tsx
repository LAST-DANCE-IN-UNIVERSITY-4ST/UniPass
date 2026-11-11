"use client"

import { useEffect, useMemo, useState } from "react"
import { Empty, Spin } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { getMetroStation, getTimetable, listMetroLines } from "../../../services/timetableService"
import type { MetroLine, MetroStationTimetable, TimetableDetail } from "../../../types/timetable"
import {
  dayTypeOf,
  formatSlash,
  isoDate,
  minutesOf,
  periodOf,
  publishedBusCode,
  publishedMetroCode,
  startOfToday,
  type Period,
} from "../lib/schedule"
import { ChoiceChip, DateStrip, TripSheet, TripTimeline, type TimelineTrip, type TripFact } from "./ScheduleParts"

function nowMinutes(): number {
  const now = new Date()
  return now.getHours() * 60 + now.getMinutes()
}

/** Published clocks for one catalog route, inside the route-detail dialog. */
export function PublishedTimesPanel({ routeCode }: { routeCode: string }) {
  const busCode = publishedBusCode(routeCode)
  const metroCode = publishedMetroCode(routeCode)
  if (!busCode && !metroCode) return null
  return busCode ? <BusTimes routeCode={busCode} /> : <MetroTimes lineCode={metroCode ?? ""} />
}

function BusTimes({ routeCode }: { routeCode: string }) {
  const { t } = useTranslation()
  const [day, setDay] = useState(startOfToday)
  const [direction, setDirection] = useState<"A" | "B">("A")
  const [period, setPeriod] = useState<Period>("all")
  const [detail, setDetail] = useState<TimetableDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [missing, setMissing] = useState(false)
  const [selected, setSelected] = useState<TripFact | null>(null)
  const [clock, setClock] = useState(nowMinutes)

  useEffect(() => {
    const timer = window.setInterval(() => setClock(nowMinutes()), 30_000)
    return () => window.clearInterval(timer)
  }, [])

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    getTimetable(routeCode)
      .then((data) => {
        if (cancelled) return
        setDetail(data)
        setMissing(false)
      })
      .catch(() => {
        if (!cancelled) {
          setDetail(null)
          setMissing(true)
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [routeCode])

  const isToday = isoDate(day) === isoDate(new Date())
  const fromName = detail ? (direction === "A" ? detail.terminalAName : detail.terminalBName) : ""
  const toName = detail ? (direction === "A" ? detail.terminalBName : detail.terminalAName) : ""
  const fromLatitude = detail ? (direction === "A" ? detail.terminalALatitude : detail.terminalBLatitude) : null
  const fromLongitude = detail ? (direction === "A" ? detail.terminalALongitude : detail.terminalBLongitude) : null
  const toLatitude = detail ? (direction === "A" ? detail.terminalBLatitude : detail.terminalALatitude) : null
  const toLongitude = detail ? (direction === "A" ? detail.terminalBLongitude : detail.terminalALongitude) : null
  const directionStops = (detail?.stops ?? []).filter((stop) => stop.directionCode === direction)

  const timeline = useMemo(() => {
    if (!detail) return []
    const rows = detail.departures
      .filter((row) => row.directionCode === direction)
      .filter((row) => period === "all" || periodOf(row.departTime) === period)
    const items: TimelineTrip[] = rows.map((row) => {
      const wait = isToday ? minutesOf(row.departTime) - clock : null
      const fact: TripFact = {
        id: `${detail.routeCode}-${row.directionCode}-${row.vehicleNo}-${row.sortOrder}`,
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
      return {
        id: fact.id,
        time: row.departTime,
        title: t("recommendation.fromTo", { from: fromName, to: toName, fallback: "{{from}} → {{to}}" }),
        subtitle: t("recommendation.duty", { no: row.vehicleNo, fallback: "Nốt {{no}}" }),
        past: wait != null && wait < 0,
        next: false,
        fact,
      }
    })
    const nextIndex = items.findIndex((item) => !item.past)
    return items.map((item, index) => ({ ...item, next: isToday && index === nextIndex }))
  }, [detail, direction, period, isToday, clock, day, fromName, toName, fromLatitude, fromLongitude, toLatitude, toLongitude, directionStops, t])

  if (missing) return null

  return (
    <section className="mb-4 rounded-xl border border-border bg-surface">
      <div className="border-b border-border px-3 py-3">
        <h3 className="m-0 text-sm font-bold text-text">{t("ticket.publishedTimes", { fallback: "Giờ chạy đã công bố" })}</h3>
        <p className="m-0 mt-1 text-xs text-text-muted">
          {t("ticket.publishedTimesHint", { fallback: "Chọn ngày và chiều. Bấm một chuyến để xem giờ đi." })}
        </p>
      </div>
      <div className="flex flex-col gap-3 px-3 py-3">
        <DateStrip value={day} onChange={setDay} />
        {loading ? (
          <div className="flex justify-center py-6">
            <Spin />
          </div>
        ) : !detail ? null : (
          <>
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
              <ChoiceChip active={period === "all"} onClick={() => setPeriod("all")}>
                {t("recommendation.periodAll", { fallback: "Cả ngày" })}
              </ChoiceChip>
              <ChoiceChip active={period === "morning"} onClick={() => setPeriod("morning")}>
                {t("recommendation.periodMorning", { fallback: "Sáng" })}
              </ChoiceChip>
              <ChoiceChip active={period === "afternoon"} onClick={() => setPeriod("afternoon")}>
                {t("recommendation.periodAfternoon", { fallback: "Chiều" })}
              </ChoiceChip>
              <ChoiceChip active={period === "evening"} onClick={() => setPeriod("evening")}>
                {t("recommendation.periodEvening", { fallback: "Tối" })}
              </ChoiceChip>
            </div>
            {timeline.length === 0 ? (
              <Empty description={t("recommendation.noTrips", { fallback: "Không có chuyến khớp bộ lọc." })} />
            ) : (
              <TripTimeline trips={timeline} onSelect={setSelected} />
            )}
          </>
        )}
      </div>
      <TripSheet trip={selected} onClose={() => setSelected(null)} />
    </section>
  )
}

function MetroTimes({ lineCode }: { lineCode: string }) {
  const { t } = useTranslation()
  const [day, setDay] = useState(startOfToday)
  const [line, setLine] = useState<MetroLine | null>(null)
  const [slug, setSlug] = useState<string | null>(null)
  const [direction, setDirection] = useState<"outbound" | "inbound">("outbound")
  const [detail, setDetail] = useState<MetroStationTimetable | null>(null)
  const [loadingLine, setLoadingLine] = useState(true)
  const [loadingBoard, setLoadingBoard] = useState(false)
  const [missing, setMissing] = useState(false)
  const [selected, setSelected] = useState<TripFact | null>(null)
  const [clock, setClock] = useState(nowMinutes)
  const dayType = dayTypeOf(day)

  useEffect(() => {
    const timer = window.setInterval(() => setClock(nowMinutes()), 30_000)
    return () => window.clearInterval(timer)
  }, [])

  useEffect(() => {
    let cancelled = false
    listMetroLines()
      .then((rows) => {
        if (cancelled) return
        const match = rows.find((item) => item.lineCode === lineCode) ?? null
        setLine(match)
        setSlug(match?.stations[0]?.stationSlug ?? null)
        setMissing(match == null)
      })
      .catch(() => {
        if (!cancelled) setMissing(true)
      })
      .finally(() => {
        if (!cancelled) setLoadingLine(false)
      })
    return () => {
      cancelled = true
    }
  }, [lineCode])

  useEffect(() => {
    if (!slug) return
    let cancelled = false
    setLoadingBoard(true)
    getMetroStation(lineCode, slug, dayType)
      .then((board) => {
        if (!cancelled) setDetail(board)
      })
      .catch(() => {
        if (!cancelled) setDetail(null)
      })
      .finally(() => {
        if (!cancelled) setLoadingBoard(false)
      })
    return () => {
      cancelled = true
    }
  }, [lineCode, slug, dayType])

  const isToday = isoDate(day) === isoDate(new Date())
  const timeline = useMemo(() => {
    if (!detail) return []
    const rows = detail.departures.filter((row) => row.directionCode === direction)
    const items: TimelineTrip[] = rows.map((row) => {
      const wait = isToday ? minutesOf(row.departTime) - clock : null
      const fact: TripFact = {
        id: `${detail.stationSlug}-${row.directionCode}-${row.sortOrder}-${row.departTime}`,
        mode: "metro",
        lineCode: detail.lineCode,
        lineName: detail.lineName,
        time: row.departTime,
        dateIso: isoDate(day),
        weekdayIndex: day.getDay(),
        dayType,
        boardPlace: detail.stationName,
        destination: row.destName ?? "",
        boardLatitude: null,
        boardLongitude: null,
        destinationLatitude: null,
        destinationLongitude: null,
        stops: [],
        runFrom: row.originName ?? detail.stationName,
        runTo: row.destName ?? "",
        extras: detail.frequencyText
          ? [{ label: t("recommendation.frequencyLabel", { fallback: "Tần suất" }), value: detail.frequencyText }]
          : [],
        note: t("recommendation.metroSource", {
          date: line ? formatSlash(line.fetchedOn) : "",
          fallback: "Nguồn metrohanoi.vn, chụp ngày {{date}}. Giờ tại ga, không dùng để tính cước.",
        }),
        sourceUrl: detail.sourceUrl,
        waitMinutes: wait,
      }
      return {
        id: fact.id,
        time: row.departTime,
        title: row.destName ? t("recommendation.towardsDest", { dest: row.destName, fallback: "Đi {{dest}}" }) : detail.stationName,
        subtitle: detail.stationName,
        past: wait != null && wait < 0,
        next: false,
        fact,
      }
    })
    const nextIndex = items.findIndex((item) => !item.past)
    return items.map((item, index) => ({ ...item, next: isToday && index === nextIndex }))
  }, [detail, direction, isToday, clock, day, dayType, line, t])

  if (missing) return null

  return (
    <section className="mb-4 rounded-xl border border-border bg-surface">
      <div className="border-b border-border px-3 py-3">
        <h3 className="m-0 text-sm font-bold text-text">{t("ticket.publishedTimes", { fallback: "Giờ chạy đã công bố" })}</h3>
        <p className="m-0 mt-1 text-xs text-text-muted">
          {t("ticket.publishedTimesHint", { fallback: "Chọn ngày, ga và chiều. Bấm một chuyến để xem giờ đi." })}
        </p>
      </div>
      <div className="flex flex-col gap-3 px-3 py-3">
        <DateStrip value={day} onChange={setDay} />
        {loadingLine || loadingBoard ? (
          <div className="flex justify-center py-6">
            <Spin />
          </div>
        ) : (
          <>
            <div className="flex gap-2 overflow-x-auto">
              {(line?.stations ?? []).map((station) => (
                <ChoiceChip key={station.stationSlug} active={station.stationSlug === slug} onClick={() => setSlug(station.stationSlug)}>
                  {station.stationName}
                </ChoiceChip>
              ))}
            </div>
            <div className="flex flex-wrap gap-2">
              {(["outbound", "inbound"] as const).map((value) => (
                <ChoiceChip key={value} active={direction === value} onClick={() => setDirection(value)}>
                  {t(value === "outbound" ? "recommendation.metroOutbound" : "recommendation.metroInbound", {
                    dest: detail?.departures.find((row) => row.directionCode === value)?.destName ?? "",
                    fallback: value === "outbound" ? "Chiều đi · {{dest}}" : "Chiều về · {{dest}}",
                  })}
                </ChoiceChip>
              ))}
            </div>
            {timeline.length === 0 ? (
              <Empty description={t("recommendation.metroEmptyDirection", { fallback: "Chiều này không có chuyến tại ga." })} />
            ) : (
              <TripTimeline trips={timeline} onSelect={setSelected} />
            )}
          </>
        )}
      </div>
      <TripSheet trip={selected} onClose={() => setSelected(null)} />
    </section>
  )
}
