import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { MyCardView } from "../../../src/features/card/components/MyCardView"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

vi.mock("qrcode.react", () => ({
  QRCodeSVG: ({ value }: { value: string }) => <div data-testid="qr-value">{value}</div>,
}))

const ACCOUNT = { transitAccountId: "acc-1", accountType: "STORED_VALUE", status: "ACTIVE" }
const ACTIVE_CARD = {
  fareMediumId: "fm-1",
  transitAccountId: "acc-1",
  mediumType: "APP_QR",
  status: "ACTIVE",
  tokenLast4: "5a6b",
  issuedAt: "2026-11-02T00:00:00Z",
}
const QR = { fareMediumId: "fm-1", qrCode: "UP1.fm-1.1793000000.Zm9v", issuedAt: "2026-11-02T00:00:00Z", expiresAt: "2026-11-02T00:00:30Z" }

describe("MyCardView", () => {
  it("T11 with no card yet, activating calls app-qr with my own transitAccountId", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok(ACCOUNT),
      "GET /api/v1/fare-media/mine": ok([]),
      "POST /api/v1/fare-media/app-qr": ok(ACTIVE_CARD),
    })
    render(<MyCardView />)

    await waitFor(() => screen.getByRole("button", { name: "Tạo thẻ ảo" }))
    fireEvent.click(screen.getByRole("button", { name: "Tạo thẻ ảo" }))

    await waitFor(() => expect(calls.find((call) => call.url.endsWith("/app-qr"))?.body).toEqual({ transitAccountId: "acc-1" }))
  })

  it("T12 with an active virtual card, draws the QR from exactly the server's string", async () => {
    installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok(ACCOUNT),
      "GET /api/v1/fare-media/mine": ok([ACTIVE_CARD]),
      "GET /api/v1/fare-media/fm-1/qr": ok(QR),
    })
    render(<MyCardView />)

    await waitFor(() => expect(screen.getByTestId("qr-value").textContent).toBe("UP1.fm-1.1793000000.Zm9v"))
  })

  it("T13 fetches a fresh QR again after 30 seconds", async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true })
    const calls = installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok(ACCOUNT),
      "GET /api/v1/fare-media/mine": ok([ACTIVE_CARD]),
      "GET /api/v1/fare-media/fm-1/qr": ok(QR),
    })
    render(<MyCardView />)
    await waitFor(() => screen.getByTestId("qr-value"))

    await vi.advanceTimersByTimeAsync(30_000)

    const qrCalls = calls.filter((call) => call.url.endsWith("/fare-media/fm-1/qr"))
    expect(qrCalls.length).toBeGreaterThanOrEqual(2)
  })
})
