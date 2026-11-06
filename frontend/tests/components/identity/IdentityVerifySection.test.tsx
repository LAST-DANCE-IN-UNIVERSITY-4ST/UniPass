import { render, screen, waitFor } from "@testing-library/react"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { IdentityVerifySection } from "../../../src/features/identity/components/IdentityVerifySection"
import { EntitlementApplyForm } from "../../../src/features/entitlement/components/EntitlementApplyForm"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

describe("IdentityVerifySection + entitlement lock (T14)", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
    setCsrfCookie()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("T14 shows identity section and locks entitlement when not verified", async () => {
    installFakeApi({
      "GET /api/v1/passengers/me/identity": ok({
        verificationLevel: "EMAIL_OTP",
        verifiedEnoughForEntitlement: false,
        reviewStatus: null,
      }),
      "GET /api/v1/entitlement-types": ok([]),
      "GET /api/v1/passengers/me/entitlements": ok([]),
    })

    render(
      <I18nProvider>
        <IdentityVerifySection />
        <EntitlementApplyForm verificationUnlocked={false} />
      </I18nProvider>,
    )

    expect(await screen.findByText("Số CCCD")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Gửi xác thực" })).toBeTruthy()
    expect(await screen.findByText("Cần xác thực danh tính trước")).toBeTruthy()
  })
})
