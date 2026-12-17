import type {
  PdfContent,
  PdfContentNode,
  PdfDocDefinition,
} from "pdfmake/build/pdfmake";
import type {
  OperatorStatementSummary,
  SettlementApproval,
  SettlementLine,
  StatementEvidence,
  StatementProgress,
  StatementRouteTotal,
} from "../../../types/clearing";
import type { Translate } from "../../../lib/i18n/i18nContext";
import { riderSummary } from "./lineMetrics";
import { basisSection } from "./reportBasis";
import {
  routeShareChart,
  seriesColors,
  shareChart,
  type ShareRow,
  type ShareSlice,
} from "./reportCharts";
import {
  formatDateTime,
  formatMoneyVnd,
  formatRevenueClass,
  resolveRouteDisplayName,
} from "./clearingFormat";
import {
  approvalLevelLabel,
  approverDisplay,
  confirmerDisplay,
  decisionLabel,
  evidenceList,
  runStatusLabel,
  statementStatusLabel,
} from "./reportLabels";

// Builds the PDF content of the statement and run reports (UNI-78 Q15–Q18; UNI-98 section 5b). Pure: it only lays out what the API returned.
// Money and distance are printed as the API sent them; a missing field prints "-", never a guessed number (UNI-78 Q16, UNI-98 B11).

const DASH = "-";
const PAGE_WIDTH = 786;
// A line with no words, so every signature column has the same height and the names line up.
const BLANK_LINE = " ";

/** Logo and colors of the report: the logo comes from /images, the colors from the design tokens at print time. */
export interface ReportBranding {
  logoSvg?: string;
  primary: string;
  muted: string;
  line: string;
  /** Light tint of the primary color, for label cells and the highlighted figure. Falls back to `line`. */
  soft?: string;
  /** Very light grey, for the figure cards. Falls back to `line`. */
  zebra?: string;
  /** The five series colors of the charts (tokens --color-chart-1..5). Falls back to plain names. */
  chart?: string[];
}

export interface ReportMeta {
  printedBy?: string;
  printedAt: string;
  printedAtIso: string;
  branding: ReportBranding;
}

export interface StatementReportInput {
  statement: OperatorStatementSummary;
  /** The evidence files of the statement; the statement detail sends them next to the statement, not inside it. */
  evidenceFiles?: StatementEvidence[];
  /** Boardings, distance and money per route over all the revenue lines of the operator (UNI-99-ui SPECS §1C.2). */
  routeTotals: StatementRouteTotal[];
  /** The number of root ticket rows of the breakdown table, the "Tổng số vé" of the screen (UNI-99-ui SPECS §1C.7). */
  totalTickets?: number;
  lines: SettlementLine[];
  progress?: StatementProgress;
  meta: ReportMeta;
}

export const money = (value?: number | null): string =>
  value === undefined || value === null ? DASH : formatMoneyVnd(value);
export const text = (value?: string | number | null): string =>
  value === undefined || value === null || value === "" ? DASH : String(value);

// Kilometres with one decimal, from metres when the API sends metres only.
export function km(
  distanceKm?: number | null,
  distanceM?: number | null,
): string {
  const value =
    distanceKm ??
    (distanceM !== undefined && distanceM !== null
      ? distanceM / 1000
      : undefined);
  if (value === undefined || Number.isNaN(value)) return DASH;
  return `${(Math.round(value * 10) / 10).toLocaleString("vi-VN", { maximumFractionDigits: 1 })} km`;
}

const softOf = (b: ReportBranding): string => b.soft ?? b.line;
const zebraOf = (b: ReportBranding): string => b.zebra ?? b.line;

export const headerCell = (
  label: string,
  alignment: "left" | "right" = "left",
): PdfContentNode => ({
  text: label,
  style: "tableHeader",
  alignment,
});

export const cell = (
  value: string,
  alignment: "left" | "right" = "left",
  bold = false,
  fillColor?: string,
): PdfContentNode => ({
  text: value,
  alignment,
  bold,
  ...(fillColor ? { fillColor } : {}),
});

