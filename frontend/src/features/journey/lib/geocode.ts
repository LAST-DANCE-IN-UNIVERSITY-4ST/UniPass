import { MIN_QUERY_LENGTH, type AddressSuggestion } from "./geocodeCore"

export type { AddressSuggestion } from "./geocodeCore"

/** The answer of an address search: the suggestions, and whether the search itself failed (network or geocoder down). */
export type AddressSearchResult = { items: AddressSuggestion[]; failed: boolean }

/** True when address search is turned on (NEXT_PUBLIC_GEOCODER_URL is set); empty turns it off (UNI-91 Q26). */
export function addressSearchEnabled(): boolean {
  const value = process.env.NEXT_PUBLIC_GEOCODER_URL
  return Boolean(value && value.trim() !== "")
}

/** Asks the app's own /api/geocode route, which asks the geocoder, for places matching the typed text. */
export async function searchAddresses(query: string, signal: AbortSignal): Promise<AddressSearchResult> {
  const needle = query.trim()
  if (!addressSearchEnabled() || needle.length < MIN_QUERY_LENGTH) return { items: [], failed: false }
  try {
    const response = await fetch(`/api/geocode?q=${encodeURIComponent(needle)}`, {
      signal,
      headers: { Accept: "application/json" },
      credentials: "same-origin",
    })
    if (!response.ok) return { items: [], failed: true }
    const json: unknown = await response.json()
    const items =
      typeof json === "object" && json !== null && Array.isArray((json as { suggestions?: unknown }).suggestions)
        ? ((json as { suggestions: AddressSuggestion[] }).suggestions)
        : []
    return { items, failed: false }
  } catch {
    return { items: [], failed: !signal.aborted }
  }
}
