"use client"

import { useEffect, useRef } from "react"
import "leaflet/dist/leaflet.css"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { boundsOf, drawablePoints } from "../lib/mapGeometry"
import { MapFullscreenFrame } from "./MapFullscreenFrame"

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
  /** Height of the map frame. The trip drawer uses a shorter frame than the route board. */
  frameClassName?: string
  /** Wheel zoom. Off on a long page so the page still scrolls; on inside a trip dialog. */
  wheelZoom?: boolean
  ariaLabel: string
  /** Estimated vehicle position (UNI-89 Q9). The icon moves without the map being rebuilt. */
  vehicle?: { latitude: number; longitude: number } | null
}

// The part of a Leaflet marker the vehicle icon needs; avoids importing Leaflet types into the render path.
type VehicleMarker = { setLatLng: (latlng: [number, number]) => unknown }

function stopsKey(stops: readonly RouteMapStop[]): string {
  return stops
    .map((stop) => `${stop.id}|${stop.latitude}|${stop.longitude}|${stop.kind ?? ""}|${stop.name}|${stop.code}`)
    .join(";")
}

// tile.openstreetmap.org refuses the connection from this network, and CARTO paints "API KEY REQUIRED"
// without a key. OpenStreetMap France serves the same OSM data, with Vietnamese names, and needs no key.
const TILE_URL = "https://{s}.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png"
const TILE_ATTRIBUTION =
  '&copy; <a href="https://www.openstreetmap.fr/" target="_blank" rel="noreferrer">OpenStreetMap France</a> | &copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noreferrer">OpenStreetMap</a> contributors'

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
export function RouteMap({ stops, mode, drawLine = true, frameClassName, wheelZoom = false, ariaLabel, vehicle = null }: RouteMapProps) {
  const { t } = useTranslation()
  const holder = useRef<HTMLDivElement | null>(null)
  const labels = useRef(t)
  // The latest translator for the map effect below, kept in an effect so no ref is written while rendering.
  useEffect(() => {
    labels.current = t
  })
  const geometry = stopsKey(stops)
  const vehicleMarker = useRef<VehicleMarker | null>(null)
  const mapApi = useRef<{ invalidateSize: () => void } | null>(null)
  const vehicleNow = useRef(vehicle)
  // Keep the latest vehicle for the map effect below, which must not rebuild the map on every move.
  useEffect(() => {
    vehicleNow.current = vehicle
  })
  const hasVehicle = vehicle != null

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
      const translate = labels.current
      // Amber bus markers disappear on the light street map. Bus uses the info blue; metro stays green.
      const lineColor = cssColor(mode === "bus" ? "--color-info" : "--color-metro", "currentColor")
      const surface = cssColor("--color-surface", "white")
      const boardColor = cssColor("--color-info", lineColor)
      const alightColor = cssColor("--color-danger", lineColor)

      const map = L.map(holder.current, { scrollWheelZoom: wheelZoom, zoomControl: true })
      L.tileLayer(TILE_URL, { subdomains: "abc", maxZoom: 20, attribution: TILE_ATTRIBUTION }).addTo(map)

      if (drawLine && usable.length > 1) {
        const latlngs = usable.map((s) => [s.latitude, s.longitude] as [number, number])
        L.polyline(latlngs, { color: surface, weight: 10, opacity: 1, lineJoin: "round", lineCap: "round" }).addTo(map)
        L.polyline(latlngs, { color: lineColor, weight: 5, opacity: 1, lineJoin: "round", lineCap: "round" }).addTo(map)
      }

      usable.forEach((s) => {
        const special = s.kind === "terminal" || s.kind === "board" || s.kind === "alight"
        const ring = s.kind === "board" ? boardColor : s.kind === "alight" ? alightColor : lineColor
        const size = special ? 20 : 14
        const fill = s.kind === "terminal" || special ? ring : surface
        const icon = L.divIcon({
          className: "",
          iconSize: [size, size],
          iconAnchor: [size / 2, size / 2],
          html: `<span style="display:block;box-sizing:border-box;width:${size}px;height:${size}px;border-radius:9999px;background:${fill};border:3px solid ${surface};box-shadow:0 0 0 3px ${ring}"></span>`,
        })
        const marker = L.marker([s.latitude, s.longitude], { icon, title: s.name, keyboard: true }).addTo(map)
        const role =
          s.kind === "board"
            ? translate("gate.mapBoard", { fallback: "Điểm lên" })
            : s.kind === "alight"
              ? translate("gate.mapAlight", { fallback: "Điểm xuống" })
              : s.kind === "terminal"
                ? translate("gate.diagramTerminal", { fallback: "Cuối tuyến" })
                : ""
        marker.bindPopup(
          `<strong>${escapeHtml(s.name)}</strong><br/><span>${escapeHtml(s.code)}</span>` +
            (role ? `<br/><em>${escapeHtml(role)}</em>` : "") +
            (s.detail ? `<br/><small>${escapeHtml(s.detail)}</small>` : ""),
        )
        marker.bindTooltip(escapeHtml(s.name), {
          permanent: special,
          direction: "top",
          offset: [0, -size / 2],
          opacity: 0.95,
        })
      })

      const first = vehicleNow.current
      if (first) {
        const vehicleSize = 30
        const vehicleIcon = L.divIcon({
          className: "",
          iconSize: [vehicleSize, vehicleSize],
          iconAnchor: [vehicleSize / 2, vehicleSize / 2],
          html: `<span style="display:flex;align-items:center;justify-content:center;box-sizing:border-box;width:${vehicleSize}px;height:${vehicleSize}px;border-radius:9999px;background:${lineColor};border:3px solid ${surface};box-shadow:0 0 0 3px ${lineColor};font-size:16px;line-height:1">${mode === "metro" ? "🚇" : "🚌"}</span>`,
        })
        vehicleMarker.current = L.marker([first.latitude, first.longitude], {
          icon: vehicleIcon,
          zIndexOffset: 1000,
          interactive: false,
          keyboard: false,
        }).addTo(map)
      }

      map.fitBounds(bounds, { padding: [36, 36], maxZoom: 16 })
      // The diagram sits in a modal that is still sizing itself when Leaflet first measures the box.
      mapApi.current = map
      const refreshSize = window.setTimeout(() => map.invalidateSize(), 200)
      const refreshAfterOpen = window.setTimeout(() => map.invalidateSize(), 450)
      const refreshAfterModal = window.setTimeout(() => map.invalidateSize(), 700)
      cleanup = () => {
        window.clearTimeout(refreshSize)
        window.clearTimeout(refreshAfterOpen)
        window.clearTimeout(refreshAfterModal)
        vehicleMarker.current = null
        mapApi.current = null
        map.remove()
      }
    })

    return () => {
      disposed = true
      cleanup?.()
    }
    // geometry, not the stops array: a parent that rebuilds the array every second (the live clock) must not
    // destroy the map, or each zoom click is thrown away and the tiles load again.
  }, [geometry, mode, drawLine, wheelZoom, hasVehicle])

  // Move the vehicle icon only; the map and the tiles stay as they are.
  useEffect(() => {
    if (vehicle) vehicleMarker.current?.setLatLng([vehicle.latitude, vehicle.longitude])
  }, [vehicle])

  const hasPoints = drawablePoints(stops).length > 0
  if (!hasPoints) {
    return (
      <p className="m-0 rounded-xl border border-border bg-surface-muted p-4 text-sm text-text-muted">
        {t("gate.mapNoCoordinates", { fallback: "Chưa có toạ độ để vẽ bản đồ." })}
      </p>
    )
  }

  return (
    <MapFullscreenFrame
      holderRef={holder}
      ariaLabel={ariaLabel}
      onLayout={() => mapApi.current?.invalidateSize()}
      className={`z-0 w-full overflow-hidden rounded-xl border border-border ${frameClassName ?? "h-[320px] sm:h-[420px]"}`}
    />
  )
}