export function table(
  widths: (string | number)[],
  head: PdfContentNode[],
  rows: PdfContentNode[][],
): PdfContentNode {
  return {
    table: { headerRows: 1, widths, body: [head, ...rows] },
    layout: "lightHorizontalLines",
    margin: [0, 0, 0, 12],
  };
}

/** Keeps a heading and the short table under it on one page. */
export function keepTogether(nodes: PdfContent[]): PdfContentNode {
  return { unbreakable: true, stack: nodes };
}

/** A section heading with a thin rule under it. */
export function section(
  label: string,
  branding: ReportBranding,
): PdfContentNode {
  return {
    stack: [
      { text: label, style: "section" },
      {
        canvas: [
          {
            type: "line",
            x1: 0,
            y1: 0,
            x2: PAGE_WIDTH,
            y2: 0,
            lineWidth: 0.6,
            lineColor: branding.line,
          },
        ],
        margin: [0, -4, 0, 6],
      },
    ],
  };
}

/**
 * The facts of a report as a label and value grid, two pairs per row. A long value (more than one line) takes the whole row.
 * With the branding the label cells are tinted.
 */
export function infoTable(
  rows: [string, string][],
  branding?: ReportBranding,
): PdfContentNode {
  const labelFill = branding ? softOf(branding) : undefined;
  const label = (value: string): PdfContentNode => ({
    text: value,
    bold: true,
    ...(branding ? { color: branding.muted } : {}),
    ...(labelFill ? { fillColor: labelFill } : {}),
  });
  const body: PdfContent[][] = [];
  let pending: [string, string] | undefined;
  const isWide = (value: string): boolean =>
    value.includes("\n") || value.length > 48;
  for (const row of rows) {
    if (isWide(row[1])) {
      if (pending) {
        body.push([
          label(pending[0]),
          { text: pending[1] },
          label(""),
          { text: "" },
        ]);
        pending = undefined;
      }
      body.push([label(row[0]), { text: row[1], colSpan: 3 }, {}, {}]);
    } else if (pending) {
      body.push([
        label(pending[0]),
        { text: pending[1] },
        label(row[0]),
        { text: row[1] },
      ]);
      pending = undefined;
    } else {
      pending = row;
    }
  }
  if (pending)
    body.push([label(pending[0]), { text: pending[1], colSpan: 3 }, {}, {}]);
  return {
    table: { widths: [110, "*", 110, "*"], body },
    layout: "lightHorizontalLines",
    margin: [0, 0, 0, 12],
  };
}

/** One figure of the row of cards under the title. */
export interface FigureCard {
  label: string;
  value: string;
  strong?: boolean;
}

/** A row of figure cards: a small label over a large value; the strong one is tinted with the primary color. */
export function figureCards(
  items: FigureCard[],
  branding: ReportBranding,
): PdfContentNode {
  const cells: PdfContent[] = [];
  items.forEach((item, index) => {
    if (index > 0) cells.push({ text: "" });
    cells.push({
      stack: [
        { text: item.label, fontSize: 7.5, color: branding.muted },
        {
          text: item.value,
          fontSize: item.strong ? 13 : 11,
          bold: true,
          color: item.strong ? branding.primary : undefined,
          margin: [0, 3, 0, 0],
        },
      ],
      fillColor: item.strong ? softOf(branding) : zebraOf(branding),
      margin: [6, 6, 6, 6],
    });
  });
  const widths = items.flatMap((_, index) => (index === 0 ? ["*"] : [6, "*"]));
  return {
    table: { widths, body: [cells] },
    layout: "noBorders",
    margin: [0, 0, 0, 12],
  };
}

// "Hanoi, day D month M year Y" for the signature block, from the print time.
function dateLine(meta: ReportMeta, t: Translate): string {
  const d = new Date(meta.printedAtIso);
  return t("report.dateLine", {
    fallback: "Hà Nội, ngày {{day}} tháng {{month}} năm {{year}}",
    day: d.getDate(),
    month: d.getMonth() + 1,
    year: d.getFullYear(),
  });
}

