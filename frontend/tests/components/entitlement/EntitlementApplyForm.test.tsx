import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { EntitlementApplyForm } from "../../../src/features/entitlement/components/EntitlementApplyForm"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const profileOk = ok({
  fullName: "Nguyễn Văn A",
  dateOfBirth: "1990-05-15",
  gender: "MALE",
  email: "passenger@unipass.local",
  phoneMasked: "09****5678",
  preferredLanguage: "vi",
  verificationLevel: "EKYC_ID",
})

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

  it("T11 loads evidence catalog and shows apply controls", async () => {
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
      "GET /api/v1/passengers/me/profile": profileOk,
    })
    renderForm(true)
    expect(await screen.findByText("Đối tượng")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Nộp hồ sơ" })).toBeTruthy()
    // UNI-97 Q81 + UNI-90 E8: privacy and submit-terms boxes start unticked; submit waits for both.
    const checkboxes = screen.getAllByRole("checkbox")
    expect(checkboxes).toHaveLength(2)
    expect((screen.getByRole("button", { name: "Nộp hồ sơ" }) as HTMLButtonElement).disabled).toBe(true)
    for (const box of checkboxes) {
      fireEvent.click(box)
    }
    expect((screen.getByRole("button", { name: "Nộp hồ sơ" }) as HTMLButtonElement).disabled).toBe(false)
    expect(screen.queryByText("Ngày sinh")).toBeNull()
    expect(screen.getByText("Họ và tên")).toBeTruthy()
    expect(screen.getByText(/Ngày sinh lấy từ CCCD/i)).toBeTruthy()
    expect(screen.getByText(/minh chứng/i)).toBeTruthy()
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
      "GET /api/v1/passengers/me/profile": profileOk,
    })
    renderForm(true)
    await waitFor(() => {
      expect(screen.getByText("Chờ duyệt")).toBeTruthy()
    })
    expect(screen.getByText("Đang chờ duyệt hồ sơ")).toBeTruthy()
    expect(screen.queryByRole("button", { name: "Nộp hồ sơ" })).toBeNull()
  })

  it("hides form when APPROVED and no PENDING (update lives in wizard)", async () => {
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
      "GET /api/v1/passengers/me/profile": profileOk,
    })
    renderForm(true)
    await waitFor(() => {
      expect(screen.queryByRole("button", { name: "Nộp hồ sơ" })).toBeNull()
    })
    expect(screen.queryByText("Đối tượng")).toBeNull()
  })
})
