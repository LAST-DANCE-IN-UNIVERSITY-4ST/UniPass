import { describe, expect, it } from "vitest"
import type { OperatorStatementSummary, SettlementLine, SettlementRunDetail } from "../../../src/types/clearing"
import type { Translate } from "../../../src/lib/i18n/i18nContext"
import { buildStatementReportDoc, type ReportMeta } from "../../../src/features/clearing/lib/reportDocs"
import { buildBreakdownReportDoc, buildRunListReportDoc, buildRunReportDoc } from "../../../src/features/clearing/lib/runReportDocs"

// UNI-98 TEST.md T27–T31, T36: what the printed reports carry (SPECS B10–B14, Q15–Q19). The PDF is checked as the document definition
// the reports build; the layout was looked at in a rendered PDF. A missing field prints "-", never another figure (UNI-78 Q16).

const t: Translate = (key, options) => (options?.fallback ? String(options.fallback) : key)

const meta: ReportMeta = {
  printedBy: "Người in",
  printedAt: "25/11/2026 21:40",
  printedAtIso: "2026-11-25T14:40:00Z",
  branding: { primary: "#006b45", muted: "#718582", line: "#e4ebe8", soft: "#e8f7ef", zebra: "#f2f6f5" },
}

const evidence = { evidenceId: 1, fileName: "doi-chieu.pdf", fileSizeBytes: 123456, uploadedAt: "2026-11-05T03:00:00Z" }

function statement(over: Partial<OperatorStatementSummary> = {}): OperatorStatementSummary {
  return {
    operatorStatementId: "st-1", statementNo: "CLR-20261001-001-METRO-V1", organizationId: 2, organizationCode: "METRO", organizationName: "Hà Nội Metro",
    runVersion: 1, status: "CONFIRMED", grossRevenueVnd: 209_924, subsidyVnd: 1_000, cashCollectedVnd: 40_000, deductionVnd: 0, netPayableVnd: 209_924,
    confirmDeadlineAt: "2026-11-10T00:00:00Z", confirmedAt: "2026-11-05T03:00:00Z", confirmedByName: "Kế toán Metro", confirmComment: "Số liệu khớp", ...over,
  }
}

function line(over: Partial<SettlementLine>): SettlementLine {
  return {
    settlementLineId: 1, settlementRunId: "r", organizationId: 2, organizationCode: "METRO", organizationName: "Hà Nội Metro", routeId: 1, routeCode: "R1",
    routeName: "Tuyến 1", ticketNo: "TK-1", revenueClass: "PASS_PRORATA", fundingSource: "USER", amountVnd: 0, aiBoardings: 1, biDistanceKm: 1, ...over,
  }
}

function run(over: Partial<SettlementRunDetail> = {}): SettlementRunDetail {
  return {
    settlementRunId: "r", runNo: "CLR-20261001-001", runType: "REGULAR", periodType: "MONTHLY", periodStart: "2026-10-01", periodEnd: "2026-10-31", runVersion: 1,
    status: "LEVEL_1_APPROVED", totalGrossRevenueVnd: 419_848, totalSubsidyVnd: 2_000, totalCashCollectedVnd: 80_000, totalDeductionVnd: 0, totalNetPayableVnd: 419_848,
    calculatedBy: "u", calculatedByName: "Lê Văn Cường", calculatedAt: "2026-11-01T02:00:00Z", notes: "Kỳ tháng 10", inputDataHash: "9f2c1e7a5b3d4c8e",
    statements: [statement()], lines: [], ...over,
  }
}

const serialize = (doc: unknown): string => JSON.stringify(doc)

describe("statement report (T27, T36)", () => {
  it("T27 the status is printed in words, with the deadline, the confirmer, the comment and the files; no raw code", () => {
    const doc = serialize(buildStatementReportDoc({ statement: statement(), evidenceFiles: [evidence], routeTotals: [], lines: [], meta }, t))

    expect(doc).toContain("Đã xác nhận")
    expect(doc).not.toContain("CONFIRMED")
    expect(doc).toContain("Hạn xác nhận")
    expect(doc).toContain("Kế toán Metro")
    expect(doc).toContain("Số liệu khớp")
    expect(doc).toContain("doi-chieu.pdf (120.6 KB)")
  })

  it("T27 a statement the system confirmed says so, and one with no net figure prints a dash for it, not the gross", () => {
    const doc = serialize(
      buildStatementReportDoc(
        { statement: statement({ status: "AUTO_CONFIRMED", autoConfirmed: true, grossRevenueVnd: 777_777, netPayableVnd: undefined }), routeTotals: [], lines: [], meta },
        t
      )
    )

    expect(doc).toContain("Hệ thống tự xác nhận")
    expect(doc.split("777.777").length - 1).toBe(1)
  })

  it("T36 the files come from the evidence next to the statement, and a statement with none prints a dash for them", () => {
    const withFiles = serialize(buildStatementReportDoc({ statement: statement(), evidenceFiles: [evidence], routeTotals: [], lines: [], meta }, t))
    const without = serialize(buildStatementReportDoc({ statement: statement(), routeTotals: [], lines: [], meta }, t))

    expect(withFiles).toContain("doi-chieu.pdf")
    expect(without).not.toContain("doi-chieu.pdf")
  })
})