// One signature column: the role, the hint, and optionally the name and the time already known.
function signColumn(
  role: string,
  hint: string,
  known: string[],
  printedBy: string | undefined,
  branding: ReportBranding,
): PdfContentNode {
  return {
    width: "*",
    stack: [
      { text: role, bold: true, alignment: "center" },
      { text: hint, alignment: "center", fontSize: 8, color: branding.muted },
      ...(known.length > 0 ? known : [BLANK_LINE]).map(
        (line): PdfContentNode => ({
          text: line,
          alignment: "center",
          fontSize: 8,
          color: branding.muted,
          margin: [0, 2, 0, 0],
        }),
      ),
      { text: printedBy ?? "", alignment: "center", margin: [0, 36, 0, 0] },
    ],
  };
}

// The latest decision of a step in the given list of approvals, or undefined while nobody decided it.
function latestOf(
  approvals: SettlementApproval[],
  stepNo: number,
): SettlementApproval | undefined {
  return approvals
    .filter((approval) => approval.stepNo === stepNo)
    .sort((a, b) => (a.decidedAt < b.decidedAt ? 1 : -1))[0];
}

// The signature block: the maker, one column per approval level when the report carries the approvals, and the operator.
function signatureBlock(
  meta: ReportMeta,
  t: Translate,
  approvals: SettlementApproval[] | undefined,
): PdfContentNode {
  const { branding } = meta;
  const hint = t("report.signHint", { fallback: "(Ký, ghi rõ họ tên)" });
  const columns: PdfContentNode[] = [
    signColumn(
      t("report.signCreator", { fallback: "Người lập báo cáo" }),
      hint,
      [],
      meta.printedBy,
      branding,
    ),
  ];
  if (approvals) {
    for (const stepNo of [1, 2]) {
      const decided = latestOf(approvals, stepNo);
      const known = decided
        ? [
            `${decisionLabel(decided.decision, t)} • ${formatDateTime(decided.decidedAt)}`,
          ]
        : [t("report.notDecided", { fallback: "Chưa duyệt" })];
      columns.push(
        signColumn(
          `${t("report.signApprover", { fallback: "Người duyệt" })} ${approvalLevelLabel(stepNo, t).toLowerCase()}`,
          hint,
          known,
          decided ? approverDisplay(decided).name : undefined,
          branding,
        ),
      );
    }
  }
  columns.push(
    signColumn(
      t("report.signConfirm", { fallback: "Xác nhận của đơn vị" }),
      hint,
      [],
      undefined,
      branding,
    ),
  );
  return {
    unbreakable: true,
    margin: [0, 18, 0, 0],
    stack: [
      { text: dateLine(meta, t), alignment: "right", margin: [0, 0, 0, 8] },
      { columnGap: 24, columns },
    ],
  };
}

