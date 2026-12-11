import type { PdfCanvasShape, PdfContentNode } from "pdfmake/build/pdfmake"
import type { ReportBranding } from "./reportDocs"
import { formatMoneyVnd } from "./clearingFormat"

// Charts of the statement PDF (UNI-99-ui SPECS §1G.4, §1G.6): a donut with a share list for the revenue by ticket kind. Pure layout. Every amount is the one the API returned; the percentages and bar lengths are for display only
// and never feed a calculation.

const DONUT_SIZE = 124
const BAR_WIDTH = 96
const BAR_HEIGHT = 6
const FALLBACK_COLORS = ["steelblue", "mediumpurple", "teal", "palevioletred", "slategray"]

export interface ShareSlice {
  name: string
  value: number
  color: string
}

export interface ShareRow {
  /** Position by amount, printed first when the list is ranked. */
  rank?: number
  label: string
  /** A smaller grey line under the label, such as trips and distance. */
  sub?: string
  value: number
  color: string
}

export interface ShareChartInput {
  total: number
  totalLabel: string
  slices: ShareSlice[]
  rows: ShareRow[]
  branding: ReportBranding
}

/** The five series colors of the report: the design tokens read at print time, or plain names when a token is missing. */
export function seriesColors(branding: ReportBranding): string[] {
  return FALLBACK_COLORS.map((fallback, index) => branding.chart?.[index] || fallback)
}

/** Share of an amount in percent with one decimal, for display only. */
export const sharePercent = (value: number, total: number): number =>
  total > 0 ? Math.round((value * 1000) / total) / 10 : 0

// A point on a circle, measured clockwise from the top.
const polar = (c: number, r: number, angle: number): string =>
  `${(c + r * Math.sin(angle)).toFixed(2)} ${(c - r * Math.cos(angle)).toFixed(2)}`

/** The donut of the slices as an SVG string; one slice is drawn as a full ring because an arc cannot start and end on one point. */
export function donutSvg(slices: ShareSlice[], size: number = DONUT_SIZE): string {
  const center = size / 2
  const outer = center - 2
  const inner = outer * 0.64
  const total = slices.reduce((acc, s) => acc + s.value, 0)
  const parts: string[] = []
  let start = 0
  for (const slice of slices) {
    if (slice.value <= 0 || total <= 0) continue
    const sweep = (slice.value / total) * 2 * Math.PI
    if (slice.value === total) {
      const mid = (outer + inner) / 2
      parts.push(
        `<circle cx="${center}" cy="${center}" r="${mid.toFixed(2)}" fill="none" stroke="${slice.color}" stroke-width="${(outer - inner).toFixed(2)}"/>`,
      )
    } else {
      const end = start + sweep
      const large = sweep > Math.PI ? 1 : 0
      parts.push(
        `<path d="M ${polar(center, outer, start)} A ${outer} ${outer} 0 ${large} 1 ${polar(center, outer, end)} L ${polar(center, inner, end)} A ${inner} ${inner} 0 ${large} 0 ${polar(center, inner, start)} Z" fill="${slice.color}" stroke="white" stroke-width="1.2"/>`,
      )
    }
    start += sweep
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" width="${size}" height="${size}" viewBox="0 0 ${size} ${size}">${parts.join("")}</svg>`
}

/** A rounded bar on a light rail, as a canvas; `filled` is 0 to 1 of the rail. */
function barCanvas(width: number, filled: number, color: string, rail: string): PdfCanvasShape[] {
  const shapes: PdfCanvasShape[] = [
    { type: "rect", x: 0, y: 4, w: width, h: BAR_HEIGHT, r: 3, color: rail },
  ]
  if (filled > 0) {
    shapes.push({
      type: "rect",
      x: 0,
      y: 4,
      w: Math.max(2, width * Math.min(1, filled)),
      h: BAR_HEIGHT,
      r: 3,
      color,
    })
  }
  return shapes
}

// One list row: rank (when ranked), colour dot, label (and its grey line), bar of the share, amount, percent of the total.
function shareRow(row: ShareRow, total: number, branding: ReportBranding): PdfContentNode[] {
  const percent = sharePercent(row.value, total)
  const rail = branding.zebra ?? branding.line
  const dot: PdfCanvasShape[] = [
    { type: "ellipse", x: 4, y: 7, r1: 3.5, r2: 3.5, color: row.color },
  ]
  const label: PdfContentNode[] = [{ text: row.label, bold: true, fontSize: 9 }]
  if (row.sub) label.push({ text: row.sub, fontSize: 7.5, color: branding.muted })
  return [
    ...(row.rank !== undefined
      ? [
          {
            text: String(row.rank),
            alignment: "right",
            color: branding.muted,
            fontSize: 8,
          } as PdfContentNode,
        ]
      : []),
    { canvas: dot },
    { stack: label },
    { canvas: barCanvas(BAR_WIDTH, percent / 100, row.color, rail) },
    { text: formatMoneyVnd(row.value), alignment: "right", bold: true, fontSize: 9 },
    {
      text: `${percent.toLocaleString("vi-VN")}%`,
      alignment: "right",
      color: branding.muted,
      fontSize: 9,
    },
  ]
}

/**
 * The donut and the list of shares with a bar for each row. Returns undefined when the total is not above 0, so the caller prints no
 * empty chart.
 */
export function shareChart(input: ShareChartInput): PdfContentNode | undefined {
  const { total, totalLabel, slices, rows, branding } = input
  if (total <= 0) return undefined
  return {
    columns: [
      { svg: donutSvg(slices), width: DONUT_SIZE },
      {
        width: "*",
        stack: [
          {
            text: `${totalLabel}: ${formatMoneyVnd(total)}`,
            bold: true,
            fontSize: 10,
            margin: [0, 0, 0, 4],
          },
          {
            table: {
              widths: [9, "*", BAR_WIDTH, 78, 34],
              body: rows.map((row) => shareRow(row, total, branding)),
            },
            layout: "noBorders",
          },
        ],
      },
    ],
    columnGap: 14,
    margin: [0, 0, 0, 12],
  }
}

export interface RouteShareChartInput extends ShareChartInput {
  /** The grey slice's note under the donut when small routes are folded, such as "Other routes (5): 12%". */
  otherNote?: string
}

/**
 * The donut on top with the total (and the note of the folded slice) and, under it, the list of every route, one row each with its
 * rank, bar, amount and share. The list is a table that runs over pages row by row, so any number of routes fits. Returns undefined
 * when the total is not above 0.
 */
export function routeShareChart(input: RouteShareChartInput): PdfContentNode | undefined {
  const { total, totalLabel, slices, rows, otherNote, branding } = input
  if (total <= 0) return undefined
  return {
    stack: [
      {
        columns: [
          { svg: donutSvg(slices), width: DONUT_SIZE },
          {
            width: "*",
            stack: [
              {
                text: `${totalLabel}: ${formatMoneyVnd(total)}`,
                bold: true,
                fontSize: 10,
                margin: [0, 44, 0, 4],
              },
              ...(otherNote
                ? [{ text: otherNote, fontSize: 8.5, color: branding.muted } as PdfContentNode]
                : []),
            ],
          },
        ],
        columnGap: 14,
        margin: [0, 0, 0, 8],
      },
      {
        table: {
          widths: [16, 9, "*", BAR_WIDTH, 78, 34],
          body: rows.map((row) => shareRow(row, total, branding)),
          dontBreakRows: true,
        },
        layout: "noBorders",
      },
    ],
    margin: [0, 0, 0, 12],
  }
}
