import { useLocalSearchParams, useRouter } from "expo-router"
import { useState } from "react"
import { Screen, Segmented, TextField } from "../../components/ui"
import { useTranslation } from "../../lib/i18n/i18nContext"
import { RideHistory } from "./RideHistory"
import { Routes } from "./Routes"
import { Schedule } from "./Schedule"

type View = "schedule" | "routes"

export function TripsScreen() {
  const { t } = useTranslation()
  const router = useRouter()
  const tab = useLocalSearchParams<{ tab?: string }>().tab === "search" ? "search" : "history"
  const [view, setView] = useState<View>("schedule")
  const [mode, setMode] = useState<"bus" | "metro">("bus")
  const [query, setQuery] = useState("")

  return (
    <Screen
      title={t("trips.title", { fallback: "Lịch sử chuyến đi" })}
      subtitle={t("trips.subtitle", { fallback: "Xem lại các chuyến đã đi hoặc tra cứu giờ chạy và bản đồ tuyến." })}
      icon="history"
    >
      <Segmented<"history" | "search">
        value={tab}
        onChange={(nextTab) => router.setParams({ tab: nextTab })}
        options={[
          { value: "history", label: t("trips.tabHistory", { fallback: "Đã đi" }) },
          { value: "search", label: t("trips.tabSearch", { fallback: "Tìm chuyến" }) },
        ]}
      />
      <RideHistory active={tab === "history"} />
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
    </Screen>
  )
}
