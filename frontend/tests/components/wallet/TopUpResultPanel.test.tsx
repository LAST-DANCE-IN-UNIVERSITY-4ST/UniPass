import { render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { TopUpResultPanel } from "../../../src/features/wallet/components/TopUpResultPanel"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const RETURN_QUERY = "app_trans_id=261110_abc"
vi.mock("next/navigation", () => ({
  useSearchParams: () => new URLSearchParams(RETURN_QUERY),
  useRouter: () => ({ push: vi.fn(), replace: vi.fn() }),
}))

const ACCOUNT_ID = "acc-1"
// What the public return check answers (UNI-80 G6): no payment id, no wallet id.
function returned(status: string) {
  return {
    amountVnd: 50000,
    status,
    appTransId: "261110_abc",
    expiresAt: "2026-11-10T00:15:00Z",
    paidAt: status === "SUCCEEDED" ? "2026-11-10T00:07:00Z" : null,
    sandbox: true,
  }
}

describe("TopUpResultPanel (UNI-79 S6, UNI-83)", () => {
  it("shows success only from the server's SUCCEEDED answer, with the amount, the balance and a short code", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      [`GET /api/v1/payments/zalopay/return?${RETURN_QUERY}`]: ok(returned("SUCCEEDED")),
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

    expect(await screen.findByText("Nạp tiền thành công")).toBeTruthy()
    expect(screen.getByText("+50.000đ")).toBeTruthy()
    expect(await screen.findByText("150.000đ")).toBeTruthy()
    expect(screen.getByText("261110-ABC")).toBeTruthy()
    expect(screen.queryByText("261110_abc")).toBeNull()
    expect(screen.getByText(/Giao dịch thử nghiệm/)).toBeTruthy()
    expect(calls[0].url).toContain("/payments/zalopay/return?")
  })

  it("says the wallet was not credited when the payment failed, and offers a new code", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/payments/zalopay/return?${RETURN_QUERY}`]: ok(returned("FAILED")) })
    render(<TopUpResultPanel />)

    expect(await screen.findByText("Nạp tiền không thành công")).toBeTruthy()
    expect(screen.getByText(/Ví của bạn chưa được cộng tiền/)).toBeTruthy()
    expect(screen.getByRole("button", { name: "Tạo mã mới" })).toBeTruthy()
  })

  it("UNI-83 a pending order shows the amount, a short code and a Check again button, and no receipt", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/payments/zalopay/return?${RETURN_QUERY}`]: ok(returned("PENDING")) })
    render(<TopUpResultPanel />)

    expect(await screen.findByText("Đang xác nhận thanh toán")).toBeTruthy()
    expect(screen.getByText("50.000đ")).toBeTruthy()
    expect(screen.getByText("261110-ABC")).toBeTruthy()
    expect(screen.getByRole("button", { name: /Kiểm tra lại/ })).toBeTruthy()
    expect(screen.queryByRole("button", { name: "Xem biên lai" })).toBeNull()
  })
})
