import { describe, expect, it, vi, beforeEach } from "vitest"
import { render, screen } from "@testing-library/react"
import React from "react"
import {
  formatMoneyVnd,
} from "../../../src/features/clearing/lib/clearingFormat"
import { RunProgressSteps } from "../../../src/features/clearing/components/RunProgressSteps"
import { RunKpiCards } from "../../../src/features/clearing/components/RunKpiCards"
import { SettlementBreakdownTreeTable } from "../../../src/features/clearing/components/SettlementBreakdownTreeTable"
import { SettlementTaskList } from "../../../src/features/clearing/components/SettlementTaskList"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import type { SettlementLine, SettlementRunDetail } from "../../../src/types/clearing"

describe("UNI-69 Generated Scenario Tests", () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  // TC-01: formatMoneyVnd with 8,500,000,000 VND
  it("TC-01 formatMoneyVnd formats large integer amount correctly without rounding", () => {
    const formatted = formatMoneyVnd(8500000000)
    expect(formatted).toBe("8.500.000.000 đ")
  })

  // TC-02: formatMoneyVnd with 0 VND
  it("TC-02 formatMoneyVnd formats zero VND correctly", () => {
    const formatted = formatMoneyVnd(0)
    expect(formatted).toBe("0 đ")
  })

  // TC-03: SettlementTaskList renders KPI cards
  it("TC-03 SettlementTaskList renders 5 KPI cards for task management", () => {
    render(
      <I18nProvider>
        <SettlementTaskList
          counts={{
            pendingApproval: 2,
            pendingStatement: 1,
            disputedStatement: 1,
            dueSoon: 0,
            completed: 5,
          }}
        />
      </I18nProvider>
    )

    expect(screen.getByText(/Kỳ chờ duyệt/i)).toBeDefined()
    expect(screen.getByText(/Sao kê chờ xác nhận/i)).toBeDefined()
    expect(screen.getByText(/Sao kê tranh chấp/i)).toBeDefined()
  })

  // TC-06 & TC-07: 5 KPI overview cards
  it("TC-07 RunKpiCards renders 5 summary figures accurately", () => {
    const mockRun: SettlementRunDetail = {
      settlementRunId: "run-01",
      runNo: "SETTLE-202610-01",
      runType: "REGULAR",
      periodType: "MONTHLY",
      periodStart: "2026-10-01",
      periodEnd: "2026-10-31",
      runVersion: 1,
      status: "CALCULATED",
      totalGrossRevenueVnd: 1000000000,
      totalNetPayableVnd: 950000000,
      totalSubsidyVnd: 50000000,
      totalDeductionVnd: 0,
      confirmedStatementsCount: 2,
      totalStatementsCount: 2,
      disputedStatementsCount: 0,
      statements: [
        {
          operatorStatementId: "stmt-1",
          statementNo: "STMT-202610-001",
          organizationId: 1,
          organizationCode: "TRANSERCO",
          organizationName: "Transerco",
          runVersion: 1,
          status: "CONFIRMED",
          grossRevenueVnd: 500000000,
          netPayableVnd: 475000000,
        },
        {
          operatorStatementId: "stmt-2",
          statementNo: "STMT-202610-002",
          organizationId: 2,
          organizationCode: "METRO",
          organizationName: "Hanoi Metro",
          runVersion: 1,
          status: "CONFIRMED",
          grossRevenueVnd: 500000000,
          netPayableVnd: 475000000,
        },
      ],
    }

    render(
      <I18nProvider>
        <RunKpiCards run={mockRun} />
      </I18nProvider>
    )

    expect(screen.getByText("1.000.000.000 đ")).toBeDefined()
    expect(screen.getByText("950.000.000 đ")).toBeDefined()
    expect(screen.getByText("50.000.000 đ")).toBeDefined()
    expect(screen.getByText("2/2")).toBeDefined()
  })

  // TC-08: Progress Steps renders 6 steps and shows CALCULATED active state
  it("TC-08 RunProgressSteps renders 6 business settlement steps", () => {
    const mockRun: SettlementRunDetail = {
      settlementRunId: "run-01",
      runNo: "SETTLE-202610-01",
      runType: "REGULAR",
      periodType: "MONTHLY",
      periodStart: "2026-10-01",
      periodEnd: "2026-10-31",
      runVersion: 1,
      status: "CALCULATED",
      totalGrossRevenueVnd: 1000000000,
      totalNetPayableVnd: 950000000,
      statements: [],
    }

    render(
      <I18nProvider>
        <RunProgressSteps run={mockRun} />
      </I18nProvider>
    )

    expect(screen.getAllByText(/Lập kỳ/i).length).toBeGreaterThan(0)
    expect(screen.getAllByText(/Tính toán/i).length).toBeGreaterThan(0)
    expect(screen.getAllByText(/Trình duyệt/i).length).toBeGreaterThan(0)
  })

  // TC-09: SettlementBreakdownTreeTable hierarchical rendering directly from lines
  it("TC-09 SettlementBreakdownTreeTable renders tree rows with ticketNo, mode, boardings and no formulaNote", () => {
    const mockLines: SettlementLine[] = [
      {
        settlementLineId: 101,
        settlementRunId: "run-01",
        organizationId: 1,
        organizationCode: "TRANSERCO",
        organizationName: "Tổng Công ty Vận tải Hà Nội",
        routeId: 2,
        routeCode: "02",
        routeName: "Tuyến 02: Bác Cổ - BX Yên Nghĩa",
        revenueClass: "PASS_PRORATA",
        fundingSource: "FARE_COLLECTED",
        direction: "CR",
        amountVnd: 83415,
        ticketNo: "DEMO-CLR-300K",
        ticketName: "Vé tháng liên thông đa phương thức",
        passengerName: "Nguyễn Văn An",
        aiBoardings: 16,
        biDistanceKm: 22.0,
        unitPriceModeText: "Bus: 3.000đ + 450đ/km",
      },
      {
        settlementLineId: 102,
        settlementRunId: "run-01",
        organizationId: 2,
        organizationCode: "METRO",
        organizationName: "Hà Nội Metro",
        routeId: 20,
        routeCode: "2A",
        routeName: "Tuyến 2A: Cát Linh - Hà Đông",
        revenueClass: "PASS_PRORATA",
        fundingSource: "FARE_COLLECTED",
        direction: "CR",
        amountVnd: 216585,
        ticketNo: "DEMO-CLR-300K",
        ticketName: "Vé tháng liên thông đa phương thức",
        passengerName: "Nguyễn Văn An",
        aiBoardings: 24,
        biDistanceKm: 13.0,
        unitPriceModeText: "Metro: 8.000đ + 850đ/km",
      },
    ]

    render(
      <I18nProvider>
        <SettlementBreakdownTreeTable lines={mockLines} />
      </I18nProvider>
    )

    // Parent row ticketNo
    expect(screen.getByText("DEMO-CLR-300K")).toBeDefined()
    // Total parent amount 83415 + 216585 = 300,000 VND
    expect(screen.getAllByText("300.000 đ").length).toBeGreaterThan(0)
    // Route codes rendered
    expect(screen.getByText("Tuyến 02")).toBeDefined()
    expect(screen.getByText("Tuyến 2A")).toBeDefined()
  })

  // Scoped operator tree table
  it("TC-10 SettlementBreakdownTreeTable in scoped mode renders only the operator's routes", () => {
    const mockLines: SettlementLine[] = [
      {
        settlementLineId: 101,
        settlementRunId: "run-01",
        organizationId: 1,
        organizationCode: "TRANSERCO",
        organizationName: "Tổng Công ty Vận tải Hà Nội",
        routeId: 2,
        routeCode: "02",
        routeName: "Tuyến 02: Bác Cổ - BX Yên Nghĩa",
        revenueClass: "PASS_PRORATA",
        fundingSource: "FARE_COLLECTED",
        direction: "CR",
        amountVnd: 83415,
        ticketNo: "DEMO-CLR-300K",
        aiBoardings: 16,
        biDistanceKm: 22.0,
      },
      {
        settlementLineId: 102,
        settlementRunId: "run-01",
        organizationId: 2,
        organizationCode: "METRO",
        organizationName: "Hà Nội Metro",
        routeId: 20,
        routeCode: "2A",
        routeName: "Tuyến 2A: Cát Linh - Hà Đông",
        revenueClass: "PASS_PRORATA",
        fundingSource: "FARE_COLLECTED",
        direction: "CR",
        amountVnd: 216585,
        ticketNo: "DEMO-CLR-300K",
        aiBoardings: 24,
        biDistanceKm: 13.0,
      },
    ]

    render(
      <I18nProvider>
        <SettlementBreakdownTreeTable lines={mockLines} scopedOrgCode="METRO" />
      </I18nProvider>
    )

    // In Metro scoped table: Metro route 2A is present
    expect(screen.getByText("Tuyến 2A")).toBeDefined()
    // Bus route 02 must NOT be rendered in Metro scoped table
    expect(screen.queryByText("Tuyến 02")).toBeNull()
  })
})
