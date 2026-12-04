import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { BuyTicketFlow } from "../../../src/features/tickets/components/BuyTicketFlow"
import { fail, installFakeApi, networkError, ok, setCsrfCookie, typeOtp } from "../../support/fakeApi"
import type { EntitlementApplicationDto } from "../../../src/types/entitlement"

const ACCOUNT = { transitAccountId: "acc-1", accountType: "STORED_VALUE", status: "ACTIVE" }
const IDENTITY_APPROVED = {
  verificationLevel: "CCCD_VERIFIED",
  verifiedEnoughForEntitlement: true,
  reviewStatus: "APPROVED",
}
const ORDER = {
  ticketOrderId: "o-1",
  orderNo: "TO-202611-000001",
  status: "AWAITING_PAYMENT",
  subtotalVnd: 500000,
  discountVnd: 0,
  totalAmountVnd: 500000,
  paidAmountVnd: 0,
  lines: [{ lineNo: 1, productCode: "MULTI_MONTH", quantity: 1, riderClass: "STANDARD", unitPriceVnd: 500000, lineAmountVnd: 500000 }],
  placedAt: "2026-11-02T00:00:00Z",
}
const ORDER_DISCOUNTED = {
  ...ORDER,
  discountVnd: 250000,
  totalAmountVnd: 250000,
  lines: [{ ...ORDER.lines[0], riderClass: "PRIORITY", unitPriceVnd: 250000, lineAmountVnd: 250000 }],
}

const approvedStudent: EntitlementApplicationDto = {
  passengerEntitlementId: "e-1",
  passengerId: "p-1",
  entitlementCode: "PRIORITY_STUDENT",
  entitlementClass: "PRIORITY",
  approvalStatus: "APPROVED",
  validFrom: "2026-01-01",
  sourceChannel: "APP",
  evidenceFiles: [{ evidenceId: 1, documentType: "FACE_PHOTO", sha256: "x", uploadedAt: "2026-01-01" }],
}

function basePurchaseRoutes(overrides: Record<string, ReturnType<typeof ok>> = {}) {
  return {
    "GET /api/v1/transit-accounts/mine": ok(ACCOUNT),
    "GET /api/v1/passengers/me/identity": ok(IDENTITY_APPROVED),
    "GET /api/v1/passengers/me/entitlements": ok([]),
    "GET /api/v1/wallets/acc-1/pin": ok({ pinSet: true, lockedUntil: null }),
    "GET /api/v1/fares/legal-basis": ok([]),
    ...overrides,
  }
}