describe("run report (T28, T29, T36)", () => {
  const approval = {
    settlementApprovalId: 1, settlementRunId: "r", stepNo: 1, approvalLevel: "LEVEL_1", runVersion: 1, decision: "APPROVED" as const, decidedBy: "u",
    decidedAt: "2026-11-06T02:00:00Z", comment: "Đồng ý trình cấp 2",
  }

  it("T28 the run facts, the totals with cash, the statement table with a total row, the approvals and the signature columns of both levels", () => {
    const doc = serialize(buildRunReportDoc({ run: run({ approvals: [approval] }), meta }, t))

    expect(doc).toContain("Lê Văn Cường")
    expect(doc).toContain("Kỳ tháng 10")
    expect(doc).toContain("9f2c1e7a5b3d4c8e")
    expect(doc).toContain("80.000")
    expect(doc).toContain("Đã duyệt cấp 1")
    expect(doc).not.toContain("LEVEL_1_APPROVED")
    expect(doc).toContain("Lượt duyệt")
    expect(doc).toContain("Đồng ý trình cấp 2")
    expect(doc).toContain("Lãnh đạo Trung tâm QL&ĐH (Cấp 1)")
    expect(doc).toContain("Người duyệt cấp 1")
    expect(doc).toContain("Người duyệt cấp 2")
    expect(doc).toContain("Chưa duyệt")
    expect(doc).toContain("Tổng cộng")
  })

  it("T29 for an operator accountant (no totals, no approvals) there is no totals block, no approvals table and no approval signature columns", () => {
    const doc = serialize(
      buildRunReportDoc({ run: run({ totalGrossRevenueVnd: undefined, totalNetPayableVnd: undefined, calculatedBy: undefined, calculatedByName: undefined, approvals: undefined }), meta }, t)
    )

    expect(doc).not.toContain("Lượt duyệt")
    expect(doc).not.toContain("Số liệu tổng")
    expect(doc).not.toContain("Người duyệt cấp 1")
    expect(doc).toContain("Người lập báo cáo")
    expect(doc).toContain("Xác nhận của đơn vị")
  })

  it("T36 the files of each statement come from the evidence read for it, by statement id", () => {
    const doc = serialize(buildRunReportDoc({ run: run(), evidenceByStatement: { "st-1": [evidence] }, meta }, t))

    expect(doc).toContain("doi-chieu.pdf (120.6 KB)")
  })
})

describe("debit lines (T30)", () => {
  const lines = [
    line({ settlementLineId: 1, amountVnd: 50_000, aiBoardings: 10, biDistanceKm: 12.5 }),
    line({ settlementLineId: 2, amountVnd: 100_000, aiBoardings: 20, biDistanceKm: 25 }),
    line({ settlementLineId: 3, amountVnd: 150_000, direction: "DR", aiBoardings: 30, biDistanceKm: 37.5 }),
  ]

  it("T30 the credit total and the debit line are printed apart, in the statement, the operator page and the breakdown", () => {
    const statementDoc = serialize(buildStatementReportDoc({ statement: statement(), routeTotals: [], lines, meta }, t))
    const runDoc = serialize(buildRunReportDoc({ run: run({ lines }), meta }, t))
    const breakdown = serialize(buildBreakdownReportDoc({ title: "Chi tiết", lines, meta }, t))

    for (const doc of [statementDoc, runDoc, breakdown]) {
      expect(doc).toContain("Tổng cộng (ghi có)")
      expect(doc).toContain("Ghi nợ (DR)")
      expect(doc).toMatch(/150\.000\s*đ/)
      expect(doc).toMatch(/-150\.000\s*đ/)
    }
  })
})

describe("list and breakdown (T31)", () => {
  it("T31 the list prints the period as a date range and the status in words", () => {
    const doc = serialize(buildRunListReportDoc({ runs: [run()], meta }, t))

    expect(doc).toContain("01/10/2026 – 31/10/2026")
    expect(doc).toContain("Đã duyệt cấp 1")
    expect(doc).not.toContain("LEVEL_1_APPROVED")
  })

  it("T31 the breakdown has the same frame and the total rows", () => {
    const doc = buildBreakdownReportDoc({ title: "Chi tiết", lines: [line({ amountVnd: 1_000 })], meta }, t)

    expect(doc.pageSize).toBe("A4")
    expect(serialize(doc)).toContain("Tổng cộng (ghi có)")
  })
})
