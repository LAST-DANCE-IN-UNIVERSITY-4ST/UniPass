import { describe, expect, it } from "vitest"
import { authErrorMessage } from "../../../src/features/auth/lib/authErrorMessage"
import { ApiError, apiRequest } from "../../../src/lib/api/apiClient"
import { translate } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser, fail, installFakeApi, networkError, ok, setCsrfCookie } from "../../support/fakeApi"

describe("apiClient", () => {
  it("T1 a POST carries the XSRF-TOKEN cookie value in X-XSRF-TOKEN without asking /auth/csrf", async () => {
    // Given
    setCsrfCookie("abc")
    const calls = installFakeApi({ "POST /api/v1/auth/logout": ok() })

    // When
    await apiRequest<void>("/auth/logout", { method: "POST" })

    // Then — SPECS §1.1 mục 4
    expect(calls.map((call) => `${call.method} ${call.url}`)).toEqual(["POST /api/v1/auth/logout"])
    expect(calls[0].headers["X-XSRF-TOKEN"]).toBe("abc")
  })

  it("T2 without the cookie a POST first gets a token from GET /auth/csrf and sends it", async () => {
    // Given
    const calls = installFakeApi({
      "GET /api/v1/auth/csrf": ok({ headerName: "X-XSRF-TOKEN", token: "xyz" }),
      "POST /api/v1/auth/logout": ok(),
    })

    // When
    await apiRequest<void>("/auth/logout", { method: "POST" })

    // Then — SPECS §1.1 mục 4
    expect(calls.map((call) => `${call.method} ${call.url}`)).toEqual(["GET /api/v1/auth/csrf", "POST /api/v1/auth/logout"])
    expect(calls[1].headers["X-XSRF-TOKEN"]).toBe("xyz")
  })

  it("T3 an error envelope becomes an ApiError with the HTTP status and the server message", async () => {
    // Given
    setCsrfCookie()
    installFakeApi({ "POST /api/v1/auth/login": fail(401, "Email hoặc mật khẩu không chính xác") })

    // When
    const failure = apiRequest("/auth/login", { method: "POST", body: { email: "a@b.vn", password: "x" } })

    // Then — SPECS §1.1 mục 1–2; ErrorCode.LOGIN_FAILED
    await expect(failure).rejects.toMatchObject({ status: 401, message: "Email hoặc mật khẩu không chính xác" })
  })

  it("T4 a dropped connection is status 0 and shows the network text of the chosen language", async () => {
    // Given
    installFakeApi({ "GET /api/v1/auth/me": networkError })

    // When
    const error: unknown = await apiRequest("/auth/me").catch((caught: unknown) => caught)

    // Then — SPECS §1.1 mục 2 (Q14 (a)); text from en.json auth.errors.network
    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 0 })
    expect(authErrorMessage(error, (key, options) => translate("en", key, options))).toBe(
      "Cannot reach the server. Please try again later.",
    )
  })

  it("T5 a 401 while logged in ends the session with the SESSION_ENDED notice", async () => {
    // Given
    useAuthStore.getState().signedIn(aUser())
    installFakeApi({ "GET /api/v1/auth/me": fail(401, "Chưa đăng nhập hoặc phiên đã hết hạn") })

    // When
    await apiRequest("/auth/me").catch(() => undefined)

    // Then — SPECS §1.4 mục 18; Q15 (4)
    expect(useAuthStore.getState()).toMatchObject({ status: "anonymous", user: null, notice: "SESSION_ENDED" })
  })
})
