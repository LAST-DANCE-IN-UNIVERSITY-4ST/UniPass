import { describe, expect, it } from "vitest"
import { fireEvent, render, screen, within } from "@testing-library/react"
import { SettlementBreakdownTreeTable } from "../../../src/features/clearing/components/SettlementBreakdownTreeTable"
import type { SettlementLine } from "../../../src/types/clearing"

// UNI-99-ui: pagination of the ticket / route breakdown table (SPECS §1, TEST.md T1–T6).

const AMOUNT_PER_LINE_VND = 1000

function makeLine(ticketNo: string, routeCode: string, id: number): SettlementLine {
  return {
    settlementLineId: id,
    settlementRunId: "run-1",
    organizationId: 1,
    organizationCode: "TRANSERCO",
    organizationName: "Transerco",
    routeCode,
    routeName: `Buýt ${routeCode}`,
    revenueClass: "PASS_PRORATA",
    fundingSource: "PASSENGER",
    amountVnd: AMOUNT_PER_LINE_VND,
    ticketNo,
    aiBoardings: 1,
    biDistanceKm: 1,
  }
}

function ticketLines(count: number, routesPerTicket = 1): SettlementLine[] {
  const lines: SettlementLine[] = []
  let id = 1
  for (let t = 1; t <= count; t++) {
    for (let r = 1; r <= routesPerTicket; r++) {
      lines.push(makeLine(`TK-${String(t).padStart(3, "0")}`, `R${r}`, id++))
    }
  }
  return lines
}

const parentTickets = () => screen.queryAllByText(/^TK-\d{3}$/)
const summaryText = (container: HTMLElement) =>
  container.querySelector(".ant-table-summary")?.textContent ?? ""

describe("SettlementBreakdownTreeTable pagination", () => {
  it("T1: shows 20 root tickets on page 1 and the remaining 5 on page 2", () => {
    render(<SettlementBreakdownTreeTable lines={ticketLines(25)} />)
    expect(parentTickets()).toHaveLength(20)

    fireEvent.click(screen.getByTitle("2"))
    expect(parentTickets()).toHaveLength(5)
  })

  it("T2: keeps the route rows under their parent ticket on the same page", () => {
    render(<SettlementBreakdownTreeTable lines={ticketLines(3, 2)} />)
    expect(parentTickets()).toHaveLength(3)
    expect(screen.getAllByText("Tuyến đi")).toHaveLength(6)
  })

  it("T3: offers 5, 10, 20, 50 and 100 per page and applies the chosen size", () => {
    render(<SettlementBreakdownTreeTable lines={ticketLines(25)} />)
    fireEvent.mouseDown(screen.getByRole("combobox", { name: "Page Size" }))

    const options = Array.from(document.body.querySelectorAll(".ant-select-item-option")).map(
      (el) => el.getAttribute("title") ?? el.textContent
    )
    expect(options.map((o) => (o ?? "").replace(/\D/g, ""))).toEqual(["5", "10", "20", "50", "100"])

    const fifty = Array.from(document.body.querySelectorAll(".ant-select-item-option")).find(
      (el) => (el.textContent ?? "").includes("50")
    )
    fireEvent.click(fifty as Element)
    expect(parentTickets()).toHaveLength(25)
  })

  it("T4: goes back to page 1 when the search keyword changes", () => {
    render(<SettlementBreakdownTreeTable lines={ticketLines(25)} />)
    fireEvent.click(screen.getByTitle("2"))
    expect(parentTickets()).toHaveLength(5)

    fireEvent.change(screen.getByRole("textbox"), { target: { value: "TK-003" } })
    const tickets = parentTickets()
    expect(tickets).toHaveLength(1)
    expect(tickets[0].textContent).toBe("TK-003")
  })

  it("T5: the total row is the same on every page and covers all filtered tickets", () => {
    const { container } = render(<SettlementBreakdownTreeTable lines={ticketLines(25)} />)
    const page1 = summaryText(container)
    expect(page1).toContain("25 vé gốc")

    fireEvent.click(screen.getByTitle("2"))
    expect(summaryText(container)).toBe(page1)
  })

  it("T6: hides the pagination bar when there are 5 tickets or fewer", () => {
    const { container } = render(<SettlementBreakdownTreeTable lines={ticketLines(5)} />)
    expect(parentTickets()).toHaveLength(5)
    expect(within(container).queryByTitle("1")).toBeNull()
  })
})
