"use client"

import { useEffect, useState } from "react"
import { Input } from "antd"
import { ClockCircleOutlined, SearchOutlined } from "@ant-design/icons"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { dayTypeOf, formatSlash, isoDate, startOfToday, type Period } from "../lib/schedule"
import { BusBoard } from "./BusBoard"
import { MetroBoard } from "./MetroBoard"
import { DateStrip, PeriodFilters } from "./ScheduleParts"

function nowMinutes(): number {
  const now = new Date()
  return now.getHours() * 60 + now.getMinutes()
}

/** Shared search state when the finder sits inside the trips screen (UNI-80 Q9): its own mode switch and search box are hidden. */
export interface EmbeddedSearch {
  mode: "bus" | "metro"
  query: string
}

/** Bus and metro departure finder. Times are published clocks, not a fare. */
export function PublishedTimetable({ showHero = true, embedded }: { showHero?: boolean; embedded?: EmbeddedSearch }) {
  const { t } = useTranslation()
  const [ownMode, setMode] = useState<"bus" | "metro">("bus")
  const [ownQuery, setQuery] = useState("")
  const mode = embedded?.mode ?? ownMode
  const query = embedded?.query ?? ownQuery
  const [day, setDay] = useState(startOfToday)
  const [period, setPeriod] = useState<Period>("all")
  const [upcomingOnly, setUpcomingOnly] = useState(true)
  const [clock, setClock] = useState(nowMinutes)

  useEffect(() => {
    const timer = window.setInterval(() => setClock(nowMinutes()), 30_000)
    return () => window.clearInterval(timer)
  }, [])

  const dayKind = dayTypeOf(day)

  return (
    <div className="flex flex-col gap-4">
      {showHero ? (
        <PageHero
          title={t("recommendation.title", { fallback: "Gợi ý chuyến đi" })}
          subtitle={t("recommendation.subtitle", {
            fallback: "Chọn ngày, tuyến và chiều để xem giờ buýt Transerco hoặc tàu metro. Bấm một chuyến để xem chi tiết.",
          })}
          icon={ClockCircleOutlined}
        />
      ) : null}

      <section className="overflow-hidden rounded-2xl border border-border bg-surface shadow-card">
        <div className="flex flex-col gap-4 border-b border-border bg-surface-muted px-4 py-4 sm:px-5">
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div>
              {embedded ? null : (
                <h2 className="m-0 text-base font-bold text-text sm:text-lg">
                  {t("ticket.timetableTab", { fallback: "Tìm chuyến" })}
                </h2>
              )}
              <p className="m-0 mt-1 text-sm text-text-muted">
                {t("recommendation.serviceDate", {
                  weekday: t(`recommendation.weekdayFull${day.getDay()}`, {
                    fallback: ["Chủ nhật", "Thứ hai", "Thứ ba", "Thứ tư", "Thứ năm", "Thứ sáu", "Thứ bảy"][day.getDay()] ?? "",
                  }),
                  date: formatSlash(isoDate(day)),
                  fallback: "{{weekday}}, {{date}}",
                })}
                {mode === "metro"
                  ? ` · ${t(dayKind === "weekday" ? "recommendation.metroWeekday" : "recommendation.metroWeekend", {
                      fallback: dayKind === "weekday" ? "Ngày thường" : "Cuối tuần",
                    })}`
                  : ""}
              </p>
            </div>
            {embedded ? null : (
            <div className="inline-flex rounded-full bg-surface p-1" role="tablist">
              {(["bus", "metro"] as const).map((value) => {
                const active = mode === value
                return (
                  <button
                    key={value}
                    type="button"
                    role="tab"
                    aria-selected={active}
                    onClick={() => setMode(value)}
                    className={`inline-flex items-center gap-2 rounded-full px-4 py-1.5 text-sm font-semibold ${
                      active ? "bg-primary-soft text-primary-dark" : "text-text-muted"
                    }`}
                  >
                    <span className={`h-2 w-2 rounded-full ${value === "metro" ? "bg-metro" : "bg-bus"}`} aria-hidden />
                    {t(value === "bus" ? "recommendation.modeBus" : "recommendation.modeMetro", {
                      fallback: value === "bus" ? "Buýt" : "Metro",
                    })}
                  </button>
                )
              })}
            </div>
            )}
          </div>

          <DateStrip value={day} onChange={setDay} />
          <PeriodFilters period={period} upcomingOnly={upcomingOnly} onPeriod={setPeriod} onUpcoming={setUpcomingOnly} />
          {embedded ? null : (
            <Input
              allowClear
              prefix={<SearchOutlined className="text-text-muted" />}
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder={t("recommendation.searchPlaceholder", { fallback: "Tìm tuyến, ga hoặc bến" })}
              aria-label={t("recommendation.searchPlaceholder", { fallback: "Tìm tuyến, ga hoặc bến" })}
              className="max-w-md"
            />
          )}
        </div>

        {mode === "bus" ? (
          <BusBoard day={day} period={period} upcomingOnly={upcomingOnly} query={query} nowMinutes={clock} />
        ) : (
          <MetroBoard day={day} period={period} upcomingOnly={upcomingOnly} query={query} nowMinutes={clock} />
        )}
      </section>
    </div>
  )
}
