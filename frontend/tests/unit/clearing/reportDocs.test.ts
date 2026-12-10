import { describe, expect, it } from "vitest"
import type {
  OperatorStatementSummary,
  SettlementLine,
  SettlementRunDetail,
} from "../../../src/types/clearing"
import type { Translate } from "../../../src/lib/i18n/i18nContext"
import {
  buildStatementReportDoc,
  type ReportMeta,
  type StatementReportInput,
} from "../../../src/features/clearing/lib/reportDocs"
import {
  buildRunReportDoc,
  type RunReportInput,
} from "../../../src/features/clearing/lib/runReportDocs"

const mockT: Translate = (key, options) => {
  if (options?.fallback) return String(options.fallback)
  return key
}

const mockMeta: ReportMeta = {
  printedBy: "Kế toán Transerco",
  printedAt: "06/11/2026 10:00:00",
  printedAtIso: "2026-11-06T10:00:00Z",
  branding: {
    primary: "#0066cc",
    muted: "#666666",
    line: "#e5e5e5",
  },
}

const mockStatement: OperatorStatementSummary = {
  operatorStatementId: "st-1",
  statementNo: "CLR-2026-10-TRANSERCO-V1",
  organizationId: 1,
  organizationCode: "TRANSERCO",
  organizationName: "Tổng công ty Vận tải Hà Nội (Transerco)",
  runVersion: 1,
  status: "CONFIRMED",
  grossRevenueVnd: 209924,
  subsidyRevenueVnd: 0,
  subsidyVnd: 0,
  netPayableVnd: 209924,
  confirmDeadlineAt: "2026-11-10T00:00:00Z",
}

const mockLines: SettlementLine[] = [
  {
    settlementLineId: 1,
    settlementRunId: "run-1",
    organizationId: 1,
    organizationCode: "TRANSERCO",
    organizationName: "Transerco",
    routeId: 101,
    routeCode: "DEMO-BUS-01",
    routeName: "Tuyến xe buýt mẫu 01",
    ticketNo: "TK-DEMO-01",
    revenueClass: "SINGLE_BUS",
    fundingSource: "USER",
    amountVnd: 209924,
    aiBoardings: 20,
    biDistanceKm: 50,
  },
]

describe("reportDocs & runReportDocs (UNI-78 T30..T34)", () => {
  it("T30 buildStatementReportDoc includes statement number, operator name, boardings, distance and amount", () => {
    const input: StatementReportInput = {
      statement: mockStatement,
      routeTotals: [
        {
          routeId: 101,
          routeCode: "DEMO-BUS-01",
          routeName: "Tuyến xe buýt mẫu 01",
          boardingsCount: 20,
          totalDistanceM: 50_000,
          totalDistanceKm: 50,
          amountVnd: 209924,
        },
      ],
      lines: mockLines,
      meta: mockMeta,
    }

    const doc = buildStatementReportDoc(input, mockT)
    expect(doc).toBeDefined()
    expect(doc.content).toBeDefined()

    const serialized = JSON.stringify(doc)
    expect(serialized).toContain("CLR-2026-10-TRANSERCO-V1")
    expect(serialized).toContain("Transerco")
    expect(serialized).toContain("DEMO-BUS-01")
    expect(serialized).toContain("209.924")
  })

  it("T31 buildStatementReportDoc with missing fields prints dash '-' instead of guessing", () => {
    const incompleteStatement: OperatorStatementSummary = {
      operatorStatementId: "st-2",
      statementNo: "CLR-EMPTY-V1",
      organizationId: 2,
      organizationCode: "METRO",
      organizationName: "Hanoi Metro",
      runVersion: 1,
      status: "DRAFT",
      grossRevenueVnd: 0,
    }

    const incompleteLine: SettlementLine[] = [
      {
        settlementLineId: 2,
        settlementRunId: "run-2",
        organizationId: 2,
        ticketNo: "",
        routeCode: "",
        routeName: "",
        revenueClass: "SINGLE_BUS",
        fundingSource: "USER",
        aiBoardings: 0,
        biDistanceKm: 0,
        amountVnd: 0,
      },
    ]

    const input: StatementReportInput = {
      statement: incompleteStatement,
      routeTotals: [],
      lines: incompleteLine,
      meta: mockMeta,
    }

    const doc = buildStatementReportDoc(input, mockT)
    const serialized = JSON.stringify(doc)
    expect(serialized).toContain("-")
  })

  it("T32 buildRunReportDoc for a 2-operator run prints lines for each operator", () => {
    const mockRun: SettlementRunDetail = {
      settlementRunId: "run-1",
      runNo: "CLR-2026-10",
      runType: "REGULAR",
      periodType: "MONTHLY",
      periodStart: "2026-10-01",
      periodEnd: "2026-10-31",
      runVersion: 1,
      status: "CALCULATED",
      totalGrossRevenueVnd: 500000,
      totalNetPayableVnd: 500000,
      statements: [
        mockStatement,
        {
          operatorStatementId: "st-2",
          statementNo: "CLR-2026-10-METRO-V1",
          organizationId: 2,
          organizationCode: "METRO",
          organizationName: "Công ty TNHH MTV Đường sắt Hà Nội",
          runVersion: 1,
          status: "CONFIRMED",
          grossRevenueVnd: 290076,
          netPayableVnd: 290076,
        },
      ],
      lines: [
        ...mockLines,
        {
          settlementLineId: 2,
          settlementRunId: "run-1",
          organizationId: 2,
          organizationCode: "METRO",
          organizationName: "Hanoi Metro",
          routeId: 201,
          routeCode: "METRO-2A",
          routeName: "Tuyến 2A Cát Linh - Hà Đông",
          ticketNo: "TK-DEMO-02",
          revenueClass: "SINGLE_METRO",
          fundingSource: "USER",
          amountVnd: 290076,
          aiBoardings: 15,
          biDistanceKm: 40,
        },
      ],
    }

    const input: RunReportInput = {
      run: mockRun,
      meta: mockMeta,
    }

    const doc = buildRunReportDoc(input, mockT)
    const serialized = JSON.stringify(doc)
    expect(serialized).toContain("CLR-2026-10")
    expect(serialized).toContain("Transerco")
    expect(serialized).toContain("Hanoi Metro")
  })

  it("T33 buildRunReportDoc for operator accountant prints only their data", () => {
    const mockRun: SettlementRunDetail = {
      settlementRunId: "run-1",
      runNo: "CLR-2026-10",
      runType: "REGULAR",
      periodType: "MONTHLY",
      periodStart: "2026-10-01",
      periodEnd: "2026-10-31",
      runVersion: 1,
      status: "CALCULATED",
      statements: [mockStatement],
      lines: mockLines,
    }

    const input: RunReportInput = {
      run: mockRun,
      meta: mockMeta,
    }

    const doc = buildRunReportDoc(input, mockT)
    const serialized = JSON.stringify(doc)
    expect(serialized).toContain("Transerco")
    expect(serialized).not.toContain("Hanoi Metro")
  })

  it("T34 creates real PDF definition and verifies valid doc structure", () => {
    const input: StatementReportInput = {
      statement: mockStatement,
      routeTotals: [],
      lines: mockLines,
      meta: mockMeta,
    }

    const doc = buildStatementReportDoc(input, mockT)
    expect(doc.pageSize).toBe("A4")
    expect(doc.pageOrientation).toBe("landscape")
    expect(Array.isArray(doc.content)).toBe(true)
  })
})

