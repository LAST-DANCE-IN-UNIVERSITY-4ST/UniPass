import type { PdfContent, PdfContentNode, PdfDocDefinition } from "pdfmake/build/pdfmake"
import type {
  OperatorStatementSummary,
  SettlementLine,
  StatementProgress,
  StatementRouteItem,
} from "../../../types/clearing"
import type { Translate } from "../../../lib/i18n/i18nContext"
import { basisSection } from "./reportBasis"
import {
  formatDateTime,
  formatMoneyVnd,
  formatRevenueClass,
  resolveRouteDisplayName,
} from "./clearingFormat"

// Builds the PDF content of the statement and run reports (UNI-78 Q15–Q18). Pure: it only lays out what the API returned.
// Money and distance are printed as the API sent them; a missing field prints "-", never a guessed number.

const DASH = "-"

/** Logo and colors of the report: the logo comes from /images, the colors from the design tokens at print time. */
export interface ReportBranding {
  logoSvg?: string
  primary: string
  muted: string
  line: string
}

export interface ReportMeta {
  printedBy?: string
  printedAt: string
  printedAtIso: string
  branding: ReportBranding
}

export interface StatementReportInput {
  statement: OperatorStatementSummary
  routeItems: StatementRouteItem[]
  lines: SettlementLine[]
  progress?: StatementProgress
  meta: ReportMeta
}

export const money = (value?: number | null): string => (value === undefined || value === null ? DASH : formatMoneyVnd(value))
export const text = (value?: string | number | null): string =>
  value === undefined || value === null || value === "" ? DASH : String(value)

// Kilometres with one decimal, from metres when the API sends metres only.
export function km(distanceKm?: number | null, distanceM?: number | null): string {
  const value = distanceKm ?? (distanceM !== undefined && distanceM !== null ? distanceM / 1000 : undefined)
  if (value === undefined || Number.isNaN(value)) return DASH
  return `${(Math.round(value * 10) / 10).toLocaleString("vi-VN", { maximumFractionDigits: 1 })} km`
}

export const headerCell = (label: string, alignment: "left" | "right" = "left"): PdfContentNode => ({
  text: label,
  style: "tableHeader",
  alignment,
})

export const cell = (value: string, alignment: "left" | "right" = "left", bold = false): PdfContentNode => ({
  text: value,
  alignment,
  bold,
})

export function table(widths: (string | number)[], head: PdfContentNode[], rows: PdfContentNode[][]): PdfContentNode {
  return { table: { headerRows: 1, widths, body: [head, ...rows] }, layout: "lightHorizontalLines", margin: [0, 0, 0, 12] }
}

export function infoTable(rows: [string, string][]): PdfContentNode {
  return {
    table: {
      widths: [150, "*"],
      body: rows.map(([label, value]) => [{ text: label, bold: true }, { text: value }]),
    },
    layout: "noBorders",
    margin: [0, 0, 0, 12],
  }
}

// "Hanoi, day D month M year Y" for the signature block, from the print time.
function dateLine(meta: ReportMeta, t: Translate): string {
  const d = new Date(meta.printedAtIso)
  return t("report.dateLine", {
    fallback: "Hà Nội, ngày {{day}} tháng {{month}} năm {{year}}",
    day: d.getDate(),
    month: d.getMonth() + 1,
    year: d.getFullYear(),
  })
}

