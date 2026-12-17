"use client"

import { useEffect, useRef } from "react"
import "leaflet/dist/leaflet.css"
import type * as Leaflet from "leaflet"
import { MapFullscreenFrame } from "../../gate/components/MapFullscreenFrame"
import { boundsOf, drawablePoints } from "../../gate/lib/mapGeometry"
import { TILE_ATTRIBUTION, TILE_URL, cssColor, escapeHtml, pinIcon, type LeafletModule } from "../lib/mapPins"
import type { Journey, JourneyEndpoint } from "../types"

type JourneyMapProps = {
  journey: Journey
  origin: JourneyEndpoint
  destination: JourneyEndpoint
  ariaLabel: string
  walkLabel: string
  className?: string
}

function journeyKey(journey: Journey): string {
  return journey.legs
    .map((leg) => `${leg.mode}|${leg.routeCode ?? ""}|${leg.fromLatitude}|${leg.fromLongitude}|${leg.toLatitude}|${leg.toLongitude}|${leg.stops.length}`)
    .join(";")
}

/**
 * Draws a journey: rides as solid lines through every stop they pass (bus in the info colour, metro in the metro colour), a
 * dot on each stop, walks as dashed lines labelled as estimates, and the pins A and B at the two ends. UNI-91 SPECS 1.20.
 */
export function JourneyMap({ journey, origin, destination, ariaLabel, walkLabel, className }: JourneyMapProps) {
  const holder = useRef<HTMLDivElement | null>(null)
  const mapApi = useRef<{ invalidateSize: () => void } | null>(null)
  const geometry = journeyKey(journey)
  const labels = useRef({ walkLabel })
  // Keep the latest label for the map effect below without rebuilding the map when only the language changes.
  useEffect(() => {
    labels.current = { walkLabel }
  })

  useEffect(() => {
    const element = holder.current
    if (!element) return
    const points = journey.legs.flatMap((leg) => [
      { latitude: leg.fromLatitude, longitude: leg.fromLongitude },
      { latitude: leg.toLatitude, longitude: leg.toLongitude },
      ...leg.stops,
    ])
    const bounds = boundsOf(drawablePoints(points))
    if (!bounds) return

    let disposed = false
    let cleanup: (() => void) | undefined
    void import("leaflet").then((leaflet) => {
      if (disposed || !holder.current) return
      const L = (leaflet.default ?? leaflet) as LeafletModule
      const busColor = cssColor("--color-info", "currentColor")
      const metroColor = cssColor("--color-metro", "currentColor")
      const walkColor = cssColor("--color-text-muted", "currentColor")
      const surface = cssColor("--color-surface", "white")

      const map: Leaflet.Map = L.map(holder.current, { scrollWheelZoom: false, zoomControl: true })
      L.tileLayer(TILE_URL, { subdomains: "abc", maxZoom: 20, attribution: TILE_ATTRIBUTION }).addTo(map)

      journey.legs.forEach((leg) => {
        if (leg.mode === "WALK") {
          L.polyline(
            [
              [leg.fromLatitude, leg.fromLongitude],
              [leg.toLatitude, leg.toLongitude],
            ],
            { color: walkColor, weight: 4, opacity: 0.9, dashArray: "6 8" },
          )
            .bindTooltip(escapeHtml(labels.current.walkLabel))
            .addTo(map)
          return
        }
        const color = leg.mode === "METRO" ? metroColor : busColor
        const path: [number, number][] =
          leg.stops.length >= 2
            ? leg.stops.map((s) => [s.latitude, s.longitude] as [number, number])
            : [
                [leg.fromLatitude, leg.fromLongitude],
                [leg.toLatitude, leg.toLongitude],
              ]
        L.polyline(path, { color: surface, weight: 9, opacity: 1, lineJoin: "round", lineCap: "round" }).addTo(map)
        L.polyline(path, { color, weight: 5, opacity: 1, lineJoin: "round", lineCap: "round" })
          .bindTooltip(escapeHtml(leg.routeCode ?? ""))
          .addTo(map)
        leg.stops.forEach((stop, index) => {
          const end = index === 0 || index === leg.stops.length - 1
          L.circleMarker([stop.latitude, stop.longitude], {
            radius: end ? 7 : 4,
            color,
            weight: 3,
            fillColor: surface,
            fillOpacity: 1,
          })
            .bindTooltip(escapeHtml(stop.name))
            .addTo(map)
        })
      })

      L.marker([origin.latitude, origin.longitude], { icon: pinIcon(L, "A", cssColor("--color-primary", "currentColor"), surface), keyboard: false })
        .bindTooltip(escapeHtml(origin.label), { direction: "top", offset: [0, -18] })
        .addTo(map)
      L.marker([destination.latitude, destination.longitude], { icon: pinIcon(L, "B", cssColor("--color-warning", "currentColor"), surface), keyboard: false })
        .bindTooltip(escapeHtml(destination.label), { direction: "top", offset: [0, -18] })
        .addTo(map)

      map.fitBounds(bounds, { padding: [32, 32], maxZoom: 16 })
      mapApi.current = map
      const refreshSize = window.setTimeout(() => map.invalidateSize(), 250)
      cleanup = () => {
        window.clearTimeout(refreshSize)
        mapApi.current = null
        map.remove()
      }
    })

    return () => {
      disposed = true
      cleanup?.()
    }
    // geometry, not the objects, so a re-render with the same journey keeps the map.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [geometry, origin.latitude, origin.longitude, destination.latitude, destination.longitude])

  return (
    <MapFullscreenFrame
      holderRef={holder}
      ariaLabel={ariaLabel}
      onLayout={() => mapApi.current?.invalidateSize()}
      className={className ?? "h-56 w-full"}
    />
  )
}