// The shared template: letterhead with logo on every page, centered title, signature block, footer with the document code and page numbers.
// `approvals` (run reports) adds one signature column per approval level with the name and time already known.
export function baseDefinition(
  title: string,
  content: PdfContent[],
  meta: ReportMeta,
  t: Translate,
  approvals?: SettlementApproval[],
): PdfDocDefinition {
  const { branding } = meta;
  return {
    info: { title, author: meta.printedBy },
    pageSize: "A4",
    pageOrientation: "landscape",
    pageMargins: [28, 66, 28, 40],
    defaultStyle: { font: "Roboto", fontSize: 9 },
    styles: {
      title: {
        fontSize: 15,
        bold: true,
        alignment: "center",
        color: branding.primary,
        margin: [0, 6, 0, 10],
      },
      subtitle: {
        fontSize: 11,
        bold: true,
        alignment: "center",
        color: branding.muted,
        margin: [0, -4, 0, 8],
      },
      section: {
        fontSize: 11,
        bold: true,
        color: branding.primary,
        margin: [0, 8, 0, 6],
      },
      tableHeader: { bold: true, fillColor: branding.primary, color: "white" },
    },
    header: () => ({
      margin: [28, 18, 28, 0],
      stack: [
        {
          columnGap: 8,
          columns: [
            branding.logoSvg
              ? { svg: branding.logoSvg, width: 34 }
              : { text: "", width: 34 },
            {
              width: "*",
              stack: [
                {
                  text: t("layout.brandTitle", { fallback: "UniPass" }),
                  bold: true,
                  fontSize: 13,
                  color: branding.primary,
                },
                {
                  text: t("layout.brandSubtitle", {
                    fallback: "Hệ thống Vé điện tử Liên thông Hà Nội",
                  }),
                  fontSize: 8,
                  color: branding.muted,
                },
              ],
            },
            {
              width: 220,
              text: t("report.docLabel", {
                fallback: "Báo cáo đối soát doanh thu",
              }),
              alignment: "right",
              fontSize: 8,
              color: branding.muted,
              margin: [0, 10, 0, 0],
            },
          ],
        },
        {
          canvas: [
            {
              type: "line",
              x1: 0,
              y1: 0,
              x2: PAGE_WIDTH,
              y2: 0,
              lineWidth: 1.2,
              lineColor: branding.primary,
            },
          ],
          margin: [0, 4, 0, 0],
        },
      ],
    }),
    content: [...content, signatureBlock(meta, t, approvals)],
    footer: (currentPage, pageCount) => ({
      margin: [28, 8, 28, 0],
      columns: [
        {
          width: "*",
          text: `${title} • ${t("report.printedAt", { fallback: "In lúc" })} ${meta.printedAt}${meta.printedBy ? ` • ${meta.printedBy}` : ""}`,
          fontSize: 8,
          color: branding.muted,
        },
        {
          width: 90,
          text: `${t("report.page", { fallback: "Trang" })} ${currentPage}/${pageCount}`,
          alignment: "right",
          fontSize: 8,
          color: branding.muted,
        },
      ],
    }),
  };
}

export function lineRoute(line: SettlementLine): string {
  const resolved = resolveRouteDisplayName({
    routeName: line.routeName,
    routeCode: line.routeCode,
    routeId: line.routeId,
    orgCode: line.organizationCode,
    orgName: line.organizationName,
  });
  return resolved.routeCode
    ? `${resolved.displayName} (${resolved.routeCode})`
    : resolved.displayName;
}

// The owner of a line: a single-ride line names the riders the API listed (and how many it did not), the other lines the ticket owner.
function ownerText(line: SettlementLine, t: Translate): string {
  const riders = riderSummary(line);
  if (riders === null || line.revenueClass !== "SINGLE_RIDE")
    return text(line.passengerName);
  const shown = riders.names.slice(0, 3);
  const more = riders.names.length - shown.length + riders.others;
  if (shown.length === 0) {
    return riders.others > 0
      ? t("clearing.guestRider", { fallback: "Khách vãng lai" })
      : text(line.passengerName);
  }
  return more > 0
    ? `${shown.join(", ")} ${t("clearing.andOtherRiders", { count: more, fallback: `và ${more} người khác` })}`
    : shown.join(", ");
}

// One row per settlement line, with only what the API sends for the ticket, the route, the operator and the distance.
function lineRows(
  lines: SettlementLine[],
  t: Translate,
  withOperator: boolean,
): PdfContentNode[][] {
  return lines.map((line) => [
    cell(text(line.ticketNo ?? line.ticketCode)),
    cell(ownerText(line, t)),
    cell(text(line.ticketName)),
    cell(lineRoute(line)),
    ...(withOperator
      ? [cell(text(line.organizationName ?? line.organizationCode))]
      : []),
    cell(formatRevenueClass(line.revenueClass).title),
    cell(text(line.aiBoardings), "right"),
    cell(km(line.biDistanceKm, line.totalDistanceM), "right"),
    cell(text(line.unitPriceModeText)),
    cell(
      `${line.direction === "DR" ? "-" : ""}${money(line.amountVnd)}`,
      "right",
    ),
  ]);
}

