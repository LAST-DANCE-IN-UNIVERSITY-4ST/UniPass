import { describe, expect, it } from "vitest"
import { render, screen } from "@testing-library/react"
import React from "react"
import { SettlementBreakdownTreeTable } from "../../../src/features/clearing/components/SettlementBreakdownTreeTable"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import type { SettlementLine } from "../../../src/types/clearing"

// UNI-84 TEST.md T15, T16: a single-ride line shows the kilometres and rides the API sent, or "—", never an invented figure.
function singleRideLine(overrides: Partial<SettlementLine>): SettlementLine {
  return {
    settlementLineId: 7,
    settlementRunId: "run-01",
    organizationId: 4,
    organizationCode: "TRANSERCO",
    organizationName: "Tổng Công ty Vận tải Hà Nội (Transerco)",
    routeId: 1,
    routeCode: "BUS_01",
    routeName: "Buýt 01 Bến xe Gia Lâm–Bến xe Yên Nghĩa",
    revenueClass: "SINGLE_RIDE",
    fundingSource: "PASSENGER_FARE",
    direction: "CR",
    amountVnd: 3000,
    ticketNo: "VL-261112",
    ticketName: "Vé lượt điện tử",
    passengerName: "Hành khách vé lượt",
    unitPriceModeText: "Bus: 3.000đ + 450đ/km",
    ...overrides,
  }
}

describe("UNI-84 single-ride kilometres on the breakdown table", () => {
  it("T15 a line without metres and rides shows — and no invented 22 km or 16 rides", () => {
    render(
      <I18nProvider>
        <SettlementBreakdownTreeTable lines={[singleRideLine({})]} />
      </I18nProvider>,
    )

    expect(screen.queryByText("22 km")).toBeNull()
    expect(screen.queryByText(/^16\b/)).toBeNull()
    expect(screen.getAllByText("—").length).toBeGreaterThan(0)
  })

  it("T16 a line with 3500 metres and 2 rides shows 3,5 km and 2", () => {
    render(
      <I18nProvider>
        <SettlementBreakdownTreeTable lines={[singleRideLine({ totalDistanceM: 3500, aiBoardings: 2 })]} />
      </I18nProvider>,
    )

    expect(screen.getAllByText("3,5 km").length).toBeGreaterThan(0)
    expect(screen.getAllByText(/^2\s/).length).toBeGreaterThan(0)
  })

  it("T30 a line with three named riders out of five shows the names and 'và 2 người khác'", () => {
    render(
      <I18nProvider>
        <SettlementBreakdownTreeTable
          lines={[singleRideLine({ aiBoardings: 5, passengerNames: ["An", "Bình", "Chi"], passengerCount: 5 })]}
        />
      </I18nProvider>,
    )

    expect(screen.getByText("An, Bình, Chi")).toBeDefined()
    expect(screen.getByText("và 2 người khác")).toBeDefined()
  })

  it("T31 a line of guests only shows Khách vãng lai in the rider cell", () => {
    render(
      <I18nProvider>
        <SettlementBreakdownTreeTable lines={[singleRideLine({ aiBoardings: 2, passengerNames: [], passengerCount: 1 })]} />
      </I18nProvider>,
    )

    expect(screen.getByText("Khách vãng lai")).toBeDefined()
  })

  it("T32 a line with one named rider shows that name and no 'người khác'", () => {
    render(
      <I18nProvider>
        <SettlementBreakdownTreeTable
          lines={[singleRideLine({ aiBoardings: 1, passengerNames: ["Nguyễn Văn An"], passengerCount: 1 })]}
        />
      </I18nProvider>,
    )

    expect(screen.getByText("Nguyễn Văn An")).toBeDefined()
    expect(screen.queryByText(/người khác/)).toBeNull()
  })

  it("T20 a line that recorded 0 metres shows 0 km, not —", () => {
    render(
      <I18nProvider>
        <SettlementBreakdownTreeTable lines={[singleRideLine({ totalDistanceM: 0, aiBoardings: 1 })]} />
      </I18nProvider>,
    )

    expect(screen.getAllByText("0 km").length).toBeGreaterThan(0)
  })
})
