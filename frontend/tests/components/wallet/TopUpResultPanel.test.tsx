import { render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { TopUpResultPanel } from "../../../src/features/wallet/components/TopUpResultPanel"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const RETURN_QUERY = "vnp_TxnRef=abc&vnp_ResponseCode=00&vnp_SecureHash=sig"
vi.mock("next/navigation", () => ({ useSearchParams: () => new URLSearchParams(RETURN_QUERY) }))

const ACCOUNT_ID = "acc-1"
function request(status: string) {
  return {
    paymentId: "pay-1",
    transitAccountId: ACCOUNT_ID,
    amountVnd: 50000,
    status,
    expiresAt: "2026-11-10T00:15:00Z",
    createdAt: "2026-11-10T00:00:00Z",
    sandbox: true,
  }
}

describe("TopUpResultPanel (UNI-79 S6)", () => {
  it("shows success only from the server's SUCCEEDED answer and marks the money as simulated", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      [`GET /api/v1/payments/vnpay/return?${RETURN_QUERY}`]: ok(request("SUCCEEDED")),
      [`GET /api/v1/wallets/${ACCOUNT_ID}/balance`]: ok({
        transitAccountId: ACCOUNT_ID,
        balanceVnd: 150000,
        overdraftLimitVnd: 0,
        updatedAt: "2026-11-10T00:01:00Z",
        ledgerEntryId: 9,
      }),
    })
    render(<TopUpResultPanel />)

    expect(await screen.findByText(/thành công/)).toBeTruthy()
    expect(screen.getByText(/SANDBOX: giao dịch thử nghiệm/)).toBeTruthy()
    expect(calls[0].url).toContain("/payments/vnpay/return?")
  })

  it("says the wallet was not credited when the payment failed", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/payments/vnpay/return?${RETURN_QUERY}`]: ok(request("FAILED")) })
    render(<TopUpResultPanel />)

    expect(await screen.findByText("Thanh toán không thành công, ví chưa được cộng tiền")).toBeTruthy()
  })
})
