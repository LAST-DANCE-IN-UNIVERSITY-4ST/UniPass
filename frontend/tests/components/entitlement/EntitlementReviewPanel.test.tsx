import { render, screen, waitFor } from "@testing-library/react"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { EntitlementReviewPanel } from "../../../src/features/entitlement/components/EntitlementReviewPanel"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

describe("EntitlementReviewPanel", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
    setCsrfCookie()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("T12 lists PENDING applications with approve and reject controls", async () => {
    // longer timeout: Ant Table + Select mount

    installFakeApi({
      "GET /api/v1/entitlements?approvalStatus=PENDING": ok([
        {
          passengerEntitlementId: "11111111-1111-4111-8111-111111111111",
          passengerId: "22222222-2222-4222-8222-222222222222",
          passengerFullName: "Nguyen Van A",
          entitlementCode: "PRIORITY_STUDENT",
          entitlementClass: "PRIORITY",
          approvalStatus: "PENDING",
          validFrom: "2026-11-05",
          sourceChannel: "APP",
          issuerName: "Đại học Bách khoa Hà Nội",
          evidenceFiles: [{ evidenceId: 1, documentType: "STUDENT_CARD", sha256: "ab", uploadedAt: "2026-11-05T00:00:00Z" }],
        },
      ]),
    })
    render(
      <I18nProvider>
        <EntitlementReviewPanel />
      </I18nProvider>,
    )
    expect(await screen.findByText("Nguyen Van A")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Duyệt" })).toBeTruthy()
    expect(screen.getByRole("button", { name: "Từ chối" })).toBeTruthy()
    expect(screen.getByRole("button", { name: "Xem ảnh" })).toBeTruthy()
    await waitFor(() => expect(screen.getByText("Sinh viên / học sinh")).toBeTruthy(), { timeout: 10_000 })
  }, 15_000)
})