/** What the lines add up to: the credit lines (boardings, distance, amount) and, apart, the debit (DR) lines. No netting. Source: UNI-98 Q17 A. */
export interface LineSums {
  creditCount: number;
  boardings?: number;
  distanceKm?: number;
  creditAmountVnd: number;
  debitCount: number;
  debitAmountVnd: number;
}

export function lineSums(lines: SettlementLine[]): LineSums {
  const sums: LineSums = {
    creditCount: 0,
    creditAmountVnd: 0,
    debitCount: 0,
    debitAmountVnd: 0,
  };
  for (const line of lines) {
    if (line.direction === "DR") {
      sums.debitCount += 1;
      sums.debitAmountVnd += line.amountVnd;
      continue;
    }
    sums.creditCount += 1;
    sums.creditAmountVnd += line.amountVnd;
    if (line.aiBoardings !== undefined)
      sums.boardings = (sums.boardings ?? 0) + line.aiBoardings;
    const distance =
      line.biDistanceKm ??
      (line.totalDistanceM !== undefined
        ? line.totalDistanceM / 1000
        : undefined);
    if (distance !== undefined)
      sums.distanceKm = (sums.distanceKm ?? 0) + distance;
  }
  return sums;
}

// The closing rows of the ticket and route table: the credit total and, when there are debit lines, the debit total apart.
function lineTotalRows(
  lines: SettlementLine[],
  t: Translate,
  withOperator: boolean,
  branding?: ReportBranding,
): PdfContentNode[][] {
  const sums = lineSums(lines);
  const fill = branding ? softOf(branding) : undefined;
  // Columns before the boardings column: ticket, owner, type, route, [operator], revenue class.
  const labelColumns = withOperator ? 6 : 5;
  const span = (
    label: string,
    bold: boolean,
    tinted: boolean,
  ): PdfContentNode[] => [
    {
      text: label,
      bold,
      colSpan: labelColumns,
      ...(fill && tinted ? { fillColor: fill } : {}),
    },
    ...Array.from({ length: labelColumns - 1 }, () => ({})),
  ];
  const rows: PdfContentNode[][] = [
    [
      ...span(
        t("report.totalCredit", { fallback: "Tổng cộng (ghi có)" }),
        true,
        true,
      ),
      cell(
        sums.boardings === undefined ? DASH : String(sums.boardings),
        "right",
        true,
        fill,
      ),
      cell(km(sums.distanceKm), "right", true, fill),
      cell("", "left", false, fill),
      cell(money(sums.creditAmountVnd), "right", true, fill),
    ],
  ];
  if (sums.debitCount > 0) {
    rows.push([
      ...span(
        `${t("report.debitLines", { fallback: "Ghi nợ (DR)" })} – ${sums.debitCount} ${t("report.lines", { fallback: "dòng" })}`,
        false,
        false,
      ),
      cell("", "right"),
      cell("", "right"),
      cell(""),
      cell(`-${money(sums.debitAmountVnd)}`, "right", true),
    ]);
  }
  return rows;
}

// The detail table of the ticket lines. The operator column is left out of one operator's statement, where every line is that operator's.
export function lineTable(
  lines: SettlementLine[],
  t: Translate,
  branding?: ReportBranding,
  withOperator = true,
): PdfContentNode {
  return table(
    withOperator
      ? [60, 70, 60, "*", 80, 70, 36, 44, 80, 62]
      : [60, 70, 60, "*", 70, 36, 44, 80, 62],
    [
      headerCell(t("report.ticketNo", { fallback: "Mã vé" })),
      headerCell(t("report.ticketOwner", { fallback: "Chủ vé" })),
      headerCell(t("report.ticketType", { fallback: "Loại vé" })),
      headerCell(t("report.route", { fallback: "Tuyến" })),
      ...(withOperator
        ? [headerCell(t("report.operator", { fallback: "Đơn vị vận hành" }))]
        : []),
      headerCell(t("report.revenueClass", { fallback: "Loại doanh thu" })),
      headerCell(t("report.boardings", { fallback: "Lượt" }), "right"),
      headerCell(t("report.distance", { fallback: "Cự ly" }), "right"),
      headerCell(t("report.unitPrice", { fallback: "Đơn giá" })),
      headerCell(t("report.amount", { fallback: "Số tiền" }), "right"),
    ],
    [
      ...lineRows(lines, t, withOperator),
      ...lineTotalRows(lines, t, withOperator, branding),
    ],
  );
}

