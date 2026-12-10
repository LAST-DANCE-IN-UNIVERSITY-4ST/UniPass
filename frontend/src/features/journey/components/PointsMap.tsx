"use client"

import { useEffect, useRef } from "react"
import "leaflet/dist/leaflet.css"
import type * as Leaflet from "leaflet"
import { MapFullscreenFrame } from "../../gate/components/MapFullscreenFrame"
import { HANOI_CENTER, TILE_ATTRIBUTION, TILE_URL, cssColor, pinIcon, type LeafletModule } from "../lib/mapPins"

export type MapPoint = { latitude: number; longitude: number; label: string }
export type GeoSpot = { latitude: number; longitude: number }

type PointsMapProps = {
  origin: MapPoint | null
  destination: MapPoint | null
  /** Which end the next click on the map sets; null means a click does nothing. */
  picking?: "origin" | "destination" | null
  onPick?: (latitude: number, longitude: number) => void
  /** Where to centre the map while no point is chosen, for example around the passenger. */
  focus?: GeoSpot | null
  /** The passenger's own position, shown as a blue dot. Used only to draw; never stored. */
  here?: GeoSpot | null
  hereLabel?: string
  ariaLabel: string
  className?: string
}

/**
 * The map of the search screen: it drops a pulsing pin A on the start and B on the end as soon as they are chosen, fits both,
 * and, while a point is being picked, turns a click into that point. Leaflet is loaded in the browser only. UNI-91 SPECS 1.20.
 */
export function PointsMap({ origin, destination, picking = null, onPick, focus = null, here = null, hereLabel = "", ariaLabel, className }: PointsMapProps) {
  const holder = useRef<HTMLDivElement | null>(null)
  const mapRef = useRef<Leaflet.Map | null>(null)
  const leafletRef = useRef<LeafletModule | null>(null)
  const markers = useRef<{ origin: Leaflet.Marker | null; destination: Leaflet.Marker | null }>({ origin: null, destination: null })
  const pickingRef = useRef(picking)
  const onPickRef = useRef(onPick)
  const hereMarker = useRef<Leaflet.CircleMarker | null>(null)
  const latest = useRef({ origin, destination, focus, here, hereLabel })

  useEffect(() => {
    pickingRef.current = picking
    onPickRef.current = onPick
    latest.current = { origin, destination, focus, here, hereLabel }
  })

  // Builds the map once; the pins are kept in step with the points by the effect below.
  useEffect(() => {
    const element = holder.current
    if (!element) return
    let disposed = false
    void import("leaflet").then((leaflet) => {
      if (disposed || !holder.current) return
      const L = (leaflet.default ?? leaflet) as LeafletModule
      leafletRef.current = L
      const map = L.map(holder.current, { scrollWheelZoom: true, zoomControl: true }).setView(HANOI_CENTER, 12)
      L.tileLayer(TILE_URL, { subdomains: "abc", maxZoom: 20, attribution: TILE_ATTRIBUTION }).addTo(map)
      map.on("click", (event: Leaflet.LeafletMouseEvent) => {
        if (pickingRef.current) onPickRef.current?.(event.latlng.lat, event.latlng.lng)
      })
      mapRef.current = map
      // The page is still sizing itself when Leaflet first measures the box.
      window.setTimeout(() => map.invalidateSize(), 250)
      syncPins(L, map, markers.current, latest.current.origin, latest.current.destination)
      applyFocus(map, latest.current.origin, latest.current.destination, latest.current.focus)
      syncHere(L, map, hereMarker, latest.current.here, latest.current.hereLabel)
      map.getContainer().style.cursor = pickingRef.current ? "crosshair" : ""
    })
    return () => {
      disposed = true
      markers.current = { origin: null, destination: null }
      hereMarker.current = null
      mapRef.current?.remove()
      mapRef.current = null
      leafletRef.current = null
    }
  }, [])

  // Places or moves pin A and pin B and fits the map to them.
  useEffect(() => {
    const L = leafletRef.current
    const map = mapRef.current
    if (L && map) syncPins(L, map, markers.current, origin, destination)
  }, [origin, destination])

  // Centres the map on the focus (for example the passenger) while no point is chosen.
  useEffect(() => {
    const map = mapRef.current
    if (map) applyFocus(map, origin, destination, focus)
  }, [focus, origin, destination])

  // Draws or moves the blue dot of the passenger's own position.
  useEffect(() => {
    const L = leafletRef.current
    const map = mapRef.current
    if (L && map) syncHere(L, map, hereMarker, here, hereLabel)
  }, [here, hereLabel])

  // A crosshair cursor tells the passenger that a click now chooses a point.
  useEffect(() => {
    const container = mapRef.current?.getContainer()
    if (container) container.style.cursor = picking ? "crosshair" : ""
  }, [picking])

  return (
    <MapFullscreenFrame
      holderRef={holder}
      role="application"
      ariaLabel={ariaLabel}
      onLayout={() => mapRef.current?.invalidateSize()}
      className={className ?? "relative h-64 w-full"}
    />
  )
}

function syncPins(
  L: LeafletModule,
  map: Leaflet.Map,
  markers: { origin: Leaflet.Marker | null; destination: Leaflet.Marker | null },
  origin: MapPoint | null,
  destination: MapPoint | null,
) {
  const surface = cssColor("--color-surface", "white")
  const place = (key: "origin" | "destination", point: MapPoint | null, letter: "A" | "B", color: string) => {
    const existing = markers[key]
    if (!point) {
      existing?.remove()
      markers[key] = null
      return
    }
    const latlng: [number, number] = [point.latitude, point.longitude]
    if (existing) {
      existing.setLatLng(latlng)
      existing.setTooltipContent(point.label)
    } else {
      markers[key] = L.marker(latlng, { icon: pinIcon(L, letter, color, surface), keyboard: false, title: point.label })
        .bindTooltip(point.label, { direction: "top", offset: [0, -18] })
        .addTo(map)
    }
  }
  place("origin", origin, "A", cssColor("--color-primary", "currentColor"))
  place("destination", destination, "B", cssColor("--color-warning", "currentColor"))

  if (origin && destination) {
    map.fitBounds(
      [
        [origin.latitude, origin.longitude],
        [destination.latitude, destination.longitude],
      ],
      { padding: [60, 60], maxZoom: 16 },
    )
  } else if (origin || destination) {
    const point = (origin ?? destination) as MapPoint
    map.setView([point.latitude, point.longitude], Math.max(map.getZoom(), 15))
  }
}

// With no point chosen yet, shows the area around the focus; a chosen point keeps its own view (see syncPins).
function applyFocus(map: Leaflet.Map, origin: MapPoint | null, destination: MapPoint | null, focus: GeoSpot | null) {
  if (!origin && !destination && focus) map.setView([focus.latitude, focus.longitude], 15)
}

// A blue dot with a white edge at the passenger's position, moved when the position changes and removed when it goes.
function syncHere(L: LeafletModule, map: Leaflet.Map, ref: { current: Leaflet.CircleMarker | null }, here: GeoSpot | null, label: string) {
  if (!here) {
    ref.current?.remove()
    ref.current = null
    return
  }
  const latlng: [number, number] = [here.latitude, here.longitude]
  if (ref.current) {
    ref.current.setLatLng(latlng)
    return
  }
  const color = cssColor("--color-info", "currentColor")
  const surface = cssColor("--color-surface", "white")
  ref.current = L.circleMarker(latlng, { radius: 8, color: surface, weight: 3, fillColor: color, fillOpacity: 1 }).addTo(map)
  if (label) ref.current.bindTooltip(label)
}
