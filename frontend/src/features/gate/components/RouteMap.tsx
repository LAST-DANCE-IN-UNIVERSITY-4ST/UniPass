"use client"

import { useEffect, useRef } from "react"
import "leaflet/dist/leaflet.css"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { boundsOf, drawablePoints } from "../lib/mapGeometry"

/** One place on the map. `kind` decides the marker: terminals of a route, or the boarding and alighting stop of a ride. */
export type RouteMapStop = {
  id: string | number
  code: string
  name: string
  latitude: number
  longitude: number
  kind?: "stop" | "terminal" | "board" | "alight"
  /** One line under the name in the popup, for example the distance from the start of the route. */
  detail?: string
}

export type RouteMapProps = {
  stops: readonly RouteMapStop[]
  mode: "bus" | "metro"
  /** Join the stops in order with a line (a route). Off for the two points of one ride. */
  drawLine?: boolean
  ariaLabel: string
}

const TILE_URL = "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
/** Shown on the map and required by OpenStreetMap for its tiles and data (ODbL). */
const TILE_ATTRIBUTION = '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noreferrer">OpenStreetMap</a> contributors'
/** Above this many stops only the terminals and the ride's own stops carry a permanent label. */
const MAX_LABELLED_STOPS = 14

function cssColor(name: string, fallback: string): string {
  const value = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
  return value || fallback
}

function escapeHtml(text: string): string {
  return text.replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`)
}

/**
 * A real map (OpenStreetMap tiles, Leaflet) of the stops of a route or the two stops of a ride, at the coordinates stored
 * for each stop (UNI-79 Q15, Q16, Q20). Leaflet is loaded in the browser only. It never changes any stop: it only draws.
 */
export function RouteMap({ stops, mode, drawLine = true, ariaLabel }: RouteMapProps) {
  const { t } = useTranslation()
  const holder = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    const element = holder.current
    if (!element) return
    const usable = drawablePoints(stops)
    const bounds = boundsOf(usable)
    if (!bounds) return

    let disposed = false
    let cleanup: (() => void) | undefined

    void import("leaflet").then((leaflet) => {
      if (disposed || !holder.current) return
      const L = leaflet.default ?? leaflet
      const lineColor = cssColor(mode === "bus" ? "--color-bus" : "--color-metro", "currentColor")
      const surface = cssColor("--color-surface", "white")
      const boardColor = cssColor("--color-info", lineColor)
      const alightColor = cssColor("--color-danger", lineColor)

      const map = L.map(holder.current, { scrollWheelZoom: false, zoomControl: true })
      L.tileLayer(TILE_URL, { maxZoom: 19, attribution: TILE_ATTRIBUTION }).addTo(map)

      if (drawLine && usable.length > 1) {
        L.polyline(
          usable.map((s) => [s.latitude, s.longitude] as [number, number]),
          { color: lineColor, weight: 5, opacity: 0.9, lineJoin: "round", lineCap: "round" },
        ).addTo(map)
      }

      const labelAll = usable.length <= MAX_LABELLED_STOPS
      usable.forEach((s, index) => {
        const special = s.kind === "terminal" || s.kind === "board" || s.kind === "alight"
        const ring = s.kind === "board" ? boardColor : s.kind === "alight" ? alightColor : lineColor
        const size = special ? 20 : 14
        const fill = s.kind === "terminal" || special ? ring : surface
        const icon = L.divIcon({
          className: "",
          iconSize: [size, size],
          iconAnchor: [size / 2, size / 2],
          html: `<span style="display:block;width:${size}px;height:${size}px;border-radius:9999px;background:${fill};border:3px solid ${ring};box-shadow:0 0 0 2px ${surface}"></span>`,
        })
        const marker = L.marker([s.latitude, s.longitude], { icon, title: s.name, keyboard: true }).addTo(map)
        const role =
          s.kind === "board"
            ? t("gate.mapBoard", { fallback: "Điểm lên" })
            : s.kind === "alight"
              ? t("gate.mapAlight", { fallback: "Điểm xuống" })
              : s.kind === "terminal"
                ? t("gate.diagramTerminal", { fallback: "Cuối tuyến" })
                : ""
        marker.bindPopup(
          `<strong>${escapeHtml(s.name)}</strong><br/><span>${escapeHtml(s.code)}</span>` +
            (role ? `<br/><em>${escapeHtml(role)}</em>` : "") +
            (s.detail ? `<br/><small>${escapeHtml(s.detail)}</small>` : ""),
        )
        if (labelAll || special) {
          marker.bindTooltip(escapeHtml(s.name), {
            permanent: true,
            direction: index % 2 === 0 ? "top" : "bottom",
            offset: [0, index % 2 === 0 ? -size / 2 : size / 2],
          })
        }
      })

      map.fitBounds(bounds, { padding: [36, 36], maxZoom: 16 })
      cleanup = () => map.remove()
    })

    return () => {
      disposed = true
      cleanup?.()
    }
  }, [stops, mode, drawLine, t])

  const hasPoints = drawablePoints(stops).length > 0
  if (!hasPoints) {
    return (
      <p className="m-0 rounded-xl border border-border bg-surface-muted p-4 text-sm text-text-muted">
        {t("gate.mapNoCoordinates", { fallback: "Chưa có toạ độ để vẽ bản đồ." })}
      </p>
    )
  }

  return (
    <div
      ref={holder}
      role="img"
      aria-label={ariaLabel}
      className="h-[320px] w-full overflow-hidden rounded-xl border border-border sm:h-[420px]"
      style={{ isolation: "isolate" }}
    />
  )
}
