import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it } from "vitest"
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
    "GET /api/v1/passengers/me/identity/history": ok([
      {
        passengerIdentityId: 1,
        identityType: "CCCD",
        idNumberLast4: "0000",
        reviewStatus: "APPROVED",
        hasPhotoFront: true,
        hasPhotoBack: true,
      },
    ]),
    "GET /api/v1/passengers/me/entitlements": ok([]),
    "GET /api/v1/passenger-tickets/mine?page=0&size=20": ok({ items: [], total: 0, page: 0, size: 20 }),
    "GET /api/v1/wallets/acc-1/pin": ok({ pinSet: true, lockedUntil: null }),
    "GET /api/v1/fares/legal-basis": ok([]),
    ...overrides,
  }
}

async function passFaceStep() {
  const heading = await screen.findByText("Ảnh khuôn mặt", undefined, { timeout: 5000 })
  expect(heading).toBeTruthy()
  const input = document.querySelector<HTMLInputElement>("input[type=file]")
  if (!input) throw new Error("No face file input")
  const file = new File(["face"], "face.jpg", { type: "image/jpeg" })
  Object.defineProperty(input, "files", { configurable: true, value: [file] })
  fireEvent.change(input)
  const next = await screen.findByRole("button", { name: "Tiếp tục" })
  await waitFor(() => expect((next as HTMLButtonElement).disabled).toBe(false))
  fireEvent.click(next)
}

