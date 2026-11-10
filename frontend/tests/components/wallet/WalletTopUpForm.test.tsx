import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { WalletTopUpForm } from "../../../src/features/wallet/components/WalletTopUpForm"
import { formatVnd } from "../../../src/features/wallet/lib/ledgerLabel"
import { fail, installFakeApi, ok, setCsrfCookie, typeOtp, type RecordedCall } from "../../support/fakeApi"

const ACCOUNT_ID = "acc-1"
const BALANCE = { transitAccountId: ACCOUNT_ID, balanceVnd: 150000, overdraftLimitVnd: 0, updatedAt: "2026-11-05T00:00:00Z", ledgerEntryId: 9 }
const PIN_SET = { pinSet: true, lockedUntil: null }
const PIN = "135790"

function fillAmount(value: string) {
  const input = screen.getByPlaceholderText("Nhập số tiền cần nạp")
  fireEvent.change(input, { target: { value } })
}

// jsdom never fires a real `transitionend`, so an antd Modal closed by a previous attempt can still linger in the DOM
// (mid "closing") when a new one opens. Always act on the most recently opened modal: its elements are the last
// ones of their kind in document order.
function latest<T extends HTMLElement>(elements: T[]): T {
  return elements[elements.length - 1]
}

/** The top-up calls recorded so far; recomputed fresh on every read, never a stale snapshot. */
function topUpCallsOf(calls: RecordedCall[]): RecordedCall[] {
  return calls.filter((c) => c.url.endsWith("/top-up"))
}

async function submitAmountAndPin(amount: string, pin = PIN) {
  fillAmount(amount)
  fireEvent.click(latest(screen.getAllByRole("button", { name: "Nạp tiền" })))
  await screen.findByText("Xác nhận bằng mã PIN")
  const otpGroup = latest(Array.from(document.querySelectorAll<HTMLElement>(".ant-otp")))
  typeOtp(otpGroup.parentElement ?? document.body, pin)
  await waitFor(() => {
    const confirmButton = latest(screen.getAllByRole("button", { name: "Xác nhận nạp tiền" }))
    expect((confirmButton as HTMLButtonElement).disabled).toBe(false)
  })
  fireEvent.click(latest(screen.getAllByRole("button", { name: "Xác nhận nạp tiền" })))
}

describe("WalletTopUpForm", () => {
  it("submits the amount and PIN with a non-blank Idempotency-Key header", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET),
      [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up`]: ok(BALANCE),
    })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    await submitAmountAndPin("50000")

    await waitFor(() => expect(topUpCallsOf(calls)).toHaveLength(1))
    const [call] = topUpCallsOf(calls)
    expect(call.body).toEqual({ amountVnd: 50000, pin: PIN })
    expect(call.headers["Idempotency-Key"]).toBeTruthy()
  })

  it("retrying the same amount after a wrong-PIN rejection reuses the same Idempotency-Key, not a fresh one (auto-review F1, UNI-72)", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET),
      [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up`]: [fail(400, "Mã PIN không đúng"), ok(BALANCE)],
    })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    await submitAmountAndPin("50000")
    await waitFor(() => expect(topUpCallsOf(calls)).toHaveLength(1))
    await screen.findByText("Mã PIN không đúng")

    typeOtp(document.body, PIN)
    fireEvent.click(latest(screen.getAllByRole("button", { name: "Xác nhận nạp tiền" })))
    await waitFor(() => expect(topUpCallsOf(calls)).toHaveLength(2))

    const [first, second] = topUpCallsOf(calls)
    expect(second.headers["Idempotency-Key"]).toEqual(first.headers["Idempotency-Key"])
  })

  it("a different amount after a successful top-up uses a different Idempotency-Key", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET),
      [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up`]: [ok(BALANCE), ok(BALANCE)],
    })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    await submitAmountAndPin("50000")
    await waitFor(() => expect(topUpCallsOf(calls)).toHaveLength(1))

    // jsdom never fires a real `transitionend`, so the first Modal's close animation may still be "in flight" (its
    // elements still in the DOM) when the second one opens; submitAmountAndPin always acts on the latest of each.
    await submitAmountAndPin("90000")
    await waitFor(() => expect(topUpCallsOf(calls)).toHaveLength(2))

    const [first, second] = topUpCallsOf(calls)
    expect(second.headers["Idempotency-Key"]).not.toEqual(first.headers["Idempotency-Key"])
  })

  it("refuses an amount that is not a multiple of 1,000 VND before calling the API", async () => {
    setCsrfCookie()
    const calls = installFakeApi({ [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET) })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    fillAmount("10500")
    fireEvent.click(screen.getByRole("button", { name: "Nạp tiền" }))

    await screen.findByText("Số tiền nạp phải là bội số của 1.000đ")
    expect(topUpCallsOf(calls)).toHaveLength(0)
  })

  it("the receipt shows the posted amount and the new balance from the response, not a sum made in the browser", async () => {
    setCsrfCookie()
    installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET),
      [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up`]: ok({
        ...BALANCE,
        postedAmountVnd: 50_000,
        balanceVnd: 150_000,
        openHoldVnd: 0,
        payerName: "Nguyễn Thị Lan",
        receiptEmail: "lan@wallet.test",
        receiptEmailed: true,
      }),
    })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    await submitAmountAndPin("50000")

    const added = formatVnd(50_000)
    const balance = formatVnd(150_000)
    expect(await screen.findByText("Giao dịch thành công")).toBeTruthy()
    expect(screen.getByText(`Đã nạp ${added}. Số dư mới ${balance}.`)).toBeTruthy()
    expect(screen.getByText("Miễn phí")).toBeTruthy()
    expect(screen.getByText("Nguyễn Thị Lan")).toBeTruthy()
    expect(screen.getByText("Đã gửi biên lai tới lan@wallet.test.")).toBeTruthy()
    expect(screen.queryByText(formatVnd(200_000))).toBeNull()
  })

  it("when the response has no posted amount, the receipt shows only the new balance", async () => {
    setCsrfCookie()
    installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET),
      [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up`]: ok({ ...BALANCE, postedAmountVnd: null, balanceVnd: 150_000 }),
    })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    await submitAmountAndPin("50000")

    expect(await screen.findByText(`Số dư mới ${formatVnd(150_000)}.`)).toBeTruthy()
    expect(screen.queryByText(/Đã nạp/)).toBeNull()
    expect(screen.queryByText(/Đã gửi biên lai/)).toBeNull()
  })

  it("prompts to set up a PIN first when none is set yet, instead of showing the amount form", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok({ pinSet: false, lockedUntil: null }) })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} onTopUp={vi.fn()} />)

    await screen.findByText("Bạn cần thiết lập mã PIN trước khi nạp tiền")
    expect(screen.queryByPlaceholderText("Nhập số tiền cần nạp")).toBeNull()
  })
})
