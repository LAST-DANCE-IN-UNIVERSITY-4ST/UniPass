"use client"

import { Drawer } from "antd"
import { RightOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { addDays, formatSlash, isoDate, isSameDay, startOfToday, type DayType, type Period } from "../lib/schedule"
import type { PublishedRouteStop } from "../../../types/timetable"
import { EndsMap } from "./EndsMap"

export type TripFact = {
  id: string
  mode: "bus" | "metro"
  lineCode: string
  lineName: string
  time: string
  dateIso: string
  weekdayIndex: number
  dayType: DayType | null
  boardPlace: string
  destination: string
  boardLatitude: number | null
  boardLongitude: number | null
  destinationLatitude: number | null
  destinationLongitude: number | null
  stops: PublishedRouteStop[]
  runFrom: string
  runTo: string
  extras: { label: string; value: string }[]
  note: string
  sourceUrl: string | null
  waitMinutes: number | null
}

export type TimelineTrip = {
  id: string
  time: string
  title: string
  subtitle: string
  past: boolean
  next: boolean
  fact: TripFact
}

const PERIODS: Period[] = ["all", "morning", "afternoon", "evening"]

export function ChoiceChip({
  active,
  onClick,
  children,
}: {
  active: boolean
  onClick: () => void
  children: string
}) {
  return (
    <button
      type="button"
      aria-pressed={active}
      onClick={onClick}
      className={`rounded-full border px-3 py-1.5 text-xs font-semibold focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${
        active ? "border-primary bg-primary-soft text-primary-dark" : "border-border bg-surface text-text-muted hover:border-primary-border"
      }`}
    >
      {children}
    </button>
  )
}

export function DateStrip({ value, onChange }: { value: Date; onChange: (day: Date) => void }) {
  const { t } = useTranslation()
  const today = startOfToday()
  const short = (index: number): string =>
    t(`recommendation.weekdayShort${index}`, {
      fallback: ["CN", "T2", "T3", "T4", "T5", "T6", "T7"][index] ?? "",
    })

  return (
    <div className="flex gap-2 overflow-x-auto pb-1" role="listbox" aria-label={t("recommendation.pickDate", { fallback: "Chọn ngày đi" })}>
      {Array.from({ length: 7 }, (_, offset) => {
        const day = addDays(today, offset)
        const active = isSameDay(day, value)
        const title =
          offset === 0
            ? t("recommendation.today", { fallback: "Hôm nay" })
            : offset === 1
              ? t("recommendation.tomorrow", { fallback: "Ngày mai" })
              : short(day.getDay())
        return (
          <button
            key={isoDate(day)}
            type="button"
            role="option"
            aria-selected={active}
            onClick={() => onChange(day)}
            className={`flex min-w-[4.5rem] shrink-0 flex-col items-center rounded-xl border px-2 py-2 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${
              active ? "border-primary bg-primary text-text-inverse" : "border-border bg-surface text-text hover:border-primary-border"
            }`}
          >
            <span className={`text-xs font-semibold ${active ? "text-text-inverse" : "text-text-muted"}`}>{title}</span>
            <span className="text-base font-bold tabular-nums">{day.getDate()}</span>
          </button>
        )
      })}
    </div>
  )
}

export function PeriodFilters({
  period,
  upcomingOnly,
  onPeriod,
  onUpcoming,
}: {
  period: Period
  upcomingOnly: boolean
  onPeriod: (period: Period) => void
  onUpcoming: (upcomingOnly: boolean) => void
}) {
  const { t } = useTranslation()
  const label = (value: Period): string => {
    if (value === "morning") return t("recommendation.periodMorning", { fallback: "Sáng" })
    if (value === "afternoon") return t("recommendation.periodAfternoon", { fallback: "Chiều" })
    if (value === "evening") return t("recommendation.periodEvening", { fallback: "Tối" })
    return t("recommendation.periodAll", { fallback: "Cả ngày" })
  }

  return (
    <div className="flex flex-wrap items-center gap-2">
      {PERIODS.map((value) => (
        <ChoiceChip key={value} active={period === value} onClick={() => onPeriod(value)}>
          {label(value)}
        </ChoiceChip>
      ))}
      <ChoiceChip active={upcomingOnly} onClick={() => onUpcoming(!upcomingOnly)}>
        {t("recommendation.upcomingOnly", { fallback: "Sắp tới" })}
      </ChoiceChip>
    </div>
  )
}

function waitText(waitMinutes: number | null, t: ReturnType<typeof useTranslation>["t"]): string | null {
  if (waitMinutes == null) return null
  if (waitMinutes < 0) return t("recommendation.passed", { fallback: "Đã qua" })
  if (waitMinutes === 0) return t("recommendation.departsNow", { fallback: "Đúng giờ" })
  return t("recommendation.inMinutes", { count: waitMinutes, fallback: "Còn {{count}} phút" })
}

export function TripTimeline({
  trips,
  onSelect,
}: {
  trips: TimelineTrip[]
  onSelect: (trip: TripFact) => void
}) {
  const { t } = useTranslation()
  const groups: { hour: string; items: TimelineTrip[] }[] = []
  for (const trip of trips) {
    const hour = `${trip.time.slice(0, 2)}:00`
    const last = groups[groups.length - 1]
    if (!last || last.hour !== hour) groups.push({ hour, items: [trip] })
    else last.items.push(trip)
  }

  return (
    <div className="max-h-96 overflow-y-auto pr-1">
      {groups.map((group) => (
        <section key={group.hour} className="mb-3">
          <h3 className="sticky top-0 z-10 m-0 bg-surface py-1 text-xs font-semibold text-text-muted">{group.hour}</h3>
          <ul className="m-0 flex list-none flex-col gap-2 p-0">
            {group.items.map((trip) => {
              const wait = waitText(trip.fact.waitMinutes, t)
              return (
                <li key={trip.id}>
                  <button
                    type="button"
                    onClick={() => onSelect(trip.fact)}
                    className={`flex w-full items-center gap-3 rounded-xl border px-3 py-2.5 text-left focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary ${
                      trip.next
                        ? "border-primary bg-primary-soft"
                        : trip.past
                          ? "border-border bg-surface-muted"
                          : "border-border bg-surface hover:border-primary-border"
                    }`}
                  >
                    <span className={`w-14 shrink-0 text-lg font-bold tabular-nums ${trip.past ? "text-text-muted" : "text-text"}`}>
                      {trip.time}
                    </span>
                    <span className="min-w-0 flex-1">
                      <span className="block truncate text-sm font-semibold text-text">{trip.title}</span>
                      <span className="block truncate text-xs text-text-muted">{trip.subtitle}</span>
                    </span>
                    {wait ? (
                      <span className={`shrink-0 text-xs font-semibold ${trip.next ? "text-primary-dark" : "text-text-muted"}`}>{wait}</span>
                    ) : null}
                    <RightOutlined className="shrink-0 text-text-muted" aria-hidden />
                  </button>
                </li>
              )
            })}
          </ul>
        </section>
      ))}
    </div>
  )
}

export function TripDetail({ trip }: { trip: TripFact }) {
  const { t } = useTranslation()
  const weekday = t(`recommendation.weekdayFull${trip.weekdayIndex}`, {
    fallback: ["Chủ nhật", "Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy"][trip.weekdayIndex] ?? "",
  })
  const wait = waitText(trip.waitMinutes, t)
  const metro = trip.mode === "metro"
  const modeLabel = metro
    ? t("recommendation.modeMetro", { fallback: "Metro" })
    : t("recommendation.modeBus", { fallback: "Buýt" })
  const dayKind = trip.dayType
    ? t(trip.dayType === "weekday" ? "recommendation.metroWeekday" : "recommendation.metroWeekend", {
        fallback: trip.dayType === "weekday" ? "Ngày thường" : "Cuối tuần",
      })
    : null

  return (
    <article className="overflow-hidden rounded-2xl border border-border bg-surface shadow-card">
      <header className={metro ? "bg-primary px-5 py-5 text-text-inverse" : "border-b-4 border-bus bg-warning-soft px-5 py-5 text-text"}>
        <div className="flex items-center justify-between gap-3">
          <span className={`inline-flex items-center gap-2 text-xs font-bold tracking-wide ${metro ? "text-text-inverse" : "text-warning"}`}>
            <span className={`h-2 w-2 rounded-full ${metro ? "bg-text-inverse" : "bg-bus"}`} aria-hidden />
            {modeLabel} {trip.lineCode}
          </span>
          {dayKind ? (
            <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${metro ? "bg-primary-dark text-text-inverse" : "bg-surface text-text"}`}>
              {dayKind}
            </span>
          ) : null}
        </div>
        <p className="m-0 mt-3 text-5xl font-bold tabular-nums leading-none">{trip.time}</p>
        <p className={`m-0 mt-2 text-sm ${metro ? "text-text-inverse" : "text-text-muted"}`}>
          {t("recommendation.serviceDate", {
            weekday,
            date: formatSlash(trip.dateIso),
            fallback: "{{weekday}}, {{date}}",
          })}
          {wait ? ` · ${wait}` : ""}
        </p>
        <p className={`m-0 mt-1 text-sm font-semibold ${metro ? "text-text-inverse" : "text-text"}`}>{trip.lineName}</p>
      </header>

      <div className="border-t border-dashed border-border px-5 py-4">
        <ol className="m-0 list-none p-0">
          <li className="relative pb-6 pl-7">
            <span className={`absolute left-0 top-1 h-3.5 w-3.5 rounded-full ${metro ? "bg-metro" : "bg-bus"}`} aria-hidden />
            <span className="absolute bottom-0 left-[6px] top-5 w-0.5 bg-primary-border" aria-hidden />
            <p className="m-0 text-xs font-semibold text-text-muted">{t("recommendation.boardAt", { fallback: "Lên xe tại" })}</p>
            <p className="m-0 mt-0.5 text-lg font-bold text-text">{trip.boardPlace}</p>
          </li>
          <li className="relative pl-7">
            <span className={`absolute left-0 top-1 h-3.5 w-3.5 rounded-full border-2 bg-surface ${metro ? "border-metro" : "border-bus"}`} aria-hidden />
            <p className="m-0 text-xs font-semibold text-text-muted">{t("recommendation.towards", { fallback: "Hướng đi" })}</p>
            <p className="m-0 mt-0.5 text-lg font-bold text-text">{trip.destination || "—"}</p>
          </li>
        </ol>
        <p className="m-0 mt-4 text-xs text-text-muted">
          {t("recommendation.lineRun", {
            from: trip.runFrom,
            to: trip.runTo,
            fallback: "Hành trình {{from}} → {{to}}",
          })}
        </p>
        {trip.mode === "bus" ? (
          <div className="mt-4">
            <EndsMap
              fromName={trip.boardPlace}
              toName={trip.destination}
              fromLatitude={trip.boardLatitude}
              fromLongitude={trip.boardLongitude}
              toLatitude={trip.destinationLatitude}
              toLongitude={trip.destinationLongitude}
              stops={trip.stops}
              mode="bus"
              compact
            />
          </div>
        ) : null}
      </div>

      {trip.extras.length > 0 ? (
        <dl className="m-0 grid grid-cols-2 gap-px border-t border-border bg-border">
          {trip.extras.map((item) => (
            <div key={item.label} className="bg-surface px-4 py-3">
              <dt className="text-xs text-text-muted">{item.label}</dt>
              <dd className="m-0 mt-0.5 text-sm font-bold text-text">{item.value}</dd>
            </div>
          ))}
        </dl>
      ) : null}

      <footer className="border-t border-border bg-surface-muted px-5 py-3">
        <p className="m-0 text-xs leading-relaxed text-text-muted">{trip.note}</p>
        {trip.sourceUrl ? (
          <a className="mt-2 inline-flex text-sm font-semibold text-primary-dark" href={trip.sourceUrl} target="_blank" rel="noreferrer">
            {t("recommendation.source", { fallback: "Xem thông báo gốc" })}
          </a>
        ) : null}
      </footer>
    </article>
  )
}

export function TripSheet({ trip, onClose }: { trip: TripFact | null; onClose: () => void }) {
  const { t } = useTranslation()
  return (
    <Drawer
      title={t("recommendation.tripDetail", { fallback: "Chi tiết chuyến" })}
      open={trip != null}
      onClose={onClose}
      destroyOnHidden
      size="min(440px, 100vw)"
      zIndex={1200}
    >
      {trip ? <TripDetail trip={trip} /> : null}
    </Drawer>
  )
}
