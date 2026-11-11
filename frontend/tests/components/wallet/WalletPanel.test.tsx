import { render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { WalletPanel } from "../../../src/features/wallet/components/WalletPanel"
import { formatVnd } from "../../../src/features/wallet/lib/ledgerLabel"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn(), push: vi.fn() }),
  useSearchParams: () => new URLSearchParams(""),
}))

const ACCOUNT_ID = "acc-1"

describe("WalletPanel", () => {
  it("shows the ledger balance and the open hold side by side, and does not subtract the hold again", async () => {
    setCsrfCookie()
    installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok({
        transitAccountId: ACCOUNT_ID,
        accountType: "STORED_VALUE",
        status: "ACTIVE",
      }),
      [`GET /api/v1/wallets/${ACCOUNT_ID}/balance`]: ok({
        transitAccountId: ACCOUNT_ID,
        balanceVnd: 88_000,
        openHoldVnd: 12_000,
        postedAmountVnd: null,
        overdraftLimitVnd: 0,
        updatedAt: "2026-11-07T02:00:00Z",
        ledgerEntryId: null,
        topUpChannel: "GATEWAY_SANDBOX",
      }),
      [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok({ pinSet: true, lockedUntil: null }),
      [`GET /api/v1/wallets/${ACCOUNT_ID}/ledger?page=0&size=10`]: ok({
        page: 0,
        size: 10,
        totalElements: 0,
        totalPages: 0,
        items: [],
      }),
    })

    render(
      <I18nProvider>
        <WalletPanel />
      </I18nProvider>,
    )

    expect(await screen.findByText(formatVnd(88_000))).toBeTruthy()
    expect(screen.getByText(/Đang tạm giữ/)).toBeTruthy()
    expect(screen.getByText(formatVnd(12_000))).toBeTruthy()
    expect(screen.getByText("Quên quẹt xuống thì khoản này không được hoàn.")).toBeTruthy()
    // 88_000 − 12_000 would be a second deduction. The balance is already net of the hold.
    expect(screen.queryByText(formatVnd(76_000))).toBeNull()
  })
})