async function pickMonthlyAndPassBenefit() {
  await waitFor(() => screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
  fireEvent.click(screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
  const benefitContinue = await screen.findByRole("button", { name: "Tiếp tục" }, { timeout: 5000 })
  fireEvent.click(benefitContinue)
}

async function waitForOrderSummary() {
  await waitFor(() => screen.getByText("Xác nhận đơn hàng"), { timeout: 5000 })
}

describe("BuyTicketFlow", () => {
  const price = (vnd: number) => new RegExp(`${vnd.toLocaleString("vi-VN")}\\s*đ`)
  it("T7 picking Vé tháng liên thông and continuing places an order for MULTI_MONTH on my own account", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      ...basePurchaseRoutes(),
      "POST /api/v1/ticket-orders": ok(ORDER),
    })
    render(<BuyTicketFlow />)

    await pickMonthlyAndPassBenefit()

    await waitForOrderSummary()
    const placed = calls.find((call) => call.url.endsWith("/ticket-orders"))
    expect(placed?.body).toEqual({ transitAccountId: "acc-1", lines: [{ productCode: "MULTI_MONTH", quantity: 1 }] })
  })

  it("express checkout when APPROVED concession has face (no stepper)", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      ...basePurchaseRoutes({ "GET /api/v1/passengers/me/entitlements": ok([approvedStudent]) }),
      "POST /api/v1/ticket-orders": ok(ORDER_DISCOUNTED),
    })
    render(<BuyTicketFlow />)

    await waitFor(() => expect(calls.some((c) => c.method === "POST" && c.url.endsWith("/ticket-orders"))).toBe(true))
    await waitForOrderSummary()
    expect(screen.queryByText("Chọn loại vé")).toBeNull()
    expect(screen.getByText("Miễn giảm đã được áp dụng")).toBeTruthy()
    await waitFor(() => expect(screen.getAllByText(price(250_000)).length).toBeGreaterThan(0))
  }, 15_000)

  it("FREE holder sees the no-ticket screen with links to the QR code and trips, and no order is placed", async () => {
    setCsrfCookie()
    const freeElderly: EntitlementApplicationDto = {
      ...approvedStudent,
      passengerEntitlementId: "e-free",
      entitlementCode: "FREE_ELDERLY",
      entitlementClass: "FREE",
      validTo: "2099-12-31",
    }
    const calls = installFakeApi(
      basePurchaseRoutes({ "GET /api/v1/passengers/me/entitlements": ok([freeElderly]) }),
    )
    render(<BuyTicketFlow />)

    await screen.findByText("Bạn được miễn tiền vé", undefined, { timeout: 5000 })
    expect(screen.queryByRole("button", { name: "Xem giá và tiếp tục" })).toBeNull()
    expect(screen.getByRole("link", { name: /Xem chuyến đi của tôi/ }).getAttribute("href")).toBe("/trips")
    expect(screen.getByRole("link", { name: /Mở mã QR đi xe/ }).getAttribute("href")).toBe("/tickets")
    expect(calls.some((c) => c.method === "POST" && c.url.endsWith("/ticket-orders"))).toBe(false)
  }, 15_000)

  it("PENDING FREE application keeps the ticket picker and shows the waiting warning", async () => {
    setCsrfCookie()
    const pendingFree: EntitlementApplicationDto = {
      ...approvedStudent,
      passengerEntitlementId: "e-pending",
      entitlementCode: "FREE_POOR",
      entitlementClass: "FREE",
      approvalStatus: "PENDING",
    }
    installFakeApi(basePurchaseRoutes({ "GET /api/v1/passengers/me/entitlements": ok([pendingFree]) }))
    render(<BuyTicketFlow />)

    await screen.findByText("Hồ sơ miễn phí của bạn đang chờ duyệt", undefined, { timeout: 5000 })
    expect(screen.getByRole("button", { name: "Xem giá và tiếp tục" })).toBeTruthy()
  }, 15_000)

  it("T8 the order summary shows the server-fixed price, not a client computation", async () => {
    setCsrfCookie()
    installFakeApi({
      ...basePurchaseRoutes(),
      "POST /api/v1/ticket-orders": ok(ORDER),
    })
    render(<BuyTicketFlow />)
    await pickMonthlyAndPassBenefit()
    await waitForOrderSummary()

    await waitFor(() => expect(screen.getAllByText(price(500_000)).length).toBeGreaterThan(0))
  }, 15_000)

  it("T9 paying shows the issued ticket number and the amount actually paid", async () => {
    setCsrfCookie()
    installFakeApi({
      ...basePurchaseRoutes(),
      "POST /api/v1/ticket-orders": ok(ORDER),
      "POST /api/v1/ticket-orders/o-1/payments": ok({
        order: { ...ORDER, status: "ISSUED" },
        tickets: [{ passengerTicketId: "t-1", ticketNo: "TK-202611-0000001", productCode: "MULTI_MONTH", riderClass: "STANDARD", pricePaidVnd: 500000, status: "ISSUED", purchasedAt: "2026-11-02T00:00:00Z" }],
      }),
    })
    render(<BuyTicketFlow />)
    await pickMonthlyAndPassBenefit()
    await waitForOrderSummary()
    await waitFor(() => screen.getByRole("button", { name: "Thanh toán bằng ví" }))
    typeOtp(document.body, "123456")

    fireEvent.click(screen.getByRole("button", { name: "Thanh toán bằng ví" }))

    await waitFor(() => screen.getByText("TK-202611-0000001"))
    expect(screen.getAllByText(price(500_000)).length).toBeGreaterThan(0)
  }, 15_000)

  it("T10 an insufficient-balance payment shows the error and a link to /wallet", async () => {
    setCsrfCookie()
    installFakeApi({
      ...basePurchaseRoutes(),
      "POST /api/v1/ticket-orders": ok(ORDER),
      "POST /api/v1/ticket-orders/o-1/payments": fail(422, "Số dư ví không đủ để giữ tiền/thanh toán cước"),
    })
    render(<BuyTicketFlow />)
    await pickMonthlyAndPassBenefit()
    await waitForOrderSummary()
    await waitFor(() => screen.getByRole("button", { name: "Thanh toán bằng ví" }))
    typeOtp(document.body, "123456")

    fireEvent.click(screen.getByRole("button", { name: "Thanh toán bằng ví" }))

    await waitFor(() => expect(screen.getByRole("link", { name: "Nạp tiền vào ví" }).getAttribute("href")).toBe("/wallet"))
  }, 15_000)

  it("T17 retrying after a network error reuses the same Idempotency-Key (auto-review round 1 R1, round 2 N1)", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      ...basePurchaseRoutes(),
      "POST /api/v1/ticket-orders": [networkError, ok(ORDER)],
    })
    render(<BuyTicketFlow />)
    await pickMonthlyAndPassBenefit()
    await waitFor(() => expect(calls.filter((call) => call.url.endsWith("/ticket-orders"))).toHaveLength(1))
    fireEvent.click(screen.getByRole("button", { name: "Tải lại" }))
    await waitForOrderSummary()

    const attempts = calls.filter((call) => call.url.endsWith("/ticket-orders"))
    expect(attempts).toHaveLength(2)
    expect(attempts[1].headers["Idempotency-Key"]).toBe(attempts[0].headers["Idempotency-Key"])
  })
})