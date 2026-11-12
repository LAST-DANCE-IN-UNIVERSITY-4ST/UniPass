import { afterEach, beforeEach, describe, expect, it, jest } from "@jest/globals"
import { ApiError, apiRequest, resetCsrfToken } from "../src/lib/api/apiClient"
import { useAuthStore } from "../src/stores/authStore"

const ok = (data: unknown, status = 200) => ({ ok: status < 400, status, json: async () => ({ code: status, message: "m", data }) }) as Response
const fail = (status: number, message: string) => ({ ok: false, status, json: async () => ({ code: status, message }) }) as Response

describe("apiClient (UNI-83 M1 to M5)", () => {
  const original = globalThis.fetch
  let calls: { url: string; init: RequestInit }[]
  beforeEach(() => {
    process.env.EXPO_PUBLIC_API_BASE_URL = "http://10.0.0.5:8080"
    process.env.EXPO_PUBLIC_API_BASE_PATH = "/api/v1"
    resetCsrfToken()
    useAuthStore.getState().anonymous()
    calls = []
  })
  afterEach(() => {
    globalThis.fetch = original
  })
  const mockFetch = (...answers: Response[]) => {
    globalThis.fetch = jest.fn(async (url: unknown, init?: RequestInit) => {
      calls.push({ url: String(url), init: init ?? {} })
      return answers.shift() as Response
    }) as unknown as typeof fetch
  }

  it("M1 a GET sends the cookie jar and no CSRF header", async () => {
    mockFetch(ok({ a: 1 }))
    await expect(apiRequest("/x")).resolves.toEqual({ a: 1 })
    expect(calls[0].url).toBe("http://10.0.0.5:8080/api/v1/x")
    expect(calls[0].init.credentials).toBe("include")
    expect((calls[0].init.headers as Record<string, string>)["X-XSRF-TOKEN"]).toBeUndefined()
  })

  it("M2 a POST first asks /auth/csrf, then sends that token, and asks once only for two POSTs", async () => {
    mockFetch(ok({ headerName: "X-XSRF-TOKEN", token: "tok-1" }), ok(null), ok(null))
    await apiRequest("/p", { method: "POST", body: { n: 1 } })
    await apiRequest("/q", { method: "POST" })
    expect(calls.map((c) => c.url.replace("http://10.0.0.5:8080/api/v1", ""))).toEqual(["/auth/csrf", "/p", "/q"])
    expect((calls[1].init.headers as Record<string, string>)["X-XSRF-TOKEN"]).toBe("tok-1")
  })

  it("M3 a 403 on a POST asks for a new token and repeats the call once", async () => {
    mockFetch(ok({ token: "old" }), fail(403, "no"), ok({ token: "new" }), ok({ done: true }))
    await expect(apiRequest("/p", { method: "POST" })).resolves.toEqual({ done: true })
    expect((calls[3].init.headers as Record<string, string>)["X-XSRF-TOKEN"]).toBe("new")
  })

  it("M4 a 401 while signed in ends the session; with no session it only throws", async () => {
    useAuthStore.getState().signedIn({ userAccountId: "u", userType: "PASSENGER", email: "a@b.c", roles: [], permissions: [], mustChangePassword: false })
    mockFetch(fail(401, "expired"))
    await expect(apiRequest("/me")).rejects.toMatchObject({ status: 401 })
    expect(useAuthStore.getState().status).toBe("anonymous")
    expect(useAuthStore.getState().notice).toBe("SESSION_ENDED")
  })

  it("M5 an unreachable server is an ApiError with status 0", async () => {
    globalThis.fetch = jest.fn(async () => {
      throw new TypeError("Network request failed")
    }) as unknown as typeof fetch
    await expect(apiRequest("/x")).rejects.toBeInstanceOf(ApiError)
    await expect(apiRequest("/x")).rejects.toMatchObject({ status: 0 })
  })

  it("M15 a 403 with the same token again is a business refusal and is not repeated", async () => {
    mockFetch(ok({ token: "same" }), fail(403, "not your wallet"), ok({ token: "same" }))
    await expect(apiRequest("/p", { method: "POST" })).rejects.toMatchObject({ status: 403 })
    expect(calls.filter((c) => c.url.endsWith("/p")).length).toBe(1)
  })

  it("M16 a login of another user forgets the token, so the next POST asks for a new one", async () => {
    mockFetch(ok({ token: "t1" }), ok(null), ok({ token: "t2" }), ok(null))
    await apiRequest("/p", { method: "POST" })
    useAuthStore.getState().signedIn({ userAccountId: "other", userType: "PASSENGER", email: "o@b.c", roles: [], permissions: [], mustChangePassword: false })
    await apiRequest("/q", { method: "POST" })
    expect((calls[3].init.headers as Record<string, string>)["X-XSRF-TOKEN"]).toBe("t2")
  })

  it("M17 two POSTs at the same moment share one token request", async () => {
    mockFetch(ok({ token: "t" }), ok(null), ok(null))
    await Promise.all([apiRequest("/a", { method: "POST" }), apiRequest("/b", { method: "POST" })])
    expect(calls.filter((c) => c.url.endsWith("/auth/csrf")).length).toBe(1)
  })
})