/** The statement of one operator: header, figures, route summary and the detail lines. Source: UNI-78 SPECS Q16; UNI-98 Q16, G1, G2, G4, G6. */
export function buildStatementReportDoc(
  input: StatementReportInput,
  t: Translate,
): PdfDocDefinition {
  const {
    statement,
    evidenceFiles,
    routeTotals,
    totalTickets,
    lines,
    progress,
    meta,
  } = input;
  const { branding } = meta;
  const boardings = routeTotals.reduce((acc, r) => acc + r.boardingsCount, 0);
  const distanceKm =
    routeTotals.reduce((acc, r) => acc + r.totalDistanceM, 0) / 1000;
  const amount = routeTotals.reduce((acc, r) => acc + r.amountVnd, 0);

  const confirmed = progress?.statements.filter(
    (s) => s.status === "CONFIRMED" || s.status === "AUTO_CONFIRMED",
  ).length;
  const confirmer =
    statement.autoConfirmed || statement.status === "AUTO_CONFIRMED"
      ? t("report.confirmedBySystem", { fallback: "Hệ thống (tự xác nhận)" })
      : confirmerDisplay(
          statement.confirmedByName,
          statement.confirmedBy,
          statement.organizationName,
          t,
        );
  const info: [string, string][] = [
    [
      t("report.statementNo", { fallback: "Số sao kê" }),
      text(statement.statementNo),
    ],
    [
      t("report.operator", { fallback: "Đơn vị vận hành" }),
      text(statement.organizationName ?? statement.organizationCode),
    ],
    [
      t("report.version", { fallback: "Phiên bản" }),
      `V${statement.runVersion}`,
    ],
    [
      t("report.statementStatus", { fallback: "Trạng thái sao kê" }),
      statementStatusLabel(statement.status, statement.autoConfirmed, t),
    ],
    [
      t("report.confirmDeadline", { fallback: "Hạn xác nhận" }),
      formatDateTime(statement.confirmDeadlineAt),
    ],
    [
      t("report.confirmedAt", { fallback: "Xác nhận lúc" }),
      formatDateTime(statement.confirmedAt),
    ],
    [t("report.confirmedBy", { fallback: "Người xác nhận" }), confirmer],
    [
      t("report.confirmComment", { fallback: "Ghi chú xác nhận" }),
      text(statement.confirmComment),
    ],
  ];
  if (progress) {
    info.push([
      t("report.progress", { fallback: "Tiến độ kỳ" }),
      `${runStatusLabel(progress.runStatus, t)} • V${progress.runVersion}${
        confirmed !== undefined
          ? ` • ${confirmed}/${progress.statements.length} ${t("report.statementsConfirmed", { fallback: "sao kê đã xác nhận" })}`
          : ""
      }`,
    ]);
  }
  if (totalTickets !== undefined) {
    info.push([
      t("report.totalTickets", { fallback: "Tổng số vé" }),
      String(totalTickets),
    ]);
  }
  info.push([
    t("report.evidenceFiles", { fallback: "Tệp bằng chứng" }),
    evidenceList(evidenceFiles ?? statement.evidenceFiles),
  ]);

  const colors = seriesColors(branding);
  const kindRows: ShareRow[] = [
    {
      label: t("report.revenueSingleRide", { fallback: "Vé lượt" }),
      value: statement.singleRideRevenueVnd ?? 0,
      color: colors[0],
    },
    {
      label: t("report.revenueDayPass", { fallback: "Vé ngày" }),
      value: statement.dayPassRevenueVnd ?? 0,
      color: colors[1],
    },
    {
      label: t("report.revenueWeekPass", { fallback: "Vé tuần" }),
      value: statement.weekPassRevenueVnd ?? 0,
      color: colors[2],
    },
    {
      label: t("report.revenueMonthPass", { fallback: "Vé tháng" }),
      value: statement.monthPassRevenueVnd ?? 0,
      color: colors[3],
    },
    {
      label: t("report.revenueFree", { fallback: "Vé miễn phí" }),
      value: statement.freeRevenueVnd ?? 0,
      color: colors[4],
    },
  ];
  const kindChart = shareChart({
    total:
      statement.totalRevenueVnd ??
      kindRows.reduce((acc, r) => acc + r.value, 0),
    totalLabel: t("report.revenueTotal", { fallback: "Tổng doanh thu" }),
    slices: kindRows.map<ShareSlice>((r) => ({
      name: r.label,
      value: r.value,
      color: r.color,
    })),
    rows: kindRows,
    branding,
  });

  // Routes: the donut folds the smallest into one grey slice when there are more than five; the list always shows every route
  // from the most revenue to the least (UNI-99-ui SPECS §1G.5, §1G.6).
  const rankedRoutes = [...routeTotals].sort(
    (a, b) => b.amountVnd - a.amountVnd,
  );
  const folds = rankedRoutes.length > colors.length;
  const separate = folds ? colors.length - 1 : rankedRoutes.length;
  const tripsUnit = t("report.unitTrips", { fallback: "lượt" });
  const routeRows = rankedRoutes.map<ShareRow>((r, index) => ({
    rank: index + 1,
    label:
      r.routeId === null || r.routeId === undefined
        ? t("report.routeUnassigned", { fallback: "Chưa gắn tuyến" })
        : `${text(r.routeCode)} ${r.routeName ?? ""}`.trim(),
    sub: `${r.boardingsCount} ${tripsUnit} • ${km(undefined, r.totalDistanceM)}`,
    value: r.amountVnd,
    color: colors[index < separate ? index : colors.length - 1],
  }));
  const routeSlices = routeRows.slice(0, separate).map<ShareSlice>((r) => ({
    name: r.label,
    value: r.value,
    color: r.color,
  }));
  let otherNote: string | undefined;
  if (folds) {
    const restValue = routeRows
      .slice(separate)
      .reduce((acc, r) => acc + r.value, 0);
    const othersLabel = t("report.routeOthers", {
      count: routeRows.length - separate,
      fallback: `Tuyến khác (${routeRows.length - separate} tuyến)`,
    });
    routeSlices.push({
      name: othersLabel,
      value: restValue,
      color: colors[colors.length - 1],
    });
    otherNote = `${othersLabel}: ${amount > 0 ? (Math.round((restValue * 1000) / amount) / 10).toLocaleString("vi-VN") : "0"}%`;
  }
  const routeChart = routeShareChart({
    total: amount,
    totalLabel: t("report.revenueTotal", { fallback: "Tổng doanh thu" }),
    slices: routeSlices,
    rows: routeRows,
    otherNote,
    branding,
  });

  const content: PdfContent[] = [
    {
      text: t("report.statementTitle", {
        fallback: "BÁO CÁO CHI TIẾT SAO KÊ ĐƠN VỊ VẬN HÀNH",
      }),
      style: "title",
    },
    { text: text(statement.statementNo), style: "subtitle" },
    ...basisSection("statement", t, branding),
    section(
      t("report.statementInfo", { fallback: "Thông tin sao kê" }),
      branding,
    ),
    infoTable(info, branding),
    section(t("report.figures", { fallback: "Số liệu tổng" }), branding),
    figureCards(
      [
        {
          label: t("report.gross", { fallback: "Doanh thu gốc" }),
          value: money(statement.grossRevenueVnd),
        },
        {
          label: t("report.subsidy", { fallback: "Trợ giá" }),
          value: money(statement.subsidyVnd ?? statement.subsidyRevenueVnd),
        },
        {
          label: t("report.cash", { fallback: "Tiền mặt đã thu" }),
          value: money(statement.cashCollectedVnd),
        },
        {
          label: t("report.deduction", { fallback: "Khấu trừ" }),
          value: money(statement.deductionVnd),
        },
        {
          label: t("report.net", { fallback: "Thực nhận" }),
          value: money(statement.netPayableVnd),
          strong: true,
        },
        {
          label: t("report.boardings", { fallback: "Lượt" }),
          value: String(boardings),
        },
        {
          label: t("report.distance", { fallback: "Cự ly" }),
          value: km(distanceKm),
        },
      ],
      branding,
    ),
    keepTogether([
      section(
        t("report.revenueByTicket", { fallback: "Doanh thu theo loại vé" }),
        branding,
      ),
      table(
        ["*", "*", "*", "*", "*", "*"],
        [
          headerCell(
            t("report.revenueSingleRide", { fallback: "Vé lượt" }),
            "right",
          ),
          headerCell(
            t("report.revenueDayPass", { fallback: "Vé ngày" }),
            "right",
          ),
          headerCell(
            t("report.revenueWeekPass", { fallback: "Vé tuần" }),
            "right",
          ),
          headerCell(
            t("report.revenueMonthPass", { fallback: "Vé tháng" }),
            "right",
          ),
          headerCell(
            t("report.revenueFree", { fallback: "Vé miễn phí" }),
            "right",
          ),
          headerCell(
            t("report.revenueTotal", { fallback: "Tổng doanh thu" }),
            "right",
          ),
        ],
        [
          [
            cell(money(statement.singleRideRevenueVnd), "right"),
            cell(money(statement.dayPassRevenueVnd), "right"),
            cell(money(statement.weekPassRevenueVnd), "right"),
            cell(money(statement.monthPassRevenueVnd), "right"),
            cell(money(statement.freeRevenueVnd), "right"),
            cell(money(statement.totalRevenueVnd), "right", true),
          ],
        ],
      ),
      ...(kindChart
        ? [
            section(
              t("report.chartRevenueByKind", {
                fallback: "Biểu đồ doanh thu theo loại vé",
              }),
              branding,
            ),
            kindChart,
          ]
        : []),
    ]),
    ...(routeChart
      ? [
          section(
            t("report.routeSummary", { fallback: "Doanh thu theo tuyến" }),
            branding,
          ),
          routeChart,
        ]
      : []),
  ];
  if (lines.length > 0) {
    content.push(
      section(
        t("report.lineDetail", { fallback: "Chi tiết theo vé và tuyến" }),
        branding,
      ),
      lineTable(lines, t, branding, false),
    );
  }
  return baseDefinition(`${statement.statementNo}`, content, meta, t);
}

