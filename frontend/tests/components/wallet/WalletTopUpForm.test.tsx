import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { WalletTopUpForm } from "../../../src/features/wallet/components/WalletTopUpForm"
import { fail, installFakeApi, ok, setCsrfCookie, typeOtp, type RecordedCall } from "../../support/fakeApi"

const ACCOUNT_ID = "acc-1"
// The gateway request the server returns (UNI-79 Q11): PENDING with the signed address; the wallet is not credited yet.
const TOPUP_REQUEST = {
  paymentId: "pay-1",
  transitAccountId: ACCOUNT_ID,
  amountVnd: 50000,
  status: "PENDING",
  paymentUrl: "about:blank#gateway",
  expiresAt: "2026-11-10T00:15:00Z",
  createdAt: "2026-11-10T00:00:00Z",
  sandbox: true,
}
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
  return calls.filter((c) => c.url.endsWith("/top-up-requests"))
}

function topUpSubmitButton() {
  return latest(screen.getAllByRole("button", { name: /^(Nạp tiền|Xác nhận và nạp )/ }))
}

async function submitAmountAndPin(amount: string, pin = PIN) {
  fillAmount(amount)
  fireEvent.click(topUpSubmitButton())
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
      [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up-requests`]: ok(TOPUP_REQUEST),
    })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="GATEWAY_SANDBOX" />)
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
      [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up-requests`]: [fail(400, "Mã PIN không đúng"), ok(TOPUP_REQUEST)],
    })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="GATEWAY_SANDBOX" />)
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

  it("a different amount after a failed attempt uses a different Idempotency-Key", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET),
      [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up-requests`]: [fail(400, "Mã PIN không đúng"), ok(TOPUP_REQUEST)],
    })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="GATEWAY_SANDBOX" />)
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
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="GATEWAY_SANDBOX" />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    fillAmount("10500")
    fireEvent.click(topUpSubmitButton())

    await screen.findByText("Số tiền nạp phải là bội số của 1.000đ")
    expect(topUpCallsOf(calls)).toHaveLength(0)
  })

  it("the top-up form does not label the payment as simulated money", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET) })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="GATEWAY_SANDBOX" />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    expect(screen.queryByText(/SANDBOX|giả lập/)).toBeNull()
  })

  it("UNI-80 Q18 does not say the money is simulated when the channel is the live gateway", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET) })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="GATEWAY_LIVE" />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    expect(screen.queryByText(/SANDBOX/)).toBeNull()
  })

  it("UNI-80 Q18 shows no amount form when no top-up channel is available", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET) })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="NONE" />)

    expect(await screen.findByText("Nạp tiền hiện chưa khả dụng. Vui lòng thử lại sau.")).toBeTruthy()
    expect(screen.queryByPlaceholderText("Nhập số tiền cần nạp")).toBeNull()
  })

  it("UNI-80 Q18 the demo channel credits at once through the direct endpoint and never asks the gateway", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET),
      [`POST /api/v1/wallets/${ACCOUNT_ID}/top-up`]: ok({
        transitAccountId: ACCOUNT_ID,
        balanceVnd: 50000,
        openHoldVnd: 0,
        postedAmountVnd: 50000,
        overdraftLimitVnd: 0,
        updatedAt: "2026-11-11T03:00:00Z",
        ledgerEntryId: 7,
      }),
    })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="DIRECT_DEMO" />)
    await screen.findByPlaceholderText("Nhập số tiền cần nạp")

    await submitAmountAndPin("50000")

    await waitFor(() => expect(calls.some((c) => c.url.endsWith("/top-up"))).toBe(true))
    expect(calls.some((c) => c.url.endsWith("/top-up-requests"))).toBe(false)
  })

  it("UNI-80 Q6 U7 a quick amount fills the field and the PIN step still confirms it", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok(PIN_SET) })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="GATEWAY_SANDBOX" />)
    const input = (await screen.findByPlaceholderText("Nhập số tiền cần nạp")) as HTMLInputElement

    fireEvent.click(screen.getByRole("button", { name: "100.000đ" }))

    await waitFor(() => expect(input.value).toBe("100,000"))
    expect(screen.queryByText("Xác nhận bằng mã PIN")).toBeNull()
  })

  it("prompts to set up a PIN first when none is set yet, instead of showing the amount form", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/wallets/${ACCOUNT_ID}/pin`]: ok({ pinSet: false, lockedUntil: null }) })
    render(<WalletTopUpForm transitAccountId={ACCOUNT_ID} channel="GATEWAY_SANDBOX" />)

    await screen.findByText("Bạn cần thiết lập mã PIN trước khi nạp tiền")
    expect(screen.queryByPlaceholderText("Nhập số tiền cần nạp")).toBeNull()
  })
})