async function pickMonthlyTicket() {
  await waitFor(() => screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
  fireEvent.click(screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
  await passFaceStep()
}

async function waitForOrderSummary() {
  await waitFor(() => screen.getByText("Xác nhận đơn hàng"), { timeout: 5000 })
}

describe("BuyTicketFlow", () => {
  beforeEach(() => sessionStorage.clear())
  const price = (vnd: number) => new RegExp(`${vnd.toLocaleString("vi-VN")}\\s*đ`)
  it("T7 picking Vé tháng liên thông and continuing places an order for MULTI_MONTH on my own account", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      ...basePurchaseRoutes(),
      "POST /api/v1/ticket-orders": ok(ORDER),
    })
    render(<BuyTicketFlow />)

    await pickMonthlyTicket()

    await waitForOrderSummary()
    const placed = calls.find((call) => call.url.endsWith("/ticket-orders"))
    expect(placed?.body).toEqual({ transitAccountId: "acc-1", lines: [{ productCode: "MULTI_MONTH", quantity: 1 }] })
  }, 15_000)

  it("express checkout when APPROVED concession has face (no stepper)", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      ...basePurchaseRoutes({ "GET /api/v1/passengers/me/entitlements": ok([approvedStudent]) }),
      "GET /api/v1/ticket-products/shelf": ok([]),
      "POST /api/v1/ticket-orders": ok(ORDER_DISCOUNTED),
    })
    render(<BuyTicketFlow />)

    await screen.findByText("Hồ sơ ưu tiên", undefined, { timeout: 5000 })
    expect(screen.queryByText("Chọn loại vé")).toBeNull()
    expect(screen.getByRole("button", { name: "Chọn vé" })).toBeTruthy()
    expect(calls.some((c) => c.method === "POST" && c.url.endsWith("/ticket-orders"))).toBe(false)
  }, 15_000)

  it("a month pass still in force blocks another purchase", async () => {
    setCsrfCookie()
    installFakeApi(
      basePurchaseRoutes({
        "GET /api/v1/passenger-tickets/mine?page=0&size=20": ok({
          items: [
            {
              passengerTicketId: "t-live",
              ticketNo: "TK-202612-0000004",
              productCode: "MULTI_MONTH",
              riderClass: "STANDARD",
              pricePaidVnd: 500000,
              status: "ISSUED",
              purchasedAt: "2026-12-01T00:00:00Z",
            },
          ],
          total: 1,
          page: 0,
          size: 20,
        }),
      }),
    )
    render(<BuyTicketFlow />)
    await screen.findByText("Quý khách đã mua vé", undefined, { timeout: 5000 })
    expect(screen.queryByRole("button", { name: "Xem giá và tiếp tục" })).toBeNull()
  }, 15_000)

  it("FREE holder with PRIORITY on file sees only the free profile, not priority student", async () => {
    setCsrfCookie()
    const freePoor: EntitlementApplicationDto = {
      ...approvedStudent,
      passengerEntitlementId: "e-free",
      entitlementCode: "FREE_POOR",
      entitlementClass: "FREE",
      validTo: "2099-12-31",
    }
    installFakeApi(
      basePurchaseRoutes({
        "GET /api/v1/passengers/me/entitlements": ok([approvedStudent, freePoor]),
      }),
    )
    render(<BuyTicketFlow />)

    await screen.findByText("Quý khách được miễn tiền vé", undefined, { timeout: 5000 })
    expect(screen.getByText("Hồ sơ miễn giảm")).toBeTruthy()
    expect(screen.queryByText("Hồ sơ ưu tiên")).toBeNull()
    expect(screen.queryByText(/Sinh viên|Sinh viên ưu tiên|PRIORITY/i)).toBeNull()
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

    await screen.findByText("Quý khách được miễn tiền vé", undefined, { timeout: 5000 })
    expect(screen.queryByRole("button", { name: "Xem giá và tiếp tục" })).toBeNull()
    expect(screen.getByRole("link", { name: /Xem chuyến đi của tôi/ }).getAttribute("href")).toBe("/trips?tab=history")
    expect(screen.getByRole("link", { name: /Mở mã QR đi xe/ }).getAttribute("href")).toBe("/tickets")
    expect(calls.some((c) => c.method === "POST" && c.url.endsWith("/ticket-orders"))).toBe(false)
  }, 15_000)

  it("T-PN1 a PENDING FREE application does not stop the purchase: the picker opens with the short notice (SPECS 4.16 Q110)", async () => {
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

    await screen.findByText("Hồ sơ của bạn đang chờ duyệt", undefined, { timeout: 5000 })
    expect(screen.getByText("Vé mua bây giờ tính giá phổ thông.")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Xem giá và tiếp tục" })).toBeTruthy()
    expect(screen.getByRole("button", { name: "Xem hồ sơ đã nộp" })).toBeTruthy()
    expect(screen.queryByText("Quý khách được miễn tiền vé")).toBeNull()
  }, 15_000)

  it("an unverified rider sees the citizen-ID scan before any ticket", async () => {
    setCsrfCookie()
    installFakeApi(
      basePurchaseRoutes({
        "GET /api/v1/passengers/me/identity": ok({
          verificationLevel: "EMAIL_OTP",
          verifiedEnoughForEntitlement: false,
          reviewStatus: null,
        }),
        "GET /api/v1/passengers/me/identity/history": ok([]),
      }),
    )
    render(<BuyTicketFlow />)

    await screen.findByText("Xác thực căn cước công dân", undefined, { timeout: 5000 })
    expect(await screen.findByText("Số CCCD")).toBeTruthy()
    expect(screen.queryByRole("button", { name: "Xem giá và tiếp tục" })).toBeNull()
  }, 15_000)

  it("T8 the order summary shows the server-fixed price, not a client computation", async () => {
    setCsrfCookie()
    installFakeApi({
      ...basePurchaseRoutes(),
      "POST /api/v1/ticket-orders": ok(ORDER),
    })
    render(<BuyTicketFlow />)
    await pickMonthlyTicket()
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
    await pickMonthlyTicket()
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
    await pickMonthlyTicket()
    await waitForOrderSummary()
    await waitFor(() => screen.getByRole("button", { name: "Thanh toán bằng ví" }))
    typeOtp(document.body, "123456")

    fireEvent.click(screen.getByRole("button", { name: "Thanh toán bằng ví" }))

    await waitFor(() =>
      expect(screen.getByRole("link", { name: "Nạp tiền vào ví" }).getAttribute("href")).toBe(
        "/wallet?tab=topup&returnTo=%2Fhome%23buy",
      ),
    )
  }, 15_000)

  it("T17 retrying after a network error reuses the same Idempotency-Key (auto-review round 1 R1, round 2 N1)", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      ...basePurchaseRoutes(),
      "POST /api/v1/ticket-orders": [networkError, ok(ORDER)],
    })
    render(<BuyTicketFlow />)
    await pickMonthlyTicket()
    await waitFor(() => expect(calls.filter((call) => call.url.endsWith("/ticket-orders"))).toHaveLength(1))
    fireEvent.click(screen.getByRole("button", { name: "Tải lại" }))
    await waitForOrderSummary()

    const attempts = calls.filter((call) => call.url.endsWith("/ticket-orders"))
    expect(attempts).toHaveLength(2)
    expect(attempts[1].headers["Idempotency-Key"]).toBe(attempts[0].headers["Idempotency-Key"])
  }, 15_000)
})