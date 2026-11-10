import { render, screen, waitFor } from "@testing-library/react"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { IdentityReviewPanel } from "../../../src/features/identity/components/IdentityReviewPanel"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

describe("IdentityReviewPanel (T15)", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
    setCsrfCookie()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("T15 lists PENDING identity and shows approve/reject actions", async () => {
    installFakeApi({
      "GET /api/v1/identities?reviewStatus=PENDING": ok([
        {
          passengerIdentityId: 42,
          passengerId: "33333333-3333-4333-8333-333333333333",
          passengerFullName: "Nguyen Van C",
          verificationLevel: "EMAIL_OTP",
          identityType: "CCCD",
          idNumberLast4: "8901",
          reviewStatus: "PENDING",
          hasPhotoFront: true,
          hasPhotoBack: true,
        },
      ]),
    })

    render(
      <I18nProvider>
        <IdentityReviewPanel />
      </I18nProvider>,
    )

    expect(await screen.findByText("Nguyen Van C")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Duyệt" })).toBeTruthy()
    expect(screen.getByRole("button", { name: "Từ chối" })).toBeTruthy()
    expect(screen.getByRole("button", { name: "Xem mặt trước" })).toBeTruthy()
    expect(screen.getByRole("button", { name: "Xem mặt sau" })).toBeTruthy()
  })
})
