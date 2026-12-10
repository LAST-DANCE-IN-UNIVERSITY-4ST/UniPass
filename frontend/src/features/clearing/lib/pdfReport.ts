import type { PdfDocDefinition } from "pdfmake/build/pdfmake"
import type { ReportBranding } from "./reportDocs"

const LOGO_URL = "/images/fmc-logo.svg"

// Reads one design token of the page; empty when the page does not define it.
function readToken(name: string): string {
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim()
}

// The logo and the colors of the report. Colors come from the design tokens (tokens.css); a missing logo or token falls back to a plain look.
export async function loadReportBranding(): Promise<ReportBranding> {
  let logoSvg: string | undefined
  try {
    const response = await fetch(LOGO_URL)
    if (response.ok) logoSvg = await response.text()
  } catch {
    logoSvg = undefined
  }
  return {
    logoSvg,
    primary: readToken("--color-primary") || "green",
    muted: readToken("--color-text-muted") || "gray",
    line: readToken("--color-border") || "lightgray",
    soft: readToken("--color-primary-soft") || "whitesmoke",
    zebra: readToken("--color-surface-muted") || "whitesmoke",
    chart: [1, 2, 3, 4, 5].map((n) => readToken(`--color-chart-${n}`)),
  }
}

// Builds the PDF as a Blob for the preview. pdfmake and its Roboto font (which has the Vietnamese letters) load on the first click (UNI-78 Q17).
export async function createPdfReportBlob(definition: PdfDocDefinition): Promise<Blob> {
  const [pdfMakeModule, fontModule] = await Promise.all([
    import("pdfmake/build/pdfmake"),
    import("pdfmake/build/vfs_fonts"),
  ])
  const pdfMake = pdfMakeModule.default
  pdfMake.addVirtualFileSystem(fontModule.default)
  return pdfMake.createPdf(definition).getBlob()
}

// Saves a PDF Blob to the user's disk.
export function savePdfBlob(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob)
  const link = document.createElement("a")
  link.href = url
  link.download = fileName.endsWith(".pdf") ? fileName : `${fileName}.pdf`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}
