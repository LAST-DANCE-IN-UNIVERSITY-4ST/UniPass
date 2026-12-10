import { createPdfReportBlob, savePdfBlob } from "../../clearing/lib/pdfReport"
import type { PdfDocDefinition } from "pdfmake/build/pdfmake"
import { downloadCsv, toCsv } from "./csv"

export type TableExportFormat = "csv" | "excel" | "pdf"

export type TableExportPayload = {
  /** File name without extension, e.g. ngoai-le_2026-01-01_2026-01-07 */
  baseName: string
  /** Shown on the PDF title line */
  title: string
  headers: readonly string[]
  rows: ReadonlyArray<ReadonlyArray<string | number | null | undefined>>
}

export type TableExportSection = {
  /** Subtitle inside the file (worksheet name on Excel, heading in PDF/CSV). */
  title: string
  headers: readonly string[]
  rows: ReadonlyArray<ReadonlyArray<string | number | null | undefined>>
}

/** Overview-style export: metadata plus several tables in one download. */
export type DocumentExportPayload = {
  baseName: string
  title: string
  /** Header row for {@link meta} in CSV/Excel. */
  metaColumnLabels: readonly [string, string]
  /** Label / value context rows (period, scope, …). */
  meta: ReadonlyArray<readonly [string, string]>
  sections: readonly TableExportSection[]
}

function xmlEscape(value: string): string {
  return value.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;")
}

function cellText(value: string | number | null | undefined): string {
  if (value == null) return ""
  return String(value)
}

/** Excel 2003 XML opens in Microsoft Excel without an extra npm package. */
function toExcelSpreadsheetXml(headers: readonly string[], rows: TableExportPayload["rows"]): string {
  const headerRow = `<Row>${headers.map((h) => `<Cell><Data ss:Type="String">${xmlEscape(h)}</Data></Cell>`).join("")}</Row>`
  const dataRows = rows
    .map((row) => {
      const cells = row
        .map((value) => {
          if (typeof value === "number" && Number.isFinite(value)) {
            return `<Cell><Data ss:Type="Number">${value}</Data></Cell>`
          }
          return `<Cell><Data ss:Type="String">${xmlEscape(cellText(value))}</Data></Cell>`
        })
        .join("")
      return `<Row>${cells}</Row>`
    })
    .join("")
  return `<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
 <Worksheet ss:Name="Sheet1">
  <Table>
   ${headerRow}
   ${dataRows}
  </Table>
 </Worksheet>
</Workbook>`
}

function downloadBlob(fileName: string, blob: Blob): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement("a")
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

function extensionFor(format: TableExportFormat): string {
  if (format === "excel") return "xls"
  if (format === "pdf") return "pdf"
  return "csv"
}

async function downloadPdfTable(payload: TableExportPayload): Promise<void> {
  const body: NonNullable<PdfDocDefinition["content"]> = [
    { text: payload.title, style: "title", margin: [0, 0, 0, 10] },
    {
      table: {
        headerRows: 1,
        widths: payload.headers.map(() => "*"),
        body: [
          payload.headers.map((h) => ({ text: h, style: "tableHeader" })),
          ...payload.rows.map((row) => row.map((value) => cellText(value))),
        ],
      },
      layout: "lightHorizontalLines",
    },
  ]
  const definition: PdfDocDefinition = {
    pageOrientation: payload.headers.length > 5 ? "landscape" : "portrait",
    content: body,
    defaultStyle: { fontSize: 8 },
    styles: {
      title: { fontSize: 12, bold: true },
      tableHeader: { bold: true },
    },
  }
  const blob = await createPdfReportBlob(definition)
  savePdfBlob(blob, `${payload.baseName}.pdf`)
}

