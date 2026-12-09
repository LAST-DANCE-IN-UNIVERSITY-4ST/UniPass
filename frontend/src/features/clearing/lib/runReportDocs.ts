import type { PdfContent, PdfContentNode, PdfDocDefinition } from "pdfmake/build/pdfmake"
import type {
  OperatorStatementSummary,
  SettlementLine,
  SettlementRunDetail,
  SettlementRunSummary,
  StatementEvidence,
} from "../../../types/clearing"
import type { Translate } from "../../../lib/i18n/i18nContext"
import { basisSection } from "./reportBasis"
import { formatDate, formatDateTime } from "./clearingFormat"
import {
  aggregateByRoute,
  baseDefinition,
  cell,
  figureCards,
  headerCell,
  infoTable,
  keepTogether,
  km,
  lineSums,
  lineTable,
  money,
  section,
  table,
  text,
} from "./reportDocs"
import type { ReportBranding, ReportMeta } from "./reportDocs"
import {
  approvalLevelLabel,
  approverDisplay,
  confirmerDisplay,
  decisionLabel,
  evidenceList,
  makerDisplay,
  runStatusLabel,
  statementStatusLabel,
} from "./reportLabels"

// The statement report of a run: the statements of all operators in one document, for the maker, the approvers and the regulators
// (UNI-78 Q15, Q16, Q22; UNI-98 section 5b). Pure: the data comes from the screen, which got what the caller may see (an operator
// accountant gets only the own statement, so the report then has one operator). A missing field prints "-", never another number.

export interface RunReportInput {
  run: SettlementRunDetail
  /** Evidence files of each statement by statement id; the run detail does not carry them (see loadStatementEvidence). */
  evidenceByStatement?: Record<string, StatementEvidence[]>
  meta: ReportMeta
}

const tint = (branding: ReportBranding): string => branding.soft ?? branding.line

// The facts of the run: which run, which period, who calculated it and when, its status, notes and the input hash.
function infoSection(run: SettlementRunDetail, t: Translate, branding: ReportBranding): PdfContent[] {
  return [
    section(t("report.runInfo", { fallback: "Thông tin kỳ đối soát" }), branding),
    infoTable(
      [
        [t("report.runNo", { fallback: "Mã kỳ" }), text(run.runNo)],
        [t("report.period", { fallback: "Kỳ đối soát" }), `${formatDate(run.periodStart)} – ${formatDate(run.periodEnd)}`],
        [t("report.version", { fallback: "Phiên bản" }), `V${run.runVersion}`],
        [t("report.runStatus", { fallback: "Trạng thái kỳ" }), runStatusLabel(run.status, t)],
        [t("report.calculatedBy", { fallback: "Người lập kỳ" }), makerDisplay(run.calculatedByName, run.calculatedBy)],
        [t("report.calculatedAt", { fallback: "Tính lúc" }), formatDateTime(run.calculatedAt)],
        [t("report.runNotes", { fallback: "Ghi chú kỳ" }), text(run.notes)],
        [t("report.inputHash", { fallback: "Mã băm dữ liệu đầu vào" }), text(run.inputDataHash)],
      ],
      branding
    ),
  ]
}

// The run totals; only a caller that gets them (not an operator accountant) sees them. No figure is replaced by another one.
function totalsSection(run: SettlementRunDetail, t: Translate, branding: ReportBranding): PdfContent[] {
  if (run.totalGrossRevenueVnd === undefined) return []
  return [
    section(t("report.figures", { fallback: "Số liệu tổng" }), branding),
    figureCards(
      [
        { label: t("report.gross", { fallback: "Doanh thu gốc" }), value: money(run.totalGrossRevenueVnd) },
        { label: t("report.subsidy", { fallback: "Trợ giá" }), value: money(run.totalSubsidyVnd) },
        { label: t("report.cash", { fallback: "Tiền mặt đã thu" }), value: money(run.totalCashCollectedVnd) },
        { label: t("report.deduction", { fallback: "Khấu trừ" }), value: money(run.totalDeductionVnd) },
        { label: t("report.net", { fallback: "Thực nhận" }), value: money(run.totalNetPayableVnd), strong: true },
      ],
      branding
    ),
  ]
}

// One row per statement, the operators side by side, closed by the run totals when the caller gets them.
function summarySection(run: SettlementRunDetail, statements: OperatorStatementSummary[], t: Translate, branding: ReportBranding): PdfContent[] {
  const fill = tint(branding)
  const rows: PdfContentNode[][] = statements.map((s) => [
    cell(text(s.organizationName ?? s.organizationCode)),
    cell(text(s.statementNo)),
    cell(`V${s.runVersion}`),
    cell(statementStatusLabel(s.status, s.autoConfirmed, t)),
    cell(money(s.grossRevenueVnd), "right"),
    cell(money(s.subsidyVnd ?? s.subsidyRevenueVnd), "right"),
    cell(money(s.cashCollectedVnd), "right"),
    cell(money(s.deductionVnd), "right"),
    cell(money(s.netPayableVnd), "right", true),
    cell(formatDateTime(s.confirmDeadlineAt)),
  ])
  if (run.totalGrossRevenueVnd !== undefined) {
    rows.push([
      cell(t("report.total", { fallback: "Tổng cộng" }), "left", true, fill),
      cell("", "left", false, fill),
      cell("", "left", false, fill),
      cell("", "left", false, fill),
      cell(money(run.totalGrossRevenueVnd), "right", true, fill),
      cell(money(run.totalSubsidyVnd), "right", true, fill),
      cell(money(run.totalCashCollectedVnd), "right", true, fill),
      cell(money(run.totalDeductionVnd), "right", true, fill),
      cell(money(run.totalNetPayableVnd), "right", true, fill),
      cell("", "left", false, fill),
    ])
  }
  return [
    keepTogether([
    section(t("report.statements", { fallback: "Sao kê theo đơn vị" }), branding),
    table(
      ["*", 104, 52, 74, 60, 50, 60, 50, 64, 70],
      [
        headerCell(t("report.operator", { fallback: "Đơn vị vận hành" })),
        headerCell(t("report.statementNo", { fallback: "Số sao kê" })),
        headerCell(t("report.version", { fallback: "Phiên bản" })),
        headerCell(t("report.statementStatus", { fallback: "Trạng thái sao kê" })),
        headerCell(t("report.gross", { fallback: "Doanh thu gốc" }), "right"),
        headerCell(t("report.subsidy", { fallback: "Trợ giá" }), "right"),
        headerCell(t("report.cash", { fallback: "Tiền mặt đã thu" }), "right"),
        headerCell(t("report.deduction", { fallback: "Khấu trừ" }), "right"),
        headerCell(t("report.net", { fallback: "Thực nhận" }), "right"),
        headerCell(t("report.confirmDeadline", { fallback: "Hạn xác nhận" })),
      ],
      rows
    ),
    ]),
  ]
}

// The full statement of one operator on its own page: facts, figures, statistics by route, detail by ticket and route.
function operatorSection(
  statement: OperatorStatementSummary,
  lines: SettlementLine[],
  evidence: StatementEvidence[] | undefined,
  t: Translate,
  branding: ReportBranding
): PdfContent[] {
  const routes = aggregateByRoute(lines)
  const sums = lineSums(lines)
  const fill = tint(branding)
  const confirmer = statement.autoConfirmed || statement.status === "AUTO_CONFIRMED"
    ? t("report.confirmedBySystem", { fallback: "Hệ thống (tự xác nhận)" })
    : confirmerDisplay(statement.confirmedByName, statement.confirmedBy, statement.organizationName, t)
  const content: PdfContent[] = [
    {
      text: `${t("report.operatorStatement", { fallback: "Sao kê của" })} ${text(statement.organizationName ?? statement.organizationCode)} – ${text(statement.statementNo)} (V${statement.runVersion})`,
      style: "section",
      pageBreak: "before",
    },
    infoTable(
      [
        [t("report.statementStatus", { fallback: "Trạng thái sao kê" }), statementStatusLabel(statement.status, statement.autoConfirmed, t)],
        [t("report.confirmDeadline", { fallback: "Hạn xác nhận" }), formatDateTime(statement.confirmDeadlineAt)],
        [t("report.confirmedAt", { fallback: "Xác nhận lúc" }), formatDateTime(statement.confirmedAt)],
        [t("report.confirmedBy", { fallback: "Người xác nhận" }), confirmer],
        [t("report.confirmComment", { fallback: "Ghi chú xác nhận" }), text(statement.confirmComment)],
        [t("report.evidenceFiles", { fallback: "Tệp bằng chứng" }), evidenceList(evidence ?? statement.evidenceFiles)],
      ],
      branding
    ),
    figureCards(
      [
        { label: t("report.gross", { fallback: "Doanh thu gốc" }), value: money(statement.grossRevenueVnd) },
        { label: t("report.subsidy", { fallback: "Trợ giá" }), value: money(statement.subsidyVnd ?? statement.subsidyRevenueVnd) },
        { label: t("report.cash", { fallback: "Tiền mặt đã thu" }), value: money(statement.cashCollectedVnd) },
        { label: t("report.deduction", { fallback: "Khấu trừ" }), value: money(statement.deductionVnd) },
        { label: t("report.net", { fallback: "Thực nhận" }), value: money(statement.netPayableVnd), strong: true },
      ],
      branding
    ),
  ]
  if (routes.length > 0) {
    const rows: PdfContentNode[][] = routes.map((r) => [
      cell(r.route),
      cell(r.hasBoardings ? String(r.boardings) : "-", "right"),
      cell(r.hasDistance ? km(r.distanceKm) : "-", "right"),
      cell(money(r.amountVnd), "right"),
    ])
    if (sums.debitCount > 0) {
      rows.push([
        cell(`${t("report.debitLines", { fallback: "Ghi nợ (DR)" })} – ${sums.debitCount} ${t("report.lines", { fallback: "dòng" })}`),
        cell("", "right"),
        cell("", "right"),
        cell(`-${money(sums.debitAmountVnd)}`, "right", true),
      ])
    }
    rows.push([
      cell(t("report.totalCredit", { fallback: "Tổng cộng (ghi có)" }), "left", true, fill),
      cell(sums.boardings === undefined ? "-" : String(sums.boardings), "right", true, fill),
      cell(km(sums.distanceKm), "right", true, fill),
      cell(money(sums.creditAmountVnd), "right", true, fill),
    ])
    content.push(
      section(t("report.routeSummary", { fallback: "Thống kê theo tuyến" }), branding),
      table(
        ["*", 60, 70, 90],
        [
          headerCell(t("report.route", { fallback: "Tuyến" })),
          headerCell(t("report.boardings", { fallback: "Lượt" }), "right"),
          headerCell(t("report.distance", { fallback: "Cự ly" }), "right"),
          headerCell(t("report.amount", { fallback: "Số tiền" }), "right"),
        ],
        rows
      )
    )
  }
  if (lines.length > 0) {
    content.push(section(t("report.lineDetail", { fallback: "Chi tiết theo vé và tuyến" }), branding), lineTable(lines, t, branding))
  }
  return content
}

// Who decided at each level, with the note, the reason of a rejection and the evidence, when the caller may see the approvals.
function approvalsSection(run: SettlementRunDetail, t: Translate, branding: ReportBranding): PdfContent[] {
  const approvals = [...(run.approvals ?? [])].sort(
    (a, b) => a.runVersion - b.runVersion || a.stepNo - b.stepNo || (a.decidedAt < b.decidedAt ? -1 : 1)
  )
  if (approvals.length === 0) return []
  return [
    section(t("report.approvals", { fallback: "Lượt duyệt" }), branding),
    table(
      [52, 44, 64, 130, 82, "*", 150],
      [
        headerCell(t("report.version", { fallback: "Phiên bản" })),
        headerCell(t("report.level", { fallback: "Cấp" })),
        headerCell(t("report.decision", { fallback: "Quyết định" })),
        headerCell(t("report.decidedBy", { fallback: "Người duyệt" })),
        headerCell(t("report.decidedAt", { fallback: "Thời điểm" })),
        headerCell(t("report.decisionComment", { fallback: "Ghi chú / lý do" })),
        headerCell(t("report.evidenceFiles", { fallback: "Tệp bằng chứng" })),
      ],
      approvals.map((a) => [
        cell(`V${a.runVersion}`),
        cell(approvalLevelLabel(a.stepNo, t)),
        cell(decisionLabel(a.decision, t), "left", true),
        cell(`${approverDisplay(a).name}
${approverDisplay(a).organization}`),
        cell(formatDateTime(a.decidedAt)),
        cell(text(a.comment)),
        cell(evidenceList(a.evidenceFiles)),
      ])
    ),
  ]
}

