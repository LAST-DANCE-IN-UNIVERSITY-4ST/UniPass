"use client"

import { useEffect, useState } from "react"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchRouteStopSequence, listRoutes } from "../../../services/networkCatalogService"
import type { RouteStopSequenceDto } from "../../../types/routeDiagram"
import { RouteMap, type RouteMapStop } from "../../gate/components/RouteMap"

let routesRequest: ReturnType<typeof listRoutes> | null = null

function loadRoutes() {
  routesRequest ??= listRoutes()
  return routesRequest
}

/** Map of one catalog line, shown beside the departure board when that line exists in the network. */
export function CatalogLineMap({ catalogRouteCode }: { catalogRouteCode: string | null }) {
  const { t } = useTranslation()
  const [sequence, setSequence] = useState<RouteStopSequenceDto | null>(null)

  useEffect(() => {
    if (!catalogRouteCode) {
      setSequence(null)
      return
    }
    let cancelled = false
    setSequence(null)
    loadRoutes()
      .then(async (routes) => {
        const match = routes.find((route) => route.routeCode.toUpperCase() === catalogRouteCode.toUpperCase())
        if (!match) return null
        return fetchRouteStopSequence(match.routeId)
      })
      .then((data) => {
        if (!cancelled) setSequence(data)
      })
      .catch(() => {
        if (!cancelled) setSequence(null)
      })
    return () => {
      cancelled = true
    }
  }, [catalogRouteCode])

  if (!sequence || sequence.stops.length === 0) return null

  const metro = sequence.routeCode.toUpperCase().startsWith("METRO")
  const first = sequence.stops[0]
  const last = sequence.stops[sequence.stops.length - 1]
  const stops: RouteMapStop[] = sequence.stops.map((stop) => ({
    id: stop.stopId,
    code: stop.stopCode,
    name: stop.stopName,
    latitude: stop.latitude,
    longitude: stop.longitude,
    kind: stop.terminal ? "terminal" : "stop",
  }))

  return (
    <aside className="overflow-hidden rounded-2xl border border-border bg-surface shadow-card xl:sticky xl:top-4 xl:self-start">
      <div className="border-b border-border px-4 py-3">
        <h3 className="m-0 text-sm font-bold text-text">{t("recommendation.lineMapTitle", { fallback: "Lộ trình trên bản đồ" })}</h3>
        <p className="m-0 mt-1 text-xs text-text-muted">
          {first?.stopName} → {last?.stopName}
          {" · "}
          {t("recommendation.lineMapStops", { count: sequence.stops.length, fallback: "{{count}} điểm dừng" })}
        </p>
      </div>
      <div className="p-3">
        <RouteMap
          stops={stops}
          mode={metro ? "metro" : "bus"}
          ariaLabel={t("recommendation.lineMapTitle", { fallback: "Lộ trình trên bản đồ" })}
        />
      </div>
    </aside>
  )
}