function excelSheetName(title: string, index: number): string {
  const cleaned = title.replace(/[\\/*?:[\]]/g, " ").trim() || `Sheet${index + 1}`
  const max = 31
  return cleaned.length <= max ? cleaned : `${cleaned.slice(0, max - 3)}...`
}

function sectionToCsv(section: TableExportSection): string {
  return [section.title, toCsv(section.headers, section.rows)].join("\r\n")
}

function documentToCsv(payload: DocumentExportPayload): string {
  const parts = [
    payload.title,
    toCsv(payload.metaColumnLabels, payload.meta.map(([label, value]) => [label, value])),
    "",
    ...payload.sections.flatMap((section) => [section.title, toCsv(section.headers, section.rows), ""]),
  ]
  return parts.join("\r\n")
}

function documentToExcelXml(payload: DocumentExportPayload): string {
  const metaHeader = `<Row>${payload.metaColumnLabels.map((h) => `<Cell><Data ss:Type="String">${xmlEscape(h)}</Data></Cell>`).join("")}</Row>`
  const metaSheet = `<Worksheet ss:Name="Meta"><Table>${metaHeader}${payload.meta
    .map(([label, value]) => `<Row><Cell><Data ss:Type="String">${xmlEscape(label)}</Data></Cell><Cell><Data ss:Type="String">${xmlEscape(value)}</Data></Cell></Row>`)
    .join("")}</Table></Worksheet>`
  const dataSheets = payload.sections
    .map((section, index) => {
      const headerRow = `<Row>${section.headers.map((h) => `<Cell><Data ss:Type="String">${xmlEscape(h)}</Data></Cell>`).join("")}</Row>`
      const dataRows = section.rows
        .map((row) => {
          const cells = row
            .map((value) => {
              if (typeof value === "number" && Number.isFinite(value)) {
                return `<Cell><Data ss:Type="Number">${value}</Data></Cell>`
              }
              return `<Cell><Data ss:Type="String">${xmlEscape(cellText(value))}</Data></Cell>`
            })
            .join("")
          return `<Row>${cells}</Row>`
        })
        .join("")
      return `<Worksheet ss:Name="${xmlEscape(excelSheetName(section.title, index))}"><Table>${headerRow}${dataRows}</Table></Worksheet>`
    })
    .join("")
  return `<?xml version="1.0" encoding="UTF-8"?>
<?mso-application progid="Excel.Sheet"?>
<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet"
 xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">
 ${metaSheet}
 ${dataSheets}
</Workbook>`
}

async function downloadPdfDocument(payload: DocumentExportPayload): Promise<void> {
  const content: NonNullable<PdfDocDefinition["content"]> = [
    { text: payload.title, style: "title", margin: [0, 0, 0, 8] },
    {
      table: {
        widths: ["*", "*"],
        body: payload.meta.map(([label, value]) => [label, value]),
      },
      layout: "noBorders",
      margin: [0, 0, 0, 12],
    },
  ]
  for (const section of payload.sections) {
    content.push({ text: section.title, style: "section", margin: [0, 8, 0, 4] })
    content.push({
      table: {
        headerRows: 1,
        widths: section.headers.map(() => "*"),
        body: [section.headers.map((h) => ({ text: h, style: "tableHeader" })), ...section.rows.map((row) => row.map((value) => cellText(value)))],
      },
      layout: "lightHorizontalLines",
      margin: [0, 0, 0, 8],
    })
  }
  const widest = Math.max(...payload.sections.map((s) => s.headers.length), 2)
  const definition: PdfDocDefinition = {
    pageOrientation: widest > 5 ? "landscape" : "portrait",
    content,
    defaultStyle: { fontSize: 8 },
    styles: {
      title: { fontSize: 12, bold: true },
      section: { fontSize: 10, bold: true },
      tableHeader: { bold: true },
    },
  }
  const blob = await createPdfReportBlob(definition)
  savePdfBlob(blob, `${payload.baseName}.pdf`)
}

/** Download several related tables (overview report) as one CSV, Excel workbook or PDF. */
export async function exportDocument(payload: DocumentExportPayload, format: TableExportFormat): Promise<void> {
  const ext = extensionFor(format)
  const fileName = `${payload.baseName}.${ext}`
  if (format === "csv") {
    downloadCsv(fileName, documentToCsv(payload))
    return
  }
  if (format === "excel") {
    const xml = documentToExcelXml(payload)
    downloadBlob(fileName, new Blob(["\ufeff", xml], { type: "application/vnd.ms-excel;charset=utf-8" }))
    return
  }
  await downloadPdfDocument(payload)
}

/** Download the same table snapshot as CSV, Excel (.xls XML) or PDF. */
export async function exportTable(payload: TableExportPayload, format: TableExportFormat): Promise<void> {
  const ext = extensionFor(format)
  const fileName = `${payload.baseName}.${ext}`

  if (format === "csv") {
    downloadCsv(fileName, toCsv(payload.headers, payload.rows))
    return
  }
  if (format === "excel") {
    const xml = toExcelSpreadsheetXml(payload.headers, payload.rows)
    downloadBlob(fileName, new Blob(["\ufeff", xml], { type: "application/vnd.ms-excel;charset=utf-8" }))
    return
  }
  await downloadPdfTable(payload)
}