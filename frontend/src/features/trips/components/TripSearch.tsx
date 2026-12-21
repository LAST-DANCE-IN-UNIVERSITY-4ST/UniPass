"use client"

import { useState } from "react"
import { SearchOutlined } from "@ant-design/icons"
import { Input, Segmented } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { RouteExplorer } from "../../tickets/components/RouteExplorer"
import { PublishedTimetable } from "../../timetable/components/PublishedTimetable"

type SearchView = "schedule" | "routes"
type SearchMode = "bus" | "metro"

/**
 * One search box and one bus/metro switch drive both views: departure times, and the route list with its map
 * (UNI-80 Q9). Times are published clocks, not a fare.
 */
export function TripSearch({ active }: { active: boolean }) {
  const { t } = useTranslation()
  const [view, setView] = useState<SearchView>("schedule")
  const [mode, setMode] = useState<SearchMode>("bus")
  const [query, setQuery] = useState("")

  // Remember the search controls without loading the timetable behind the history list.
  if (!active) return null

  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-col gap-3 rounded-2xl border border-border bg-surface p-4 shadow-card">
        <Input
          allowClear
          size="large"
          prefix={<SearchOutlined className="text-text-muted" aria-hidden />}
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder={t("trips.searchPlaceholder", { fallback: "Tìm tuyến, ga hoặc bến" })}
          aria-label={t("trips.searchPlaceholder", { fallback: "Tìm tuyến, ga hoặc bến" })}
        />
        <div className="flex flex-wrap items-center justify-between gap-3">
          <Segmented<SearchMode>
            value={mode}
            onChange={setMode}
            options={[
              { value: "bus", label: t("trips.modeBus", { fallback: "Xe buýt" }) },
              { value: "metro", label: t("trips.modeMetro", { fallback: "Metro" }) },
            ]}
          />
          <Segmented<SearchView>
            value={view}
            onChange={setView}
            options={[
              { value: "schedule", label: t("trips.viewSchedule", { fallback: "Giờ chạy" }) },
              { value: "routes", label: t("trips.viewRoutes", { fallback: "Tuyến & bản đồ" }) },
            ]}
          />
        </div>
      </div>
      {view === "schedule" ? (
        <PublishedTimetable showHero={false} embedded={{ mode, query }} />
      ) : (
        <RouteExplorer embedded={{ mode, query }} />
      )}
    </div>
  )
}
