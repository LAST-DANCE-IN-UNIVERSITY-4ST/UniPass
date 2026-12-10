import { fireEvent, render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { PendingPurchaseNotice } from "../../../src/features/tickets/components/PendingPurchaseNotice"
import { ProductPicker } from "../../../src/features/tickets/components/ProductPicker"
import type { EntitlementApplicationDto } from "../../../src/types/entitlement"
import type { TicketShelfPrice } from "../../../src/types/ticket"

const PENDING: EntitlementApplicationDto = {
  passengerEntitlementId: "e-pending",
  passengerId: "p-1",
  passengerFullName: "Nguyễn Văn A",
  entitlementCode: "PRIORITY_STUDENT",
  entitlementClass: "PRIORITY",
  approvalStatus: "PENDING",
  validFrom: "2026-12-10",
  sourceChannel: "APP",
  evidenceFiles: [],
}

// UNI-97 SPECS 4.16 Q110, Q113: a pending application never blocks a purchase and the notice never promises a refund.
function shelf(): TicketShelfPrice[] {
  const row = (productCode: string, price: number): TicketShelfPrice => ({
    productCode,
    allowsPriorityPrice: productCode === "MULTI_MONTH",
    standardPriceVnd: price,
    priorityPriceVnd: productCode === "MULTI_MONTH" ? 250000 : null,
    appliedRiderClass: "STANDARD",
    appliedPriceVnd: price,
  })
  return [row("MULTI_DAY", 50000), row("MULTI_WEEK", 200000), row("MULTI_MONTH", 500000)]
}

describe("ticket picker while a concession application is pending", () => {
  it("T-PN1 every pass can be chosen, the month pass included", () => {
    render(<ProductPicker loading={false} shelf={shelf()} onContinue={vi.fn()} />)

    const radios = screen.getAllByRole("radio") as HTMLInputElement[]
    expect(radios.every((radio) => !radio.disabled)).toBe(true)
  })

  it("T-PN1 continuing sends the month pass, the default choice", () => {
    const onContinue = vi.fn()
    render(<ProductPicker loading={false} shelf={shelf()} onContinue={onContinue} />)

    fireEvent.click(screen.getByRole("button", { name: "Xem giá và tiếp tục" }))

    expect(onContinue).toHaveBeenCalledTimes(1)
    expect(onContinue.mock.calls[0][0]).toBe("MULTI_MONTH")
  })

  it("T-PN2 the notice shows the standard-price line and says nothing about a refund", () => {
    render(<PendingPurchaseNotice application={PENDING} />)

    expect(screen.getByText("Hồ sơ của bạn đang chờ duyệt")).toBeTruthy()
    expect(screen.getByText("Vé mua bây giờ tính giá phổ thông.")).toBeTruthy()
    expect(screen.queryByText(/hoàn/)).toBeNull()
  })
})
