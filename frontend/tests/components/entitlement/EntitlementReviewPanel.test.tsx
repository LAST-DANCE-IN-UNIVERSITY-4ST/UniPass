import { render, waitFor } from "@testing-library/react"
import { App } from "antd"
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
          issuerReference: "SV2024001",
          evidenceFiles: [
            { evidenceId: 1, documentType: "STUDENT_CARD", sha256: "ab", uploadedAt: "2026-11-05T00:00:00Z" },
          ],
        },
      ]),
    })
    const { container } = render(
      <I18nProvider>
        <App>
          <EntitlementReviewPanel />
        </App>
      </I18nProvider>,
    )

    // Ant Table + evidence modal mount can thrash jsdom act(); assert on HTML after paint.
    await waitFor(
      () => {
        expect(container.innerHTML.includes("Nguyen Van A")).toBe(true)
      },
      { timeout: 10_000 },
    )
    expect(container.innerHTML.includes("Duyệt")).toBe(true)
    expect(container.innerHTML.includes("Từ chối")).toBe(true)
    expect(container.innerHTML.includes("Xem minh chứng")).toBe(true)
    expect(container.innerHTML.includes("Xem chi tiết")).toBe(true)
    expect(container.innerHTML.includes("Xem ảnh CCCD")).toBe(false)
    expect(container.innerHTML.includes("Sinh viên / học sinh")).toBe(true)
    expect(container.innerHTML.includes("SV2024001")).toBe(true)
  }, 15_000)
})
