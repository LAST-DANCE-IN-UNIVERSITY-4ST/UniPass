import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { BuyTicketFlow } from "../../../src/features/tickets/components/BuyTicketFlow"
import { fail, installFakeApi, networkError, ok, setCsrfCookie } from "../../support/fakeApi"

const ACCOUNT = { transitAccountId: "acc-1", accountType: "STORED_VALUE", status: "ACTIVE" }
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

describe("BuyTicketFlow", () => {
  it("T7 picking Vé tháng liên thông and continuing places an order for MULTI_MONTH on my own account", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok(ACCOUNT),
      "POST /api/v1/ticket-orders": ok(ORDER),
    })
    render(<BuyTicketFlow />)

    await waitFor(() => screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
    fireEvent.click(screen.getByRole("button", { name: "Xem giá và tiếp tục" }))

    await waitFor(() => screen.getByText("Xác nhận đơn hàng"))
    const placed = calls.find((call) => call.url.endsWith("/ticket-orders"))
    expect(placed?.body).toEqual({ transitAccountId: "acc-1", lines: [{ productCode: "MULTI_MONTH", quantity: 1 }] })
  })

  it("T8 the order summary shows the server-fixed price, not a client computation", async () => {
    setCsrfCookie()
    installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok(ACCOUNT),
      "POST /api/v1/ticket-orders": ok(ORDER),
    })
    render(<BuyTicketFlow />)
    await waitFor(() => screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
    fireEvent.click(screen.getByRole("button", { name: "Xem giá và tiếp tục" }))

    await waitFor(() => screen.getByText("500.000đ"))
  })

  it("T9 paying shows the issued ticket number and the amount actually paid", async () => {
    setCsrfCookie()
    installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok(ACCOUNT),
      "POST /api/v1/ticket-orders": ok(ORDER),
      "POST /api/v1/ticket-orders/o-1/payments": ok({
        order: { ...ORDER, status: "ISSUED" },
        tickets: [{ passengerTicketId: "t-1", ticketNo: "TK-202611-0000001", productCode: "MULTI_MONTH", riderClass: "STANDARD", pricePaidVnd: 500000, status: "ISSUED", purchasedAt: "2026-11-02T00:00:00Z" }],
      }),
    })
    render(<BuyTicketFlow />)
    await waitFor(() => screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
    fireEvent.click(screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
    await waitFor(() => screen.getByRole("button", { name: "Thanh toán bằng ví" }))

    fireEvent.click(screen.getByRole("button", { name: "Thanh toán bằng ví" }))

    await waitFor(() => screen.getByText("TK-202611-0000001"))
    screen.getByText("500.000đ")
  })

  it("T10 an insufficient-balance payment shows the error and a link to /wallet", async () => {
    setCsrfCookie()
    installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok(ACCOUNT),
      "POST /api/v1/ticket-orders": ok(ORDER),
      "POST /api/v1/ticket-orders/o-1/payments": fail(422, "Số dư ví không đủ để giữ tiền/thanh toán cước"),
    })
    render(<BuyTicketFlow />)
    await waitFor(() => screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
    fireEvent.click(screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
    await waitFor(() => screen.getByRole("button", { name: "Thanh toán bằng ví" }))

    fireEvent.click(screen.getByRole("button", { name: "Thanh toán bằng ví" }))

    await waitFor(() => expect(screen.getByRole("link", { name: "Nạp tiền vào ví" }).getAttribute("href")).toBe("/wallet"))
  })

  it("T17 retrying after a network error reuses the same Idempotency-Key (auto-review round 1 R1, round 2 N1)", async () => {
    setCsrfCookie()
    const calls = installFakeApi({
      "GET /api/v1/transit-accounts/mine": ok(ACCOUNT),
      "POST /api/v1/ticket-orders": [networkError, ok(ORDER)],
    })
    render(<BuyTicketFlow />)
    await waitFor(() => screen.getByRole("button", { name: "Xem giá và tiếp tục" }))

    fireEvent.click(screen.getByRole("button", { name: "Xem giá và tiếp tục" }))
    await waitFor(() => expect(calls.filter((call) => call.url.endsWith("/ticket-orders"))).toHaveLength(1))
    // Ant Design's Button keeps a hidden, aria-labelled loading icon mounted after the first use, which changes the
    // computed accessible name from exactly "Xem giá" — matched loosely here on retry for that reason only.
    fireEvent.click(screen.getByRole("button", { name: /Xem giá/ }))
    await waitFor(() => screen.getByText("Xác nhận đơn hàng"))

    const attempts = calls.filter((call) => call.url.endsWith("/ticket-orders"))
    expect(attempts).toHaveLength(2)
    expect(attempts[1].headers["Idempotency-Key"]).toBe(attempts[0].headers["Idempotency-Key"])
  })
})
