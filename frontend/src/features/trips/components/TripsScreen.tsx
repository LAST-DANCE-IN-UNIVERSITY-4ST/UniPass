"use client"

import { CompassOutlined } from "@ant-design/icons"
import { Tabs } from "antd"
import { useRouter, useSearchParams } from "next/navigation"
import { PageHero } from "../../../components/layout/PageHero"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { RideHistoryList } from "../../ride/components/RideHistoryList"
import { TripSearch } from "./TripSearch"
import { TripSuggestionNotice } from "./TripSuggestionNotice"

export type TripsTab = "search" | "history" | "suggest"

/** `?tab=` of the trips screen; anything else opens the search. */
export function tripsTabOf(value: string | null): TripsTab {
  return value === "history" || value === "suggest" ? value : "search"
}

/** Search for a trip, the rides already taken, and trip suggestions (UNI-80 Q2, Q3, Q8, Q9). */
export function TripsScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const params = useSearchParams()
  const active = tripsTabOf(params.get("tab"))

  return (
    <div className="flex flex-col gap-4">
      <PageHero
        compact
        title={t("trips.title", { fallback: "Chuyến đi" })}
        subtitle={t("trips.subtitle", { fallback: "Tìm giờ chạy và tuyến, xem lại các chuyến đã đi." })}
        icon={CompassOutlined}
      />
      <Tabs
        activeKey={active}
        onChange={(key) => router.replace(`/trips?tab=${tripsTabOf(key)}`)}
        items={[
          { key: "search", label: t("trips.tabSearch", { fallback: "Tìm chuyến" }), children: <TripSearch /> },
          { key: "history", label: t("trips.tabHistory", { fallback: "Đã đi" }), children: <RideHistoryList /> },
          { key: "suggest", label: t("trips.tabSuggest", { fallback: "Gợi ý" }), children: <TripSuggestionNotice /> },
        ]}
      />
    </div>
  )
}