// The shared template: letterhead with logo on every page, centered title, signature block, footer with page numbers.
export function baseDefinition(title: string, content: PdfContent[], meta: ReportMeta, t: Translate): PdfDocDefinition {
  const { branding } = meta
  const pageWidth = 786
  const signature: PdfContentNode = {
    unbreakable: true,
    margin: [0, 18, 0, 0],
    stack: [
      { text: dateLine(meta, t), alignment: "right", margin: [0, 0, 0, 8] },
      {
        columnGap: 40,
        columns: [
          {
            width: "*",
            stack: [
              { text: t("report.signCreator", { fallback: "Người lập báo cáo" }), bold: true, alignment: "center" },
              { text: t("report.signHint", { fallback: "(Ký, ghi rõ họ tên)" }), alignment: "center", fontSize: 8, color: branding.muted },
              { text: meta.printedBy ?? "", alignment: "center", margin: [0, 44, 0, 0] },
            ],
          },
          {
            width: "*",
            stack: [
              { text: t("report.signConfirm", { fallback: "Xác nhận của đơn vị" }), bold: true, alignment: "center" },
              { text: t("report.signHint", { fallback: "(Ký, ghi rõ họ tên)" }), alignment: "center", fontSize: 8, color: branding.muted },
            ],
          },
        ],
      },
    ],
  }
  return {
    info: { title, author: meta.printedBy },
    pageSize: "A4",
    pageOrientation: "landscape",
    pageMargins: [28, 66, 28, 40],
    defaultStyle: { font: "Roboto", fontSize: 9 },
    styles: {
      title: { fontSize: 15, bold: true, alignment: "center", color: branding.primary, margin: [0, 6, 0, 10] },
      subtitle: { fontSize: 11, bold: true, alignment: "center", color: branding.muted, margin: [0, -4, 0, 8] },
      section: { fontSize: 11, bold: true, color: branding.primary, margin: [0, 6, 0, 6] },
      tableHeader: { bold: true, fillColor: branding.primary, color: "white" },
    },
    header: () => ({
      margin: [28, 18, 28, 0],
      stack: [
        {
          columnGap: 8,
          columns: [
            branding.logoSvg ? { svg: branding.logoSvg, width: 34 } : { text: "", width: 34 },
            {
              width: "*",
              stack: [
                { text: t("layout.brandTitle", { fallback: "UniPass" }), bold: true, fontSize: 13, color: branding.primary },
                {
                  text: t("layout.brandSubtitle", { fallback: "Hệ thống Vé điện tử Liên thông Hà Nội" }),
                  fontSize: 8,
                  color: branding.muted,
                },
              ],
            },
            {
              width: 220,
              text: t("report.docLabel", { fallback: "Báo cáo đối soát doanh thu" }),
              alignment: "right",
              fontSize: 8,
              color: branding.muted,
              margin: [0, 10, 0, 0],
            },
          ],
        },
        {
          canvas: [{ type: "line", x1: 0, y1: 0, x2: pageWidth, y2: 0, lineWidth: 1.2, lineColor: branding.primary }],
          margin: [0, 4, 0, 0],
        },
      ],
    }),
    content: [...content, signature],
    footer: (currentPage, pageCount) => ({
      margin: [28, 8, 28, 0],
      columns: [
        {
          width: "*",
          text: `${t("report.printedAt", { fallback: "In lúc" })} ${meta.printedAt}${meta.printedBy ? ` • ${meta.printedBy}` : ""}`,
          fontSize: 8,
          color: branding.muted,
        },
        { width: 80, text: `${currentPage}/${pageCount}`, alignment: "right", fontSize: 8, color: branding.muted },
      ],
    }),
  }
}

export function lineRoute(line: SettlementLine): string {
  const resolved = resolveRouteDisplayName({
    routeName: line.routeName,
    routeCode: line.routeCode,
    routeId: line.routeId,
    orgCode: line.organizationCode,
    orgName: line.organizationName,
  })
  return resolved.routeCode ? `${resolved.displayName} (${resolved.routeCode})` : resolved.displayName
}

