import { useAuthStore } from "../../stores/authStore"
import { apiBasePath, apiRequest } from "../api/apiClient"
import type { EvidenceUrl } from "../../types/storage"

/** A signed URL is renewed this long before it expires, so the browser never opens one that stops working mid-load (UNI-86 Q12). */
const REFRESH_MARGIN_MS = 30_000

const cache = new Map<string, { url: string; expiresAtMs: number }>()
const inFlight = new Map<string, Promise<string>>()

/** True when the URL is a `.../download` route of the API, which has a `.../download-url` twin. */
export function hasSignedUrlRoute(downloadUrl: string): boolean {
  return /\/download(\?.*)?$/.test(downloadUrl)
}

/** The `.../download-url` path, without the API prefix, that matches a `.../download` URL. */
export function signedUrlPathFor(downloadUrl: string): string {
  const base = apiBasePath()
  const withoutBase = downloadUrl.startsWith(base) ? downloadUrl.slice(base.length) : downloadUrl
  return withoutBase.replace(/\/download(\?.*)?$/, "/download-url")
}

/**
 * The signed URL of a file the API already checked the caller may see. The same URL is reused until shortly before it expires,
 * so reopening a file is instant and the browser can keep the file in its cache (UNI-86 Q4, Q12).
 */
export async function fetchEvidenceUrl(downloadUrl: string, now: () => number = Date.now): Promise<string> {
  const path = signedUrlPathFor(downloadUrl)
  const hit = cache.get(path)
  if (hit && hit.expiresAtMs - REFRESH_MARGIN_MS > now()) return hit.url

  const pending = inFlight.get(path)
  if (pending) return pending

  const request = apiRequest<EvidenceUrl>(path)
    .then((signed) => {
      cache.set(path, { url: signed.url, expiresAtMs: Date.parse(signed.expiresAt) })
      return signed.url
    })
    .finally(() => {
      inFlight.delete(path)
    })
  inFlight.set(path, request)
  return request
}

/** Forgets every remembered URL (tests, and a person who signs out). */
export function clearEvidenceUrlCache(): void {
  cache.clear()
  inFlight.clear()
}

// A URL was handed out to one person after the API checked their permission, so it must not serve the next person who uses the
// same tab: whenever the signed-in person changes or the session ends, every remembered URL is dropped (review F1).
let rememberedUserId: string | null = null
if (typeof window !== "undefined") {
  useAuthStore.subscribe((state) => {
    const userId = state.user?.userAccountId ?? null
    if (userId !== rememberedUserId) {
      rememberedUserId = userId
      clearEvidenceUrlCache()
    }
  })
}
