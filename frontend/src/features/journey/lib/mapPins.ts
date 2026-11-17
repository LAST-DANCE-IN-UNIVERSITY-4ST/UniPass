import type * as Leaflet from "leaflet"

export type LeafletModule = typeof Leaflet

// Same tile source as the route map (features/gate/components/RouteMap.tsx).
export const TILE_URL = "https://{s}.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png"
export const TILE_ATTRIBUTION =
  '&copy; <a href="https://www.openstreetmap.fr/" target="_blank" rel="noreferrer">OpenStreetMap France</a> | &copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noreferrer">OpenStreetMap</a> contributors'

/** Centre of Hà Nội, where the maps open when nothing is chosen yet. */
export const HANOI_CENTER: [number, number] = [21.0285, 105.8542]

/** Reads a design token (a CSS variable) so map colours follow the theme and no colour is written here. */
export function cssColor(name: string, fallback: string): string {
  const value = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
  return value || fallback
}

export function escapeHtml(text: string): string {
  return text.replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`)
}

/**
 * A round pin with a letter and a pulsing ring (the "ping" that tells the passenger the point was placed). A is the start,
 * B is the end (UNI-91 SPECS 1.20).
 */
export function pinIcon(L: LeafletModule, letter: "A" | "B", ringColor: string, surfaceColor: string): Leaflet.DivIcon {
  const size = 36
  return L.divIcon({
    className: "",
    iconSize: [size, size],
    iconAnchor: [size / 2, size / 2],
    html:
      `<span class="relative flex h-9 w-9 items-center justify-center">` +
      `<span class="absolute inline-flex h-full w-full animate-ping rounded-full opacity-50" style="background:${ringColor}"></span>` +
      `<span class="relative flex h-9 w-9 items-center justify-center rounded-full border-2 text-sm font-bold shadow-md" style="background:${ringColor};border-color:${surfaceColor};color:${surfaceColor}">${letter}</span>` +
      `</span>`,
  })
}
