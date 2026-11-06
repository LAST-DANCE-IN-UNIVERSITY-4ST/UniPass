import type { PdfContent, PdfDocDefinition } from "pdfmake/build/pdfmake"
import type {
  OperatorStatementSummary,
  SettlementLine,
  SettlementRunDetail,
  SettlementRunSummary,
} from "../../../types/clearing"
import type { Translate } from "../../../lib/i18n/i18nContext"
import { basisSection } from "./reportBasis"
import { formatDateTime, formatPeriodMonth } from "./clearingFormat"
import {
  aggregateByRoute,
  baseDefinition,
  cell,
  headerCell,
  infoTable,
  km,
  lineTable,
  money,
  table,
  text,
} from "./reportDocs"
import type { ReportMeta } from "./reportDocs"

// The statement report of a run: the statements of all operators in one document, for the maker, the approvers and the regulators
// (UNI-78 Q15, Q16, Q22). Pure: the data comes from the screen, which got what the caller may see (an operator accountant gets only
// the own statement, so the report then has one operator).

export interface RunReportInput {
  run: SettlementRunDetail
  meta: ReportMeta
}

function infoSection(run: SettlementRunDetail, t: Translate): PdfContent[] {
  return [
    infoTable([
      [t("report.runNo", { fallback: "Mã kỳ" }), text(run.runNo)],
      [t("report.period", { fallback: "Kỳ đối soát" }), `${text(run.periodStart)} – ${text(run.periodEnd)}`],
      [t("report.version", { fallback: "Phiên bản" }), `V${run.runVersion}`],
      [t("report.runStatus", { fallback: "Trạng thái kỳ" }), text(run.status)],
      [t("report.calculatedAt", { fallback: "Tính lúc" }), formatDateTime(run.calculatedAt)],
    ]),
  ]
}

// The run totals; only a caller that gets them (not an operator accountant) sees them.
function totalsSection(run: SettlementRunDetail, t: Translate): PdfContent[] {
  if (run.totalGrossRevenueVnd === undefined) return []
  return [
    { text: t("report.figures", { fallback: "Số liệu tổng" }), style: "section" },
    table(
      ["*", "*", "*", "*"],
      [
        headerCell(t("report.gross", { fallback: "Doanh thu gốc" }), "right"),
        headerCell(t("report.subsidy", { fallback: "Trợ giá" }), "right"),
        headerCell(t("report.deduction", { fallback: "Khấu trừ" }), "right"),
        headerCell(t("report.net", { fallback: "Thực nhận" }), "right"),
      ],
      [
        [
          cell(money(run.totalGrossRevenueVnd), "right"),
          cell(money(run.totalSubsidyVnd), "right"),
          cell(money(run.totalDeductionVnd), "right"),
          cell(money(run.totalNetPayableVnd), "right", true),
        ],
      ]
    ),
  ]
}

// One row per statement: the two operators side by side.
function summarySection(statements: OperatorStatementSummary[], t: Translate): PdfContent[] {
  return [
    { text: t("report.statements", { fallback: "Sao kê theo đơn vị" }), style: "section" },
    table(
      ["*", 120, 40, 70, 80, 70, 70, 80],
      [
        headerCell(t("report.operator", { fallback: "Đơn vị vận hành" })),
        headerCell(t("report.statementNo", { fallback: "Số sao kê" })),
        headerCell(t("report.version", { fallback: "Phiên bản" })),
        headerCell(t("report.statementStatus", { fallback: "Trạng thái sao kê" })),
        headerCell(t("report.gross", { fallback: "Doanh thu gốc" }), "right"),
        headerCell(t("report.subsidy", { fallback: "Trợ giá" }), "right"),
        headerCell(t("report.deduction", { fallback: "Khấu trừ" }), "right"),
        headerCell(t("report.net", { fallback: "Thực nhận" }), "right"),
      ],
      statements.map((s) => [
        cell(text(s.organizationName ?? s.organizationCode)),
        cell(text(s.statementNo)),
        cell(`V${s.runVersion}`),
        cell(text(s.status)),
        cell(money(s.grossRevenueVnd), "right"),
        cell(money(s.subsidyVnd ?? s.subsidyRevenueVnd), "right"),
        cell(money(s.deductionVnd), "right"),
        cell(money(s.netPayableVnd ?? s.grossRevenueVnd), "right", true),
      ])
    ),
  ]
}

