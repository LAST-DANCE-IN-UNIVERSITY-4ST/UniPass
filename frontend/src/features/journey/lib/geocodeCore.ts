/** Pure parts of the address search (UNI-91 Q26): the suggestion type, query variants for Vietnamese addresses, and the Photon answer. */

export type AddressSuggestion = {
  id: string
  /** Text shown to the passenger, for example "Hồ Hoàn Kiếm, Hoàn Kiếm, Hà Nội". */
  label: string
  latitude: number
  longitude: number
}

// Bias and box around Hà Nội so a typed name finds the local place first.
export const HANOI_BIAS = { lat: 21.0285, lon: 105.8542 }
export const HANOI_BOUNDS = { south: 20.7, west: 105.4, north: 21.4, east: 106.1 }
export const HANOI_BBOX = `${HANOI_BOUNDS.west},${HANOI_BOUNDS.south},${HANOI_BOUNDS.east},${HANOI_BOUNDS.north}`

/** True when the point lies in the box around Hà Nội, where the stops are (used to warn about a far-away position). */
export function isInHanoi(latitude: number, longitude: number): boolean {
  return (
    latitude >= HANOI_BOUNDS.south &&
    latitude <= HANOI_BOUNDS.north &&
    longitude >= HANOI_BOUNDS.west &&
    longitude <= HANOI_BOUNDS.east
  )
}
export const RESULT_LIMIT = 5
export const MIN_QUERY_LENGTH = 3
export const MAX_QUERY_LENGTH = 120

/**
 * The texts to try for what the passenger typed, most exact first. A Vietnamese address often carries "P.", "Q.", "TP." and a
 * house number that the place index does not know, so a shorter form is tried when the full form finds nothing.
 * Example: "22, Ngõ 332 Nguyễn Trãi, P. Thanh Xuân Trung, Q. Thanh Xuân, TP. Hà Nội".
 */
export function queryVariants(text: string): string[] {
  const base = text.replace(/\s+/g, " ").trim()
  if (base === "") return []
  const clean = (value: string): string =>
    value
      .replace(/(^|[\s,])(?:tp|tx|tt|q|p|h|x)\.\s*/giu, "$1")
      .replace(/[,;]+/g, " ")
      .replace(/\s+/g, " ")
      .trim()

  const full = clean(base)
  // Without a leading house number: "22 Ngõ 332 Nguyễn Trãi ..." becomes "Ngõ 332 Nguyễn Trãi ...".
  const noHouseNumber = full.replace(/^\d+[a-z]?(?:\/\d+[a-z]?)*\s+/iu, "")
  // Without the most specific part (the first comma-separated piece).
  const parts = base.split(",")
  const lessSpecific = parts.length > 1 ? clean(parts.slice(1).join(" ")) : ""

  const variants: string[] = []
  for (const candidate of [full, noHouseNumber, lessSpecific]) {
    if (candidate.length >= MIN_QUERY_LENGTH && !variants.includes(candidate)) variants.push(candidate)
  }
  return variants
}

/** The Photon search URL for one text. */
export function photonUrl(base: string, text: string): string {
  const params = new URLSearchParams({
    q: text,
    limit: String(RESULT_LIMIT),
    lat: String(HANOI_BIAS.lat),
    lon: String(HANOI_BIAS.lon),
    bbox: HANOI_BBOX,
  })
  return `${base}?${params.toString()}`
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null
}

function text(value: unknown): string {
  return typeof value === "string" ? value.trim() : ""
}

/** Joins the non-empty parts of an address once each, in order. */
function labelOf(props: Record<string, unknown>): string {
  const street = [text(props.housenumber), text(props.street)].filter(Boolean).join(" ")
  const parts = [text(props.name), street, text(props.district), text(props.city)].filter(Boolean)
  return parts.filter((part, index) => parts.indexOf(part) === index).join(", ")
}

/** Reads a Photon GeoJSON answer into suggestions; a feature without a name or a [lon, lat] pair is dropped. */
export function parsePhotonResponse(json: unknown): AddressSuggestion[] {
  if (!isRecord(json) || !Array.isArray(json.features)) return []
  const found: AddressSuggestion[] = []
  json.features.forEach((feature: unknown, index: number) => {
    if (!isRecord(feature) || !isRecord(feature.geometry) || !isRecord(feature.properties)) return
    const coordinates = feature.geometry.coordinates
    if (!Array.isArray(coordinates) || typeof coordinates[0] !== "number" || typeof coordinates[1] !== "number") return
    const label = labelOf(feature.properties)
    if (label === "") return
    const props = feature.properties
    const id = `${text(props.osm_type)}${String(props.osm_id ?? index)}`
    found.push({ id, label, latitude: coordinates[1], longitude: coordinates[0] })
  })
  return found
}
