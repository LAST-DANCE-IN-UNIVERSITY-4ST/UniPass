import { fireEvent, render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { ProductPicker } from "../../../src/features/tickets/components/ProductPicker"
import { ticketErrorMessage } from "../../../src/features/tickets/lib/ticketErrorMessage"
import { ApiError } from "../../../src/lib/api/apiClient"
import type { TicketShelfPrice } from "../../../src/types/ticket"

// UNI-90 SPECS 4e E1, E6, E7. The shelf flag comes from the server; the screen only shows it.
const NOTICE = /Hồ sơ của bạn đang chờ duyệt \(tối đa 03 ngày làm việc\)/

function shelf(blockedMonth: boolean): TicketShelfPrice[] {
  const row = (productCode: string, price: number, blocked: boolean): TicketShelfPrice => ({
    productCode,
    allowsPriorityPrice: productCode === "MULTI_MONTH",
    standardPriceVnd: price,
    priorityPriceVnd: productCode === "MULTI_MONTH" ? 250000 : null,
    appliedRiderClass: "STANDARD",
    appliedPriceVnd: price,
    blockedByPendingReview: blocked,
  })
  return [row("MULTI_DAY", 50000, false), row("MULTI_WEEK", 200000, false), row("MULTI_MONTH", 500000, blockedMonth)]
}

function radios(): HTMLInputElement[] {
  return screen.getAllByRole("radio") as HTMLInputElement[]
}

describe("ProductPicker while a concession application is pending", () => {
  it("TC-14 the month pass cannot be chosen, the notice shows, day and week stay choosable", () => {
    render(<ProductPicker loading={false} shelf={shelf(true)} onContinue={vi.fn()} />)

    const [day, week, month] = radios()
    expect(month.disabled).toBe(true)
    expect(day.disabled).toBe(false)
    expect(week.disabled).toBe(false)
    expect(screen.getByText(NOTICE)).toBeTruthy()
    expect(screen.getByText("Đang chờ duyệt hồ sơ")).toBeTruthy()
  })

  it("TC-14 the default choice moves off the blocked month pass, so continuing sends a week pass", () => {
    const onContinue = vi.fn()
    render(<ProductPicker loading={false} shelf={shelf(true)} onContinue={onContinue} />)

    fireEvent.click(screen.getByRole("button", { name: "Xem giá và tiếp tục" }))

    expect(onContinue).toHaveBeenCalledTimes(1)
    expect(onContinue.mock.calls[0][0]).toBe("MULTI_WEEK")
  })

  it("TC-16 with no pending application nothing is blocked, no notice, no refund note", () => {
    render(<ProductPicker loading={false} shelf={shelf(false)} onContinue={vi.fn()} />)

    expect(radios().every((radio) => !radio.disabled)).toBe(true)
    expect(screen.queryByText(NOTICE)).toBeNull()
    expect(screen.queryByText(/hoàn/)).toBeNull()
  })

  it("TC-15 a 409 ENTITLEMENT_REVIEW_PENDING from the server shows its Vietnamese text", () => {
    const error = new ApiError(409, "Hồ sơ đang chờ duyệt (tối đa 03 ngày làm việc), tạm thời chưa thể mua vé tháng.")

    expect(ticketErrorMessage(error, (_key, options) => String(options?.fallback ?? ""))).toBe(
      "Hồ sơ đang chờ duyệt (tối đa 03 ngày làm việc), tạm thời chưa thể mua vé tháng.",
    )
  })
})
