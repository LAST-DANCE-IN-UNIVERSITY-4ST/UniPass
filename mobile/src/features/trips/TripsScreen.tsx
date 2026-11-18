import { useLocalSearchParams } from "expo-router"
import { useState } from "react"
import { Screen, Segmented, TextField } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { RideHistory } from "./RideHistory"
import { Routes } from "./Routes"
import { Schedule } from "./Schedule"
import { SuggestNotice } from "./SuggestNotice"

type Tab = "search" | "history" | "suggest"
type View = "schedule" | "routes"

/** Search for a trip, the rides already taken, and trip suggestions (UNI-80 Q2, Q3, Q8, Q9). One search box and one mode switch drive both views. */
export function TripsScreen() {
  const { t } = useTranslation()
  const params = useLocalSearchParams<{ tab?: string }>()
  const [tab, setTab] = useState<Tab>(params.tab === "history" || params.tab === "suggest" ? params.tab : "search")
  const [view, setView] = useState<View>("schedule")
  const [mode, setMode] = useState<"bus" | "metro">("bus")
  const [query, setQuery] = useState("")
  return (
    <Screen title={t("trips.title", { fallback: "Chuyến đi" })} subtitle={t("trips.subtitle", { fallback: "Tìm giờ chạy và tuyến, xem lại các chuyến đã đi." })} icon="compass">
      <Segmented<Tab>
        value={tab}
        onChange={setTab}
        options={[
          { value: "search", label: t("trips.tabSearch", { fallback: "Tìm chuyến" }) },
          { value: "history", label: t("trips.tabHistory", { fallback: "Đã đi" }) },
          { value: "suggest", label: t("trips.tabSuggest", { fallback: "Gợi ý" }) },
        ]}
      />
      {tab === "search" ? (
        <>
          <TextField label={t("trips.searchPlaceholder", { fallback: "Tìm tuyến, ga hoặc bến" })} value={query} onChangeText={setQuery} autoCapitalize="none" />
          <Segmented<"bus" | "metro">
            value={mode}
            onChange={setMode}
            options={[
              { value: "bus", label: t("trips.modeBus", { fallback: "Xe buýt" }) },
              { value: "metro", label: t("trips.modeMetro", { fallback: "Metro" }) },
            ]}
          />
          <Segmented<View>
            value={view}
            onChange={setView}
            options={[
              { value: "schedule", label: t("trips.viewSchedule", { fallback: "Giờ chạy" }) },
              { value: "routes", label: t("trips.viewRoutes", { fallback: "Tuyến & bản đồ" }) },
            ]}
          />
          {view === "schedule" ? <Schedule mode={mode} query={query} /> : <Routes mode={mode} query={query} />}
        </>
      ) : null}
      {tab === "history" ? <RideHistory /> : null}
      {tab === "suggest" ? <SuggestNotice /> : null}
    </Screen>
  )
}