// One row per settlement line, with only what the API sends for the ticket, the route, the operator and the distance.
function lineRows(lines: SettlementLine[]): PdfContentNode[][] {
  return lines.map((line) => [
    cell(text(line.ticketNo ?? line.ticketCode)),
    cell(text(line.passengerName)),
    cell(text(line.ticketName)),
    cell(lineRoute(line)),
    cell(text(line.organizationName ?? line.organizationCode)),
    cell(formatRevenueClass(line.revenueClass).title),
    cell(text(line.aiBoardings), "right"),
    cell(km(line.biDistanceKm, line.totalDistanceM), "right"),
    cell(text(line.unitPriceModeText)),
    cell(`${line.direction === "DR" ? "-" : ""}${money(line.amountVnd)}`, "right"),
  ])
}

export function lineTable(lines: SettlementLine[], t: Translate): PdfContentNode {
  return table(
    [60, 70, 60, "*", 80, 70, 36, 44, 80, 62],
    [
      headerCell(t("report.ticketNo", { fallback: "Mã vé" })),
      headerCell(t("report.ticketOwner", { fallback: "Chủ vé" })),
      headerCell(t("report.ticketType", { fallback: "Loại vé" })),
      headerCell(t("report.route", { fallback: "Tuyến" })),
      headerCell(t("report.operator", { fallback: "Đơn vị vận hành" })),
      headerCell(t("report.revenueClass", { fallback: "Loại doanh thu" })),
      headerCell(t("report.boardings", { fallback: "Lượt" }), "right"),
      headerCell(t("report.distance", { fallback: "Cự ly" }), "right"),
      headerCell(t("report.unitPrice", { fallback: "Đơn giá" })),
      headerCell(t("report.amount", { fallback: "Số tiền" }), "right"),
    ],
    lineRows(lines)
  )
}

