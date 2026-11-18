import { render, waitFor } from "@testing-library/react"
import { App } from "antd"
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

    const { container } = render(
      <I18nProvider>
        <App>
          <IdentityReviewPanel />
        </App>
      </I18nProvider>,
    )

    await waitFor(
      () => {
        expect(container.innerHTML.includes("Nguyen Van C")).toBe(true)
      },
      { timeout: 10_000 },
    )
    expect(container.innerHTML.includes("Duyệt")).toBe(true)
    expect(container.innerHTML.includes("Từ chối")).toBe(true)
    expect(container.innerHTML.includes("Xem ảnh CCCD")).toBe(true)
    expect(container.innerHTML.includes("Xem chi tiết")).toBe(true)
    expect(container.innerHTML.includes("Xem mặt trước")).toBe(false)
    expect(container.innerHTML.includes("Xem mặt sau")).toBe(false)
  }, 15_000)
})
