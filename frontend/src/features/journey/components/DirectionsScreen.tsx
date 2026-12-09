"use client"

import { NodeIndexOutlined } from "@ant-design/icons"
import { useEffect, useState } from "react"
import { PageHero } from "../../../components/layout/PageHero"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { chooseJourney, recommendJourneys } from "../../../services/journeyService"
import { listStops } from "../../../services/networkCatalogService"
import type { StopDto } from "../../../types/network"
import { labelledPointOf, toRequestPoint } from "../lib/points"
import type { JourneyPriority, JourneyRecommendResponse, PointValue } from "../types"
import { DirectionsDetailView } from "./DirectionsDetailView"
import { DirectionsResultsView } from "./DirectionsResultsView"
import { DirectionsSearchView } from "./DirectionsSearchView"

type View = "search" | "results" | "detail"

/**
 * "Tìm đường": choose a start and an end on a map, see the journeys found, and open one for its route and steps. Three views in
 * one page, each with its own back button. The server prices and ranks the journeys; only a short list of recent points stays in
 * the browser, and never the device position. UNI-91 SPECS 1.20, 1.21.
 */
export function DirectionsScreen() {
  const { t } = useTranslation()
  const [stops, setStops] = useState<StopDto[]>([])
  const [origin, setOrigin] = useState<PointValue | null>(null)
  const [destination, setDestination] = useState<PointValue | null>(null)
  const [priority, setPriority] = useState<JourneyPriority>("BALANCED")
  const [view, setView] = useState<View>("search")
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [result, setResult] = useState<JourneyRecommendResponse | null>(null)
  const [selectedRank, setSelectedRank] = useState<number | null>(null)

  useEffect(() => {
    let cancelled = false
    listStops()
      .then((list) => {
        if (!cancelled) setStops(list)
      })
      .catch(() => {
        if (!cancelled) setError(t("journey.stopsLoadError", { fallback: "Không tải được danh sách trạm." }))
      })
    return () => {
      cancelled = true
    }
    // The stop list loads once; t only changes the error text.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  async function search(from: PointValue | null, to: PointValue | null) {
    if (!from || !to) return
    setLoading(true)
    setError(null)
    try {
      const found = await recommendJourneys({ origin: toRequestPoint(from), destination: toRequestPoint(to), priority })
      // The server only knows a coordinate, so it names that end by its numbers; show the name the passenger chose instead.
      const fromLabel = labelledPointOf(from, stops)?.label ?? found.origin.label
      const toLabel = labelledPointOf(to, stops)?.label ?? found.destination.label
      setResult({
        ...found,
        origin: { ...found.origin, label: fromLabel },
        destination: { ...found.destination, label: toLabel },
      })
      setView("results")
    } catch (e) {
      setResult(null)
      setError(
        e instanceof ApiError && e.status === 400
          ? t("journey.sameOrInvalid", { fallback: "Điểm đi và điểm đến phải là hai điểm khác nhau." })
          : t("journey.searchError", { fallback: "Không tìm được hành trình. Vui lòng thử lại." }),
      )
      setView("search")
    } finally {
      setLoading(false)
    }
  }

  function swap() {
    const nextOrigin = destination
    const nextDestination = origin
    setOrigin(nextOrigin)
    setDestination(nextDestination)
    if (view === "results") void search(nextOrigin, nextDestination)
  }

  const selected = result?.journeys.find((journey) => journey.rank === selectedRank) ?? null

  if (view === "detail" && result && selected) {
    return (
      <DirectionsDetailView
        journey={selected}
        origin={result.origin}
        destination={result.destination}
        onBack={() => setView("results")}
      />
    )
  }

  if (view === "results" && result) {
    return (
      <DirectionsResultsView
        result={result}
        loading={loading}
        onBack={() => setView("search")}
        onSwap={swap}
        onSelect={(rank) => {
          // The click is what the dataset learns from; a failed save never blocks the passenger (SPECS 1.49).
          if (result.queryId && result.resultToken) {
            chooseJourney(result.queryId, result.resultToken, rank).catch(() => undefined)
          }
          setSelectedRank(rank)
          setView("detail")
        }}
      />
    )
  }

  return (
    <div className="flex min-h-[calc(100dvh-9.25rem)] flex-col gap-3 sm:min-h-[calc(100dvh-11.25rem)] md:min-h-[calc(100dvh-14rem)]">
      <PageHero
        compact
        hideBreadcrumb
        title={t("journey.title", { fallback: "Tìm đường" })}
        icon={NodeIndexOutlined}
      />
      <DirectionsSearchView
        stops={stops}
        origin={origin}
        destination={destination}
        priority={priority}
        loading={loading}
        error={error}
        onOrigin={setOrigin}
        onDestination={setDestination}
        onPriority={setPriority}
        onSwap={swap}
        onSearch={() => void search(origin, destination)}
      />
    </div>
  )
}
