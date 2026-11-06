import { render, screen, waitFor } from "@testing-library/react"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { EntitlementApplyForm } from "../../../src/features/entitlement/components/EntitlementApplyForm"
import { VN_UNIVERSITY_PROVINCES } from "../../../src/features/entitlement/data/vnUniversities"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

function renderForm(verificationUnlocked = true) {
  return render(
    <I18nProvider>
      <EntitlementApplyForm verificationUnlocked={verificationUnlocked} />
    </I18nProvider>,
  )
}

describe("EntitlementApplyForm", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
    setCsrfCookie()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("T11 loads evidence catalog and shows apply controls; university cascade data exists (Q4 a)", async () => {
    // Oracle: UNI-102 Q1 a catalog + Q4 a FE static provinces
    expect(VN_UNIVERSITY_PROVINCES.length).toBeGreaterThan(0)
    expect(VN_UNIVERSITY_PROVINCES[0].universities.length).toBeGreaterThan(0)

    installFakeApi({
      "GET /api/v1/entitlement-types": ok([
        {
          entitlementTypeId: 1,
          entitlementCode: "PRIORITY_STUDENT",
          entitlementName: "PRIORITY_STUDENT",
          entitlementClass: "PRIORITY",
          requiresEvidence: true,
        },
        {
          entitlementTypeId: 2,
          entitlementCode: "FREE_POOR",
          entitlementName: "FREE_POOR",
          entitlementClass: "FREE",
          requiresEvidence: true,
        },
      ]),
      "GET /api/v1/passengers/me/entitlements": ok([]),
    })
    renderForm(true)
    expect(await screen.findByText("Đối tượng")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Nộp hồ sơ" })).toBeTruthy()
    expect(screen.getByText("Ảnh minh chứng")).toBeTruthy()
    expect(screen.getByText("Ngày sinh")).toBeTruthy()
  })

  it("T11b PENDING hides submit form and shows lock alert", async () => {
    installFakeApi({
      "GET /api/v1/entitlement-types": ok([
        {
          entitlementTypeId: 2,
          entitlementCode: "FREE_POOR",
          entitlementName: "FREE_POOR",
          entitlementClass: "FREE",
          requiresEvidence: true,
        },
      ]),
      "GET /api/v1/passengers/me/entitlements": ok([
        {
          passengerEntitlementId: "11111111-1111-4111-8111-111111111111",
          passengerId: "22222222-2222-4222-8222-222222222222",
          entitlementCode: "FREE_POOR",
          entitlementClass: "FREE",
          approvalStatus: "PENDING",
          validFrom: "2026-11-05",
          sourceChannel: "APP",
        },
      ]),
    })
    renderForm(true)
    await waitFor(() => {
      expect(screen.getByText(/PENDING/)).toBeTruthy()
    })
    expect(screen.getByText("Đang chờ duyệt hồ sơ")).toBeTruthy()
    expect(screen.queryByRole("button", { name: "Nộp hồ sơ" })).toBeNull()
  })

  it("shows update action when APPROVED and no PENDING", async () => {
    installFakeApi({
      "GET /api/v1/entitlement-types": ok([
        {
          entitlementTypeId: 2,
          entitlementCode: "FREE_POOR",
          entitlementName: "FREE_POOR",
          entitlementClass: "FREE",
          requiresEvidence: true,
        },
      ]),
      "GET /api/v1/passengers/me/entitlements": ok([
        {
          passengerEntitlementId: "11111111-1111-4111-8111-111111111111",
          passengerId: "22222222-2222-4222-8222-222222222222",
          entitlementCode: "FREE_POOR",
          entitlementClass: "FREE",
          approvalStatus: "APPROVED",
          validFrom: "2026-11-05",
          sourceChannel: "APP",
        },
      ]),
    })
    renderForm(true)
    expect(await screen.findByRole("button", { name: "Cập nhật hồ sơ" })).toBeTruthy()
    expect(screen.queryByRole("button", { name: "Nộp hồ sơ" })).toBeNull()
  })
})
