import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { WalletTopUpForm } from "../../../src/features/wallet/components/WalletTopUpForm"
import { installFakeApi, networkError, ok, setCsrfCookie } from "../../support/fakeApi"

const ACCOUNT_ID = "acc-1"
const BALANCE = { transitAccountId: ACCOUNT_ID, balanceVnd: 150000, overdraftLimitVnd: 0, updatedAt: "2026-11-05T00:00:00Z", ledgerEntryId: 9 }

function fillAmount(value: string) {
  const input = screen.getByPlaceholderText("Nhập số tiền cần nạp")
  fireEvent.change(input, { target: { value } })
}

describe("WalletTopUpForm", () => {
  it("submits the amount with a non-blank Idempotency-Key header", async () => {
    setCsrfCookie()
    const calls = installFakeApi({ [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up`]: ok(BALANCE) })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)

    fillAmount("50000")
    fireEvent.click(screen.getByRole("button", { name: "Nạp tiền" }))

    await waitFor(() => expect(calls).toHaveLength(1))
    expect(calls[0].body).toEqual({ amountVnd: 50000 })
    expect(calls[0].headers["Idempotency-Key"]).toBeTruthy()
  })

  it("retrying the same amount after a dropped response reuses the same Idempotency-Key, not a fresh one (auto-review F1)", async () => {
    setCsrfCookie()
    const calls = installFakeApi({ [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up`]: [networkError, ok(BALANCE)] })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)

    fillAmount("50000")
    fireEvent.click(screen.getByRole("button", { name: "Nạp tiền" }))
    await waitFor(() => expect(calls).toHaveLength(1))

    fireEvent.click(screen.getByRole("button", { name: "Nạp tiền" }))
    await waitFor(() => expect(calls).toHaveLength(2))

    expect(calls[1].headers["Idempotency-Key"]).toEqual(calls[0].headers["Idempotency-Key"])
  })

  it("a different amount after a successful top-up uses a different Idempotency-Key", async () => {
    setCsrfCookie()
    const calls = installFakeApi({ [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up`]: [ok(BALANCE), ok(BALANCE)] })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)

    fillAmount("50000")
    fireEvent.click(screen.getByRole("button", { name: "Nạp tiền" }))
    await waitFor(() => expect(calls).toHaveLength(1))

    fillAmount("90000")
    fireEvent.click(screen.getByRole("button", { name: "Nạp tiền" }))
    await waitFor(() => expect(calls).toHaveLength(2))

    expect(calls[1].headers["Idempotency-Key"]).not.toEqual(calls[0].headers["Idempotency-Key"])
  })
})
