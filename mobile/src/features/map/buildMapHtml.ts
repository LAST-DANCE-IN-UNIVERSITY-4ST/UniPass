import { boundsOf, drawablePoints } from "../gate/lib/mapGeometry"
import { LEAFLET_CSS, LEAFLET_JS } from "./leafletBundle"

/** One place on the map. `kind` decides the marker: terminals of a route, or the boarding and alighting stop of a ride. */
export type MapStop = {
  id: string | number
  code?: string
  name: string
  latitude: number
  longitude: number
  kind?: "stop" | "terminal" | "board" | "alight"
  /** One line under the name in the popup, for example the distance from the start of the route. */
  detail?: string
}

export type MapMode = "bus" | "metro"

// Leaflet 1.9.4 is inside the app (leafletBundle.ts, made and hash-checked by scripts/vendor-leaflet.mjs), so the map never waits for a CDN.
// The same OSM data as the web, from OpenStreetMap France, which needs no key (UNI-79 Q15, Q16).
/** Default tile server. A production build sets EXPO_PUBLIC_MAP_TILE_URL to a server it is allowed to load heavily (review F8). */
export const DEFAULT_TILE_URL = "https://{s}.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png"
const ATTRIBUTION = "© OpenStreetMap France | © OpenStreetMap contributors"

const COLORS = { bus: "#1686d9", metro: "#07965f", board: "#159957", alight: "#d64545", surface: "#ffffff" }

/** JSON that is safe inside a <script> tag: no `</script>` and no line separators can end it early. */
function safeJson(value: unknown): string {
  return JSON.stringify(value).replace(/</g, "\\u003c").replace(new RegExp(String.fromCharCode(0x2028), "g"), "\\u2028").replace(new RegExp(String.fromCharCode(0x2029), "g"), "\\u2029")
}

/**
 * The HTML page the WebView draws: OpenStreetMap tiles, the stops at the coordinates stored for each, the line that joins
 * them when `drawLine` is set, and a view that fits them all. Returns an empty-state page when no stop can be drawn. The page
 * only draws; it never changes a stop. Pure: the same stops give the same page.
 */
export function buildMapHtml(stops: readonly MapStop[], mode: MapMode, drawLine: boolean, emptyText: string, tileUrl: string = DEFAULT_TILE_URL): string {
  const usable = drawablePoints(stops)
  const bounds = boundsOf(usable)
  const points = usable.map((stop) => ({ name: stop.name, lat: stop.latitude, lng: stop.longitude, kind: stop.kind ?? "stop", detail: stop.detail ?? "" }))
  const body = bounds
    ? `<div id="map"></div>
<script>${LEAFLET_JS}</script>
<script>
(function () {
  var points = ${safeJson(points)};
  var bounds = ${safeJson(bounds)};
  var colors = ${safeJson(COLORS)};
  var lineColor = ${safeJson(mode === "metro" ? COLORS.metro : COLORS.bus)};
  var map = L.map("map", { zoomControl: true, attributionControl: true });
  L.tileLayer(${safeJson(tileUrl)}, { maxZoom: 19, attribution: ${safeJson(ATTRIBUTION)} }).addTo(map);
  var latlngs = points.map(function (p) { return [p.lat, p.lng]; });
  if (${drawLine ? "true" : "false"} && latlngs.length > 1) {
    L.polyline(latlngs, { color: colors.surface, weight: 10, opacity: 1, lineJoin: "round", lineCap: "round" }).addTo(map);
    L.polyline(latlngs, { color: lineColor, weight: 5, opacity: 1, lineJoin: "round", lineCap: "round" }).addTo(map);
  }
  function esc(text) { return String(text).replace(/[&<>"']/g, function (c) { return "&#" + c.charCodeAt(0) + ";"; }); }
  points.forEach(function (p) {
    var special = p.kind === "terminal" || p.kind === "board" || p.kind === "alight";
    var ring = p.kind === "board" ? colors.board : p.kind === "alight" ? colors.alight : lineColor;
    var marker = L.circleMarker([p.lat, p.lng], { radius: special ? 9 : 5, color: ring, weight: 3, fillColor: special ? ring : colors.surface, fillOpacity: 1 }).addTo(map);
    marker.bindPopup("<strong>" + esc(p.name) + "</strong>" + (p.detail ? "<br>" + esc(p.detail) : ""));
    if (special) marker.bindTooltip(esc(p.name), { permanent: true, direction: "top", offset: [0, -8] });
  });
  map.fitBounds(bounds, { padding: [24, 24] });
})();
</script>`
    : `<div class="empty">${emptyText.replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`)}</div>`
  return `<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
<style>${LEAFLET_CSS}</style>
<style>html,body{margin:0;height:100%;background:#f2f6f5;font-family:sans-serif}#map{height:100%}.empty{display:flex;height:100%;align-items:center;justify-content:center;color:#718582;padding:16px;text-align:center}</style>
</head><body>${body}</body></html>`
}
