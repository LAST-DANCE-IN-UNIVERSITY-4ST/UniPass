import { act } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { useAuthStore } from "../../../src/stores/authStore"
import type { CurrentUser } from "../../../src/types/auth"

const apiRequest = vi.fn()
vi.mock("../../../src/lib/api/apiClient", () => ({
  apiBasePath: () => "/api/v1",
  apiRequest: (...args: unknown[]) => apiRequest(...args),
}))

import {
  clearEvidenceUrlCache,
  fetchEvidenceUrl,
  hasSignedUrlRoute,
  signedUrlPathFor,
} from "../../../src/lib/storage/evidenceUrl"

// Times and the 300 s lifetime come from UNI-86 SPECS Q12; the 30 s renewal margin from PLAN §2 (frontend evidenceUrl.ts).
const START = Date.parse("2026-11-12T03:00:00Z")
const DOWNLOAD = "/api/v1/operator-statements/s1/evidence/7/download"

describe("signed URL of an evidence file (UNI-86 Q12)", () => {
  beforeEach(() => {
    clearEvidenceUrlCache()
    apiRequest.mockReset()
    apiRequest.mockResolvedValue({ url: "https://files.test/signed?token=t", expiresAt: "2026-11-12T03:05:00Z" })
  })

  it("U9 reuses the signed URL until 30 seconds before it expires, then asks the API again", async () => {
    const first = await fetchEvidenceUrl(DOWNLOAD, () => START)
    const second = await fetchEvidenceUrl(DOWNLOAD, () => START + 1_000)
    expect(first).toBe("https://files.test/signed?token=t")
    expect(second).toBe(first)
    expect(apiRequest).toHaveBeenCalledTimes(1)

    await fetchEvidenceUrl(DOWNLOAD, () => START + 280_000)
    expect(apiRequest).toHaveBeenCalledTimes(2)
  })

  it("U9 asks the matching download-url route of the API, without the API prefix", async () => {
    await fetchEvidenceUrl(DOWNLOAD, () => START)
    expect(apiRequest).toHaveBeenCalledWith("/operator-statements/s1/evidence/7/download-url")
  })

  it("U9 forgets every remembered URL when the signed-in person changes, so the next person is checked again", async () => {
    await fetchEvidenceUrl(DOWNLOAD, () => START)
    expect(apiRequest).toHaveBeenCalledTimes(1)

    act(() => useAuthStore.setState({ status: "authenticated", user: { userAccountId: "u-2" } as unknown as CurrentUser }))
    await fetchEvidenceUrl(DOWNLOAD, () => START + 1_000)

    expect(apiRequest).toHaveBeenCalledTimes(2)
  })

  it("U9 only a .../download URL has a signed URL twin", () => {
    expect(hasSignedUrlRoute(DOWNLOAD)).toBe(true)
    expect(hasSignedUrlRoute("/api/v1/identities/3/photo/download?side=front")).toBe(true)
    expect(hasSignedUrlRoute("/api/v1/statements/7")).toBe(false)
    expect(signedUrlPathFor(DOWNLOAD)).toBe("/operator-statements/s1/evidence/7/download-url")
  })
})