export interface RouteAggregate {
  organization: string;
  route: string;
  boardings: number;
  hasBoardings: boolean;
  distanceKm: number;
  hasDistance: boolean;
  amountVnd: number;
}

// Groups the credit lines of the run by operator and route (DR lines are not netted here: no rule for it in the spec).
export function aggregateByRoute(lines: SettlementLine[]): RouteAggregate[] {
  const map = new Map<string, RouteAggregate>();
  for (const line of lines) {
    if (line.direction === "DR") continue;
    const organization = text(line.organizationName ?? line.organizationCode);
    const route = lineRoute(line);
    const key = `${organization}|${route}`;
    const entry = map.get(key) ?? {
      organization,
      route,
      boardings: 0,
      hasBoardings: false,
      distanceKm: 0,
      hasDistance: false,
      amountVnd: 0,
    };
    if (line.aiBoardings !== undefined) {
      entry.boardings += line.aiBoardings;
      entry.hasBoardings = true;
    }
    const distance =
      line.biDistanceKm ??
      (line.totalDistanceM !== undefined
        ? line.totalDistanceM / 1000
        : undefined);
    if (distance !== undefined) {
      entry.distanceKm += distance;
      entry.hasDistance = true;
    }
    entry.amountVnd += line.amountVnd;
    map.set(key, entry);
  }
  return Array.from(map.values()).sort((a, b) =>
    `${a.organization}${a.route}`.localeCompare(`${b.organization}${b.route}`),
  );
}