/** The statement of one operator: header, figures, route summary and the detail lines. Source: UNI-78 SPECS Q16. */
export function buildStatementReportDoc(input: StatementReportInput, t: Translate): PdfDocDefinition {
  const { statement, routeItems, lines, progress, meta } = input
  const net = statement.netPayableVnd ?? statement.grossRevenueVnd
  const boardings = routeItems.reduce((acc, r) => acc + r.boardingsCount, 0)
  const distanceKm = routeItems.reduce((acc, r) => acc + (r.totalDistanceKm ?? 0), 0)
  const amount = routeItems.reduce((acc, r) => acc + (r.amountVnd ?? 0), 0)

  const confirmed = progress?.statements.filter((s) => s.status === "CONFIRMED" || s.status === "AUTO_CONFIRMED").length
  const info: [string, string][] = [
    [t("report.statementNo", { fallback: "Số sao kê" }), text(statement.statementNo)],
    [
      t("report.operator", { fallback: "Đơn vị vận hành" }),
      text(statement.organizationName ?? statement.organizationCode),
    ],
    [t("report.version", { fallback: "Phiên bản" }), `V${statement.runVersion}`],
    [t("report.statementStatus", { fallback: "Trạng thái sao kê" }), text(statement.status)],
    [t("report.confirmedAt", { fallback: "Xác nhận lúc" }), formatDateTime(statement.confirmedAt)],
  ]
  if (progress) {
    info.push([
      t("report.progress", { fallback: "Tiến độ kỳ" }),
      `${progress.runStatus} • V${progress.runVersion}${
        confirmed !== undefined ? ` • ${confirmed}/${progress.statements.length} ${t("report.statementsConfirmed", { fallback: "sao kê đã xác nhận" })}` : ""
      }`,
    ])
  }

  const routeRows = routeItems.map((r) => [
    cell(text(r.routeCode)),
    cell(text(r.routeName)),
    cell(text(r.modeName ?? r.transportMode)),
    cell(String(r.boardingsCount), "right"),
    cell(km(r.totalDistanceKm, r.totalDistanceM), "right"),
    cell(money(r.amountVnd), "right"),
  ])
  routeRows.push([
    cell(t("report.total", { fallback: "Tổng cộng" }), "left", true),
    cell(""),
    cell(""),
    cell(String(boardings), "right", true),
    cell(km(distanceKm), "right", true),
    cell(money(amount), "right", true),
  ])

  const content: PdfContent[] = [
    { text: t("report.statementTitle", { fallback: "BÁO CÁO CHI TIẾT SAO KÊ ĐƠN VỊ VẬN HÀNH" }), style: "title" },
    ...basisSection("statement", t, meta.branding),
    infoTable(info),
    { text: t("report.figures", { fallback: "Số liệu tổng" }), style: "section" },
    table(
      ["*", "*", "*", "*", "*", "*", "*"],
      [
        headerCell(t("report.gross", { fallback: "Doanh thu gốc" }), "right"),
        headerCell(t("report.subsidy", { fallback: "Trợ giá" }), "right"),
        headerCell(t("report.cash", { fallback: "Tiền mặt đã thu" }), "right"),
        headerCell(t("report.deduction", { fallback: "Khấu trừ" }), "right"),
        headerCell(t("report.net", { fallback: "Thực nhận" }), "right"),
        headerCell(t("report.boardings", { fallback: "Lượt" }), "right"),
        headerCell(t("report.distance", { fallback: "Cự ly" }), "right"),
      ],
      [
        [
          cell(money(statement.grossRevenueVnd), "right"),
          cell(money(statement.subsidyVnd ?? statement.subsidyRevenueVnd), "right"),
          cell(money(statement.cashCollectedVnd), "right"),
          cell(money(statement.deductionVnd), "right"),
          cell(money(net), "right", true),
          cell(String(boardings), "right"),
          cell(km(distanceKm), "right"),
        ],
      ]
    ),
    { text: t("report.routeSummary", { fallback: "Thống kê theo tuyến" }), style: "section" },
    table(
      [70, "*", 90, 50, 70, 90],
      [
        headerCell(t("report.routeCode", { fallback: "Mã tuyến" })),
        headerCell(t("report.routeName", { fallback: "Tên tuyến" })),
        headerCell(t("report.mode", { fallback: "Loại hình" })),
        headerCell(t("report.boardings", { fallback: "Lượt" }), "right"),
        headerCell(t("report.distance", { fallback: "Cự ly" }), "right"),
        headerCell(t("report.amount", { fallback: "Số tiền" }), "right"),
      ],
      routeRows
    ),
  ]
  if (lines.length > 0) {
    content.push(
      { text: t("report.lineDetail", { fallback: "Chi tiết theo vé và tuyến" }), style: "section" },
      lineTable(lines, t)
    )
  }
  return baseDefinition(`${statement.statementNo}`, content, meta, t)
}

export interface RouteAggregate {
  organization: string
  route: string
  boardings: number
  hasBoardings: boolean
  distanceKm: number
  hasDistance: boolean
  amountVnd: number
}

// Groups the credit lines of the run by operator and route (DR lines are not netted here: no rule for it in the spec).
export function aggregateByRoute(lines: SettlementLine[]): RouteAggregate[] {
  const map = new Map<string, RouteAggregate>()
  for (const line of lines) {
    if (line.direction === "DR") continue
    const organization = text(line.organizationName ?? line.organizationCode)
    const route = lineRoute(line)
    const key = `${organization}|${route}`
    const entry =
      map.get(key) ?? { organization, route, boardings: 0, hasBoardings: false, distanceKm: 0, hasDistance: false, amountVnd: 0 }
    if (line.aiBoardings !== undefined) {
      entry.boardings += line.aiBoardings
      entry.hasBoardings = true
    }
    const distance = line.biDistanceKm ?? (line.totalDistanceM !== undefined ? line.totalDistanceM / 1000 : undefined)
    if (distance !== undefined) {
      entry.distanceKm += distance
      entry.hasDistance = true
    }
    entry.amountVnd += line.amountVnd
    map.set(key, entry)
  }
  return Array.from(map.values()).sort((a, b) => `${a.organization}${a.route}`.localeCompare(`${b.organization}${b.route}`))
}
