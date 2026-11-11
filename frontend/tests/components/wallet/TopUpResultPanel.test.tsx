import { render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { TopUpResultPanel } from "../../../src/features/wallet/components/TopUpResultPanel"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const RETURN_QUERY = "app_trans_id=261110_abc"
vi.mock("next/navigation", () => ({ useSearchParams: () => new URLSearchParams(RETURN_QUERY) }))

const ACCOUNT_ID = "acc-1"
// What the public return check answers (UNI-80 G6): no payment id, no wallet id.
function request(status: string) {
  return {
    amountVnd: 50000,
    status,
    appTransId: "261110_abc",
    expiresAt: "2026-11-10T00:15:00Z",
    sandbox: true,
  }
}

describe("TopUpResultPanel (UNI-79 S6)", () => {
  it("shows success only from the server's SUCCEEDED answer and marks the money as simulated", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      [`GET /api/v1/payments/zalopay/return?${RETURN_QUERY}`]: ok(request("SUCCEEDED")),
      "GET /api/v1/transit-accounts/mine": ok({ transitAccountId: ACCOUNT_ID, accountType: "STORED_VALUE", status: "ACTIVE" }),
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
    expect(screen.getByText(/SANDBOX: tiền giả lập qua cổng ZaloPay, không phải tiền thật/)).toBeTruthy()
    expect(calls[0].url).toContain("/payments/zalopay/return?")
  })

  it("says the wallet was not credited when the payment failed", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/payments/zalopay/return?${RETURN_QUERY}`]: ok(request("FAILED")) })
    render(<TopUpResultPanel />)

    expect(await screen.findByText("Thanh toán không thành công, ví chưa được cộng tiền")).toBeTruthy()
  })

  it("UNI-80 Q6 a pending order shows the amount, the order code, the deadline and a Check again button", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/payments/zalopay/return?${RETURN_QUERY}`]: ok(request("PENDING")) })
    render(<TopUpResultPanel />)

    expect(await screen.findByText("Đang chờ cổng thanh toán xác nhận")).toBeTruthy()
    expect(screen.getByText("261110_abc")).toBeTruthy()
    expect(screen.getByText("50.000đ")).toBeTruthy()
    expect(screen.getByText("Hạn thanh toán")).toBeTruthy()
    expect(screen.getByRole("button", { name: /Kiểm tra lại/ })).toBeTruthy()
  })
})
