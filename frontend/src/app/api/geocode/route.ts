import { MAX_QUERY_LENGTH, MIN_QUERY_LENGTH, parsePhotonResponse, photonUrl, queryVariants } from "../../../features/journey/lib/geocodeCore"

// Sessions already confirmed by the backend, kept for a minute so one search does not ask the backend on every keystroke.
const CONFIRMED_FOR_MS = 60_000
const MAX_CONFIRMED = 200
const confirmed = new Map<string, number>()

/** True when the backend says this cookie belongs to a logged-in session (GET /auth/me). A forged cookie is refused. */
async function hasValidSession(cookie: string): Promise<boolean> {
  const now = Date.now()
  const until = confirmed.get(cookie)
  if (until !== undefined && until > now) return true
  const apiUrl = process.env.API_URL
  const basePath = process.env.NEXT_PUBLIC_API_BASE_PATH
  if (!apiUrl || !basePath) return false
  try {
    const answer = await fetch(`${apiUrl.replace(/\/+$/, "")}${basePath.replace(/\/+$/, "")}/auth/me`, {
      headers: { Accept: "application/json", Cookie: cookie },
      signal: AbortSignal.timeout(4000),
      cache: "no-store",
    })
    if (!answer.ok) return false
  } catch {
    return false
  }
  if (confirmed.size >= MAX_CONFIRMED) confirmed.clear()
  confirmed.set(cookie, now + CONFIRMED_FOR_MS)
  return true
}

/**
 * Address search for the journey planner (UNI-91 Q26). The browser asks this route and the server asks the Photon geocoder, so
 * the browser needs no cross-origin access, the passenger's address and IP are not sent to Photon from the browser, and a
 * Vietnamese address is retried in shorter forms when the full form finds nothing. Only a session the backend confirms may call it.
 */
export async function GET(request: Request): Promise<Response> {
  const base = process.env.NEXT_PUBLIC_GEOCODER_URL?.trim()
  if (!base) return Response.json({ suggestions: [] }, { status: 503 })
  const cookie = request.headers.get("cookie") ?? ""
  if (!cookie.includes("SESSION=") || !(await hasValidSession(cookie))) return Response.json({ suggestions: [] }, { status: 401 })

  const query = (new URL(request.url).searchParams.get("q") ?? "").trim()
  if (query.length < MIN_QUERY_LENGTH || query.length > MAX_QUERY_LENGTH) return Response.json({ suggestions: [] })

  for (const variant of queryVariants(query)) {
    let answer: Response
    try {
      answer = await fetch(photonUrl(base, variant), {
        headers: { Accept: "application/json", "User-Agent": "UniPass-journey-demo" },
        signal: AbortSignal.timeout(6000),
        cache: "no-store",
      })
    } catch {
      return Response.json({ suggestions: [] }, { status: 502 })
    }
    if (!answer.ok) return Response.json({ suggestions: [] }, { status: 502 })
    const suggestions = parsePhotonResponse(await answer.json())
    if (suggestions.length > 0) return Response.json({ suggestions })
  }
  return Response.json({ suggestions: [] })
}
