import { fireEvent, render, screen, waitFor } from "@testing-library/react"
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

  it("T-PR8 lists PENDING applications and opens one in three frames judged on their own, without an intro sentence", async () => {
    installFakeApi({
      "GET /api/v1/entitlements": ok([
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
          passengerIdentityReviewStatus: "PENDING",
          evidenceFiles: [
            { evidenceId: 1, documentType: "STUDENT_CARD", sha256: "ab", uploadedAt: "2026-11-05T00:00:00Z" },
            { evidenceId: 2, documentType: "FACE_PHOTO", sha256: "cd", uploadedAt: "2026-11-05T00:00:00Z" },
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

    const listItem = await screen.findByRole("button", { name: /Nguyen Van A/ }, { timeout: 10_000 })
    fireEvent.click(listItem)

    await waitFor(() => expect(screen.getAllByRole("radio", { name: "Đạt" })).toHaveLength(3), { timeout: 10_000 })
    expect(screen.getByRole("heading", { name: "Căn cước" })).toBeTruthy()
    expect(screen.getByRole("heading", { name: "Giấy tờ minh chứng" })).toBeTruthy()
    expect(screen.getByRole("heading", { name: "Ảnh khuôn mặt" })).toBeTruthy()
    expect(container.innerHTML.includes("SV2024001")).toBe(true)
    expect(container.innerHTML.includes("luôn do nhân viên kiểm tra")).toBe(false)
  }, 20_000)
})
