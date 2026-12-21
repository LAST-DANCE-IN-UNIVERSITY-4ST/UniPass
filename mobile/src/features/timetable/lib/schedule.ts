import type { Translate } from "../../../lib/i18n/i18nContext"
import { shortDashes } from "../../../lib/util/shortDashes"
import type { MetroDeparture, MetroStationTimetable, TimetableDetail } from "../../../types/timetable"

export type Period = "all" | "morning" | "afternoon" | "evening"
export type DayType = "weekday" | "weekend"

export function outboundMetroDepartures(board: MetroStationTimetable): MetroDeparture[] {
  return board.departures.filter((row) => row.directionCode === "outbound")
}

export function metroOutboundLabel(departures: MetroDeparture[], t: Translate): string {
  const label = t("recommendation.metroOutbound", { fallback: "Chiều đi" })
  const destination = departures.find((row) => row.destName?.trim())?.destName
  return destination ? `${label} · ${shortDashes(destination.trim())}` : label
}

export type NextTrip = {
  time: string
  from: string
  to: string
  place: string
  when: "today" | "tomorrow" | "finished"
}

export function minutesOf(clock: string): number {
  const [hour, minute] = clock.split(":").map((part) => Number(part))
  return hour * 60 + (minute || 0)
}

export function periodOf(clock: string): Exclude<Period, "all"> {
  const hour = Number(clock.slice(0, 2))
  if (hour < 12) return "morning"
  if (hour < 18) return "afternoon"
  return "evening"
}

export function startOfToday(): Date {
  const now = new Date()
  return new Date(now.getFullYear(), now.getMonth(), now.getDate())
}

export function addDays(base: Date, days: number): Date {
  const next = new Date(base)
  next.setDate(next.getDate() + days)
  return next
}

export function isoDate(value: Date): string {
  const month = String(value.getMonth() + 1).padStart(2, "0")
  const day = String(value.getDate()).padStart(2, "0")
  return `${value.getFullYear()}-${month}-${day}`
}

export function formatSlash(iso: string): string {
  const [year, month, day] = iso.split("-")
  if (!year || !month || !day) return iso
  return `${day}/${month}/${year}`
}

export function dayTypeOf(value: Date): DayType {
  const day = value.getDay()
  return day === 0 || day === 6 ? "weekend" : "weekday"
}

export function isSameDay(left: Date, right: Date): boolean {
  return left.getFullYear() === right.getFullYear() && left.getMonth() === right.getMonth() && left.getDate() === right.getDate()
}

/** BUS_01 in the network catalog is Transerco route 01. */
export function publishedBusCode(routeCode: string): string | null {
  const code = routeCode.trim().toUpperCase()
  if (!code.startsWith("BUS_")) return null
  const short = code.slice(4)
  return short.length > 0 ? short : null
}

/** The public metro site uses 2A and 3.1. The catalog stores METRO_2A and METRO_3A. */
export function publishedMetroCode(routeCode: string): string | null {
  const code = routeCode.trim().toUpperCase()
  if (code === "METRO_2A") return "2A"
  if (code === "METRO_3A") return "3.1"
  return null
}

/** Catalog route code for a published line, when the network has a map for it. */
export function catalogRouteCode(mode: "bus" | "metro", lineCode: string): string | null {
  if (mode === "bus") {
    const code = lineCode.trim().toUpperCase()
    return code ? `BUS_${code}` : null
  }
  if (lineCode === "2A") return "METRO_2A"
  if (lineCode === "3.1") return "METRO_3A"
  return null
}

function pickNext(
  rows: { time: string; from: string; to: string; place: string }[],
  nowMinutes: number,
  tomorrowSamePattern: boolean,
): NextTrip | null {
  if (rows.length === 0) return null
  const ordered = [...rows].sort((left, right) => minutesOf(left.time) - minutesOf(right.time))
  const upcoming = ordered.find((row) => minutesOf(row.time) >= nowMinutes)
  if (upcoming) return { ...upcoming, when: "today" }
  const first = ordered[0]
  if (!first) return null
  return { ...first, when: tomorrowSamePattern ? "tomorrow" : "finished" }
}

export function nextBusTrip(detail: TimetableDetail, nowMinutes: number, tomorrowSamePattern: boolean): NextTrip | null {
  return pickNext(
    detail.departures.map((row) => ({
      time: row.departTime,
      from: row.directionCode === "A" ? detail.terminalAName : detail.terminalBName,
      to: row.directionCode === "A" ? detail.terminalBName : detail.terminalAName,
      place: row.directionCode === "A" ? detail.terminalAName : detail.terminalBName,
    })),
    nowMinutes,
    tomorrowSamePattern,
  )
}

export function nextMetroTrip(
  board: MetroStationTimetable,
  stationName: string,
  nowMinutes: number,
  tomorrowSamePattern: boolean,
): NextTrip | null {
  return pickNext(
    outboundMetroDepartures(board).map((row) => ({
      time: row.departTime,
      from: stationName,
      to: row.destName ?? "",
      place: stationName,
    })),
    nowMinutes,
    tomorrowSamePattern,
  )
}
