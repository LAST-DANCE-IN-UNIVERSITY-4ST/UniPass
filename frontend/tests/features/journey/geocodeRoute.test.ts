import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { GET } from "../../../src/app/api/geocode/route"

/**
 * UNI-91 TEST.md T44, Q26: the address search route answers only to a session the backend confirms (a forged cookie is refused), and asks
 * the geocoder only for a text of 3 to 120 characters. The backend and the geocoder are replaced by a fake fetch.
 */
const PHOTON = {
  features: [{ geometry: { coordinates: [105.8524, 21.0288] }, properties: { name: "Hồ Hoàn Kiếm", district: "Hoàn Kiếm", city: "Hà Nội", osm_type: "W", osm_id: 1 } }],
}

function request(query: string, cookie?: string): Request {
  return new Request(`http://localhost/api/geocode?q=${encodeURIComponent(query)}`, { headers: cookie ? { cookie } : {} })
}

describe("GET /api/geocode", () => {
  let calls: string[]
  let backendAnswers: boolean
  let photonStatus: number

  beforeEach(() => {
    calls = []
    backendAnswers = true
    photonStatus = 200
    vi.stubEnv("NEXT_PUBLIC_GEOCODER_URL", "https://photon.example/api")
    vi.stubEnv("API_URL", "http://backend")
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
    vi.stubGlobal(
      "fetch",
      vi.fn(async (url: string) => {
        calls.push(String(url))
        if (String(url).includes("/auth/me")) return new Response("{}", { status: backendAnswers ? 200 : 401 })
        return new Response(JSON.stringify(PHOTON), { status: photonStatus })
      }),
    )
  })
  afterEach(() => {
    vi.unstubAllEnvs()
    vi.unstubAllGlobals()
  })

  it("T44: no session cookie is 401 and nothing is asked of the geocoder", async () => {
    const answer = await GET(request("ho guom"))

    expect(answer.status).toBe(401)
    expect(await answer.json()).toEqual({ suggestions: [] })
    expect(calls).toEqual([])
  })

  it("T44: a cookie the backend does not confirm (forged) is 401 and the geocoder is not asked", async () => {
    backendAnswers = false

    const answer = await GET(request("ho guom", "SESSION=forged-1"))

    expect(answer.status).toBe(401)
    expect(calls.some((url) => url.includes("photon.example"))).toBe(false)
  })

  it("T44: a session the backend confirms gets the suggestions with [lon, lat] read as latitude and longitude", async () => {
    const answer = await GET(request("ho guom", "SESSION=good-1"))

    expect(answer.status).toBe(200)
    expect(await answer.json()).toEqual({ suggestions: [{ id: "W1", label: "Hồ Hoàn Kiếm, Hoàn Kiếm, Hà Nội", latitude: 21.0288, longitude: 105.8524 }] })
  })

  it("T44: a text of 2 characters is an empty 200 without asking the geocoder", async () => {
    const answer = await GET(request("ho", "SESSION=good-2"))

    expect(answer.status).toBe(200)
    expect(await answer.json()).toEqual({ suggestions: [] })
    expect(calls.some((url) => url.includes("photon.example"))).toBe(false)
  })

  it("T43: no geocoder address is 503 and a failing geocoder is 502, both with an empty list", async () => {
    vi.stubEnv("NEXT_PUBLIC_GEOCODER_URL", "")
    const none = await GET(request("ho guom", "SESSION=good-3"))
    expect(none.status).toBe(503)
    expect(await none.json()).toEqual({ suggestions: [] })

    vi.stubEnv("NEXT_PUBLIC_GEOCODER_URL", "https://photon.example/api")
    photonStatus = 500
    const failing = await GET(request("ho guom", "SESSION=good-4"))
    expect(failing.status).toBe(502)
    expect(await failing.json()).toEqual({ suggestions: [] })
  })
})