/** The statements of every operator of the run in one document: facts, totals, summary, one page per operator, the approvals. Source: UNI-78 SPECS Q15, Q16, Q20, Q22; UNI-98 Q16, Q18. */
export function buildRunReportDoc(input: RunReportInput, t: Translate): PdfDocDefinition {
  const { run, meta, evidenceByStatement } = input
  const { branding } = meta
  const statements = run.statements ?? []
  const lines = run.lines ?? []
  const content: PdfContent[] = [
    { text: t("report.runTitle", { fallback: "BÁO CÁO SAO KÊ KỲ ĐỐI SOÁT DOANH THU" }), style: "title" },
    { text: `${text(run.runNo)} • V${run.runVersion}`, style: "subtitle" },
    ...basisSection("run", t, branding),
    ...infoSection(run, t, branding),
    ...totalsSection(run, t, branding),
    ...summarySection(run, statements, t, branding),
    ...statements.flatMap((statement) =>
      operatorSection(
        statement,
        lines.filter((line) => line.organizationId === statement.organizationId),
        evidenceByStatement?.[String(statement.operatorStatementId)],
        t,
        branding
      )
    ),
    ...approvalsSection(run, t, branding),
  ]
  // The signature block gets one column per approval level only when the caller sees the approvals (an operator accountant does not).
  const current = run.approvals?.filter((approval) => approval.runVersion === run.runVersion)
  return baseDefinition(`${run.runNo}`, content, meta, t, current)
}

export interface BreakdownReportInput {
  title: string
  lines: SettlementLine[]
  meta: ReportMeta
}

/** The calculation detail of a run, or of one operator, by ticket and route: what the breakdown table shows. Source: UNI-78 SPECS Q23; UNI-98 Q15. */
export function buildBreakdownReportDoc(input: BreakdownReportInput, t: Translate): PdfDocDefinition {
  const { title, lines, meta } = input
  const { branding } = meta
  const content: PdfContent[] = [
    { text: title, style: "title" },
    ...basisSection("statement", t, branding),
    section(t("report.lineDetail", { fallback: "Chi tiết theo vé và tuyến" }), branding),
    lines.length > 0 ? lineTable(lines, t, branding) : { text: t("report.noLines", { fallback: "Chưa có dữ liệu phân bổ." }) },
  ]
  return baseDefinition(title, content, meta, t)
}

export interface RunListReportInput {
  runs: SettlementRunSummary[]
  meta: ReportMeta
}

/** The list of clearing runs as shown on the settlement screen, one row per run, the period as a date range. Source: UNI-78 SPECS Q23; UNI-98 Q19. */
export function buildRunListReportDoc(input: RunListReportInput, t: Translate): PdfDocDefinition {
  const { runs, meta } = input
  const { branding } = meta
  const title = t("report.runListTitle", { fallback: "DANH SÁCH KỲ ĐỐI SOÁT DOANH THU" })
  const content: PdfContent[] = [
    { text: title, style: "title" },
    ...basisSection("run", t, branding),
    section(t("report.runListSection", { fallback: "Các kỳ đối soát" }), branding),
    table(
      [86, 104, 52, 70, 70, 66, 70, 50, 50, 90],
      [
        headerCell(t("report.runNo", { fallback: "Mã kỳ" })),
        headerCell(t("report.period", { fallback: "Kỳ đối soát" })),
        headerCell(t("report.version", { fallback: "Phiên bản" })),
        headerCell(t("report.runStatus", { fallback: "Trạng thái kỳ" })),
        headerCell(t("report.gross", { fallback: "Doanh thu gốc" }), "right"),
        headerCell(t("report.subsidy", { fallback: "Trợ giá" }), "right"),
        headerCell(t("report.net", { fallback: "Thực nhận" }), "right"),
        headerCell(t("report.confirmedCount", { fallback: "Đã xác nhận" }), "right"),
        headerCell(t("report.disputedCount", { fallback: "Khiếu nại" }), "right"),
        headerCell(t("report.updatedAt", { fallback: "Cập nhật" })),
      ],
      runs.map((r) => [
        cell(text(r.runNo)),
        cell(`${formatDate(r.periodStart)} – ${formatDate(r.periodEnd)}`),
        cell(`V${r.runVersion}`),
        cell(runStatusLabel(r.status, t)),
        cell(money(r.totalGrossRevenueVnd), "right"),
        cell(money(r.totalSubsidyVnd), "right"),
        cell(money(r.totalNetPayableVnd), "right", true),
        cell(`${text(r.confirmedStatementsCount)}/${text(r.totalStatementsCount)}`, "right"),
        cell(text(r.disputedStatementsCount), "right"),
        cell(formatDateTime(r.updatedAt)),
      ])
    ),
  ]
  return baseDefinition(title, content, meta, t)
}
