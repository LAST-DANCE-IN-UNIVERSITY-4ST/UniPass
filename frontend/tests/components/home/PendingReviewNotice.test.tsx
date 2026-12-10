import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import type React from "react"
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest"
import { EntitlementRegistrationDone } from "../../../src/features/home/components/EntitlementRegistrationDone"
import { PendingPurchaseNotice } from "../../../src/features/tickets/components/PendingPurchaseNotice"
import { PendingReviewNotice } from "../../../src/features/tickets/components/PendingReviewNotice"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import type { EntitlementApplicationDto } from "../../../src/types/entitlement"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

// UNI-97 SPECS 4.16 Q112, Q131: a filed application is a short notice; its details open only from the eye button.
const PENDING: EntitlementApplicationDto = {
  passengerEntitlementId: "11111111-1111-4111-8111-111111111111",
  passengerId: "22222222-2222-4222-8222-222222222222",
  passengerFullName: "TRAN VAN MINH",
  entitlementCode: "PRIORITY_STUDENT",
  entitlementClass: "PRIORITY",
  approvalStatus: "PENDING",
  validFrom: "2026-12-10",
  sourceChannel: "APP",
  evidenceFiles: [],
}

const IDENTITY_ROUTE = "GET /api/v1/passengers/me/identity/history"
const IDENTITY = [
  { passengerIdentityId: 1, identityType: "CCCD", idNumberLast4: "4567", reviewStatus: "APPROVED", hasPhotoFront: false, hasPhotoBack: false },
]

// The app always has the i18n provider; without it the translate function changes on every render and the image loader loops.
function show(ui: React.ReactElement) {
  return render(<I18nProvider>{ui}</I18nProvider>)
}

describe("filed application notices", () => {
  beforeEach(() => {
    vi.stubEnv("NEXT_PUBLIC_API_BASE_PATH", "/api/v1")
    setCsrfCookie()
    installFakeApi({ [IDENTITY_ROUTE]: ok(IDENTITY) })
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.unstubAllEnvs()
  })

  it("T-DR6 the waiting notice has the home button and no submit button, and shows no detail until the eye is pressed", () => {
    const onLeave = vi.fn()
    show(<PendingReviewNotice application={PENDING} onLeave={onLeave} />)

    expect(screen.getByText("Hồ sơ đang chờ duyệt")).toBeTruthy()
    expect(screen.queryByRole("button", { name: /Nộp hồ sơ/ })).toBeNull()
    expect(screen.queryByText("•••• 4567")).toBeNull()
    fireEvent.click(screen.getByRole("button", { name: "Về trang chủ" }))

    expect(onLeave).toHaveBeenCalledTimes(1)
  })

  it("T-DR6 the eye button opens the filed application with the real status of the citizen ID", async () => {
    show(<PendingReviewNotice application={PENDING} onLeave={vi.fn()} />)

    fireEvent.click(screen.getByRole("button", { name: "Xem hồ sơ đã nộp" }))

    expect(await screen.findByText("•••• 4567")).toBeTruthy()
    // The application waits, the citizen ID was approved by eKYC: two different statuses, never one implied by the other.
    await waitFor(() => {
      expect(screen.getByText("Chờ duyệt")).toBeTruthy()
      expect(screen.getByText("Đã duyệt")).toBeTruthy()
    })
  })

  it("T-DR6 the registration screen of a filed application is the waiting notice: no submit, a home button", () => {
    show(<EntitlementRegistrationDone applications={[PENDING]} onLeave={vi.fn()} />)

    expect(screen.getByText("Hồ sơ đang chờ duyệt")).toBeTruthy()
    expect(screen.queryByRole("button", { name: /Nộp hồ sơ/ })).toBeNull()
    expect(screen.getByRole("button", { name: "Về trang chủ" })).toBeTruthy()
  })

  it("T-PN2 the purchase notice has the eye button and says nothing about a refund", () => {
    show(<PendingPurchaseNotice application={PENDING} />)

    expect(screen.getByRole("button", { name: "Xem hồ sơ đã nộp" })).toBeTruthy()
    expect(screen.queryByText(/hoàn/)).toBeNull()
  })
})
