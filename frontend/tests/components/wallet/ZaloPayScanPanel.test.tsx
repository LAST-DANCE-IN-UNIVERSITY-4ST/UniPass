import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { ZaloPayScanPanel } from "../../../src/features/wallet/components/ZaloPayScanPanel"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const ACCOUNT_ID = "acc-1"
const CODE = "261112_0b1d1a522b864e0e9a380f4f6d9b2a11"
const QUERY = `app_trans_id=${CODE}`
const ORDER_URL = "https://qcgateway.zalopay.vn/openinapp?order=abc"
const BALANCE = {
  transitAccountId: ACCOUNT_ID,
  balanceVnd: 250000,
  overdraftLimitVnd: 0,
  updatedAt: "2026-11-12T02:07:00Z",
  ledgerEntryId: null,
}

function returned(status: string) {
  return {
    status,
    amountVnd: 100000,
    appTransId: CODE,
    expiresAt: "2099-01-01T00:00:00Z",
    paidAt: status === "SUCCEEDED" ? "2026-11-12T02:07:00Z" : null,
    sandbox: true,
  }
}

function renderPanel(expiresAt = "2099-01-01T00:00:00Z") {
  const onRestart = vi.fn()
  const onBack = vi.fn()
  const onCredited = vi.fn()
  render(
    <ZaloPayScanPanel
      orderUrl={ORDER_URL}
      appTransId={CODE}
      amountVnd={100000}
      expiresAt={expiresAt}
      sandbox
      onRestart={onRestart}
      onBack={onBack}
      onCredited={onCredited}
    />,
  )
  return { onRestart, onBack, onCredited }
}

describe("ZaloPayScanPanel (UNI-83 U4)", () => {
  it("U4 while waiting it shows the QR, the amount and a countdown, and offers no cancel button", async () => {
    setCsrfCookie()
    installFakeApi({})
    renderPanel()

    expect(screen.getByText("100.000đ")).toBeTruthy()
    expect(screen.getByRole("timer")).toBeTruthy()
    expect(screen.getByText("Đang chờ thanh toán...")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Tôi đã thanh toán" })).toBeTruthy()
    expect(screen.queryByRole("button", { name: /Huỷ|Hủy/ })).toBeNull()
    expect(screen.queryByText(CODE)).toBeNull()
  })

  it("U4 'I have paid' asks the server at once, and a SUCCEEDED answer shows the success screen with no QR", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      [`GET /api/v1/payments/zalopay/return?${QUERY}&fresh=true`]: ok(returned("SUCCEEDED")),
      "GET /api/v1/transit-accounts/mine": ok({ transitAccountId: ACCOUNT_ID, accountType: "STORED_VALUE", status: "ACTIVE" }),
      [`GET /api/v1/wallets/${ACCOUNT_ID}/balance`]: ok(BALANCE),
    })
    const { onCredited } = renderPanel()

    fireEvent.click(screen.getByRole("button", { name: "Tôi đã thanh toán" }))

    expect(await screen.findByText("Nạp tiền thành công")).toBeTruthy()
    expect(await screen.findByText("250.000đ")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Xem biên lai" })).toBeTruthy()
    expect(screen.queryByRole("timer")).toBeNull()
    expect(calls.some((call) => call.url.endsWith("&fresh=true"))).toBe(true)
    await waitFor(() => expect(onCredited).toHaveBeenCalledTimes(1))
  })

  it("U4 'I have paid' with the order still PENDING says no payment was seen yet and keeps the QR", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/payments/zalopay/return?${QUERY}&fresh=true`]: ok(returned("PENDING")) })
    renderPanel()

    fireEvent.click(screen.getByRole("button", { name: "Tôi đã thanh toán" }))

    expect(await screen.findByText("Chưa thấy thanh toán. Thử lại sau vài giây.")).toBeTruthy()
    expect(screen.getByRole("timer")).toBeTruthy()
  })

  it("U4 a FAILED answer shows the failure screen and 'Create a new code' asks the parent for the same amount", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/payments/zalopay/return?${QUERY}&fresh=true`]: ok(returned("FAILED")) })
    const { onRestart } = renderPanel()

    fireEvent.click(screen.getByRole("button", { name: "Tôi đã thanh toán" }))
    expect(await screen.findByText("Nạp tiền không thành công")).toBeTruthy()
    fireEvent.click(screen.getByRole("button", { name: "Tạo mã mới" }))

    expect(onRestart).toHaveBeenCalledWith(100000)
    expect(screen.queryByRole("timer")).toBeNull()
  })

  it("U4 an order past its time shows 'QR code expired' with a new code button and no QR", async () => {
    setCsrfCookie()
    installFakeApi({ [`GET /api/v1/payments/zalopay/return?${QUERY}`]: ok(returned("PENDING")) })
    renderPanel("2000-01-01T00:00:00Z")

    expect(await screen.findByText("Mã QR đã hết hạn")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Tạo mã mới" })).toBeTruthy()
    expect(screen.queryByRole("timer")).toBeNull()
  })
})