// The full statement of one operator on its own page: figures, statistics by route, detail by ticket and route.
function operatorSection(statement: OperatorStatementSummary, lines: SettlementLine[], t: Translate): PdfContent[] {
  const routes = aggregateByRoute(lines)
  const content: PdfContent[] = [
    {
      text: `${t("report.operatorStatement", { fallback: "Sao kê của" })} ${text(statement.organizationName ?? statement.organizationCode)} – ${text(statement.statementNo)} (V${statement.runVersion})`,
      style: "section",
      pageBreak: "before",
    },
    infoTable([[t("report.statementStatus", { fallback: "Trạng thái sao kê" }), text(statement.status)]]),
    table(
      ["*", "*", "*", "*", "*"],
      [
        headerCell(t("report.gross", { fallback: "Doanh thu gốc" }), "right"),
        headerCell(t("report.subsidy", { fallback: "Trợ giá" }), "right"),
        headerCell(t("report.cash", { fallback: "Tiền mặt đã thu" }), "right"),
        headerCell(t("report.deduction", { fallback: "Khấu trừ" }), "right"),
        headerCell(t("report.net", { fallback: "Thực nhận" }), "right"),
      ],
      [
        [
          cell(money(statement.grossRevenueVnd), "right"),
          cell(money(statement.subsidyVnd ?? statement.subsidyRevenueVnd), "right"),
          cell(money(statement.cashCollectedVnd), "right"),
          cell(money(statement.deductionVnd), "right"),
          cell(money(statement.netPayableVnd ?? statement.grossRevenueVnd), "right", true),
        ],
      ]
    ),
  ]
  if (routes.length > 0) {
    content.push(
      { text: t("report.routeSummary", { fallback: "Thống kê theo tuyến" }), style: "section" },
      table(
        ["*", 60, 70, 90],
        [
          headerCell(t("report.route", { fallback: "Tuyến" })),
          headerCell(t("report.boardings", { fallback: "Lượt" }), "right"),
          headerCell(t("report.distance", { fallback: "Cự ly" }), "right"),
          headerCell(t("report.amount", { fallback: "Số tiền" }), "right"),
        ],
        routes.map((r) => [
          cell(r.route),
          cell(r.hasBoardings ? String(r.boardings) : "-", "right"),
          cell(r.hasDistance ? km(r.distanceKm) : "-", "right"),
          cell(money(r.amountVnd), "right"),
        ])
      )
    )
  }
  if (lines.length > 0) {
    content.push({ text: t("report.lineDetail", { fallback: "Chi tiết theo vé và tuyến" }), style: "section" }, lineTable(lines, t))
  }
  return content
}

// Who decided at each level, when the caller may see the approvals (an operator accountant gets none).
function approvalsSection(run: SettlementRunDetail, t: Translate): PdfContent[] {
  const approvals = run.approvals ?? []
  if (approvals.length === 0) return []
  return [
    { text: t("report.approvals", { fallback: "Lượt duyệt" }), style: "section" },
    table(
      [50, 80, "*", 110],
      [
        headerCell(t("report.level", { fallback: "Cấp" })),
        headerCell(t("report.decision", { fallback: "Quyết định" })),
        headerCell(t("report.decidedBy", { fallback: "Người duyệt" })),
        headerCell(t("report.decidedAt", { fallback: "Thời điểm" })),
      ],
      approvals.map((a) => [
        cell(String(a.stepNo)),
        cell(a.decision),
        cell(text(a.decidedByName ?? a.organizationCode)),
        cell(formatDateTime(a.decidedAt)),
      ])
    ),
  ]
}

