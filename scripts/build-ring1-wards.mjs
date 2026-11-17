#!/usr/bin/env node
// Builds server/src/main/resources/seed/hanoi-ring1-wards.json: the boundaries of the 9 wards that NQ 57/2025/NQ-HĐND Điều 3 khoản 6
// calls "khu vực đường Vành đai 1". Run once by hand and commit the result; the server only reads the file (RealNetworkSeeder, Ring1Zones).
// Data: OpenStreetMap contributors, ODbL 1.0, through the public Nominatim search, one request per second.
// Usage: node scripts/build-ring1-wards.mjs
import { writeFileSync } from "node:fs"

const WARDS = [
  "Phường Hoàn Kiếm",
  "Phường Cửa Nam",
  "Phường Ba Đình",
  "Phường Ngọc Hà",
  "Phường Giảng Võ",
  "Phường Hai Bà Trưng",
  "Phường Văn Miếu - Quốc Tử Giám",
  "Phường Ô Chợ Dừa",
  "Phường Tây Hồ",
]

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

// Every ring of a Polygon or MultiPolygon, as [latitude, longitude] pairs (GeoJSON stores longitude first).
function ringsOf(geojson) {
  const polygons = geojson.type === "Polygon" ? [geojson.coordinates] : geojson.type === "MultiPolygon" ? geojson.coordinates : []
  return polygons.map((polygon) => polygon[0].map(([lon, lat]) => [lat, lon]))
}

// A ward can be spelled in more than one way in OpenStreetMap: try the name as written, without the dash, without "Phường", and in English.
// Where the search returns a point instead of the boundary, the OpenStreetMap relation of the ward is read by its id.
const RELATION_IDS = { "Phường Văn Miếu - Quốc Tử Giám": "R19331655" }

async function boundaryOf(name) {
  if (RELATION_IDS[name]) {
    const url = `https://nominatim.openstreetmap.org/lookup?${new URLSearchParams({ osm_ids: RELATION_IDS[name], format: "json", polygon_geojson: "1" })}`
    const response = await fetch(url, { headers: { "User-Agent": "unipass-seed-builder/1.0" } })
    const found = response.ok ? await response.json() : []
    await sleep(1100)
    const rings = found[0]?.geojson ? ringsOf(found[0].geojson) : []
    if (rings.length > 0) return rings
  }
  const plain = name.replace("Phường ", "")
  for (const query of [`${name}, Hà Nội`, `${name.replace(" - ", " ")}, Hà Nội`, `${plain}, Hà Nội`, `${plain} ward, Hanoi`]) {
    const url = `https://nominatim.openstreetmap.org/search?${new URLSearchParams({
      q: query,
      format: "json",
      polygon_geojson: "1",
      limit: "1",
    })}`
    const response = await fetch(url, { headers: { "User-Agent": "unipass-seed-builder/1.0" } })
    const found = response.ok ? await response.json() : []
    await sleep(1100)
    const rings = found[0]?.geojson ? ringsOf(found[0].geojson) : []
    if (rings.length > 0) return rings
  }
  return []
}

const wards = []
for (const name of WARDS) {
  const rings = await boundaryOf(name)
  console.log(`${name}: ${rings.length} ring(s), ${rings.reduce((sum, ring) => sum + ring.length, 0)} points`)
  if (rings.length === 0) {
    console.error(`No boundary found for ${name}. Nothing written.`)
    process.exit(1)
  }
  wards.push({ name, rings })
}

writeFileSync(
  "server/src/main/resources/seed/hanoi-ring1-wards.json",
  JSON.stringify({ source: "OpenStreetMap contributors, ODbL 1.0, via Nominatim", rule: "NQ 57/2025/NQ-HĐND Điều 3 khoản 6", wards }),
)
console.log("Wrote server/src/main/resources/seed/hanoi-ring1-wards.json")