/** The statements of every operator of the run in one document: summary, then one page per operator, then the approvals. Source: UNI-78 SPECS Q15, Q16, Q20, Q22. */
export function buildRunReportDoc(input: RunReportInput, t: Translate): PdfDocDefinition {
  const { run, meta } = input
  const statements = run.statements ?? []
  const lines = run.lines ?? []
  const content: PdfContent[] = [
    { text: t("report.runTitle", { fallback: "BÁO CÁO SAO KÊ KỲ ĐỐI SOÁT DOANH THU" }), style: "title" },
    ...basisSection("run", t, meta.branding),
    ...infoSection(run, t),
    ...totalsSection(run, t),
    ...summarySection(statements, t),
    ...statements.flatMap((statement) =>
      operatorSection(
        statement,
        lines.filter((line) => line.organizationId === statement.organizationId),
        t
      )
    ),
    ...approvalsSection(run, t),
  ]
  return baseDefinition(`${run.runNo}`, content, meta, t)
}

export interface BreakdownReportInput {
  title: string
  lines: SettlementLine[]
  meta: ReportMeta
}

/** The calculation detail of a run, or of one operator, by ticket and route: what the breakdown table shows. Source: UNI-78 SPECS Q23. */
export function buildBreakdownReportDoc(input: BreakdownReportInput, t: Translate): PdfDocDefinition {
  const { title, lines, meta } = input
  const content: PdfContent[] = [
    { text: title, style: "title" },
    ...basisSection("statement", t, meta.branding),
    { text: t("report.lineDetail", { fallback: "Chi tiết theo vé và tuyến" }), style: "section" },
    lines.length > 0 ? lineTable(lines, t) : { text: t("report.noLines", { fallback: "Chưa có dữ liệu phân bổ." }) },
  ]
  return baseDefinition(title, content, meta, t)
}

export interface RunListReportInput {
  runs: SettlementRunSummary[]
  meta: ReportMeta
}

/** The list of clearing runs as shown on the settlement screen, one row per run. Source: UNI-78 SPECS Q23. */
export function buildRunListReportDoc(input: RunListReportInput, t: Translate): PdfDocDefinition {
  const { runs, meta } = input
  const title = t("report.runListTitle", { fallback: "DANH SÁCH KỲ ĐỐI SOÁT DOANH THU" })
  const content: PdfContent[] = [
    { text: title, style: "title" },
    ...basisSection("run", t, meta.branding),
    table(
      [90, 50, 36, 70, 80, 80, 70, 50, 50, 90],
      [
        headerCell(t("report.runNo", { fallback: "Mã kỳ" })),
        headerCell(t("report.period", { fallback: "Kỳ đối soát" })),
        headerCell(t("report.version", { fallback: "Phiên bản" })),
        headerCell(t("report.runStatus", { fallback: "Trạng thái kỳ" })),
        headerCell(t("report.gross", { fallback: "Doanh thu gốc" }), "right"),
        headerCell(t("report.net", { fallback: "Thực nhận" }), "right"),
        headerCell(t("report.subsidy", { fallback: "Trợ giá" }), "right"),
        headerCell(t("report.confirmedCount", { fallback: "Đã xác nhận" }), "right"),
        headerCell(t("report.disputedCount", { fallback: "Khiếu nại" }), "right"),
        headerCell(t("report.updatedAt", { fallback: "Cập nhật" })),
      ],
      runs.map((r) => [
        cell(text(r.runNo)),
        cell(formatPeriodMonth(r.periodStart)),
        cell(`V${r.runVersion}`),
        cell(text(r.status)),
        cell(money(r.totalGrossRevenueVnd), "right"),
        cell(money(r.totalNetPayableVnd ?? r.totalGrossRevenueVnd), "right"),
        cell(money(r.totalSubsidyVnd), "right"),
        cell(`${text(r.confirmedStatementsCount)}/${text(r.totalStatementsCount)}`, "right"),
        cell(text(r.disputedStatementsCount), "right"),
        cell(formatDateTime(r.updatedAt)),
      ])
    ),
  ]
  return baseDefinition(title, content, meta, t)
}
