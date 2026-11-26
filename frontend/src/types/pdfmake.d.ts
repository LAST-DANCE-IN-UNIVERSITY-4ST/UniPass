// Minimal types for the parts of pdfmake 0.3 the reports use (UNI-78 Q17). No @types/pdfmake is adopted.
declare module "pdfmake/build/pdfmake" {
  export type PdfContent = string | PdfContentNode | PdfContent[]

  export interface PdfContentNode {
    text?: string | PdfContent[]
    table?: {
      headerRows?: number
      widths?: (string | number)[]
      body: PdfContent[][]
    }
    layout?: string
    style?: string | string[]
    margin?: [number, number, number, number] | [number, number]
    alignment?: "left" | "right" | "center"
    bold?: boolean
    italics?: boolean
    fontSize?: number
    colSpan?: number
    fillColor?: string
    color?: string
    lineHeight?: number
    noWrap?: boolean
    pageBreak?: "before" | "after"
    columns?: PdfContent[]
    stack?: PdfContent[]
    svg?: string
    width?: number | string
    canvas?: { type: "line"; x1: number; y1: number; x2: number; y2: number; lineWidth?: number; lineColor?: string }[]
    columnGap?: number
    unbreakable?: boolean
  }

  export interface PdfDocDefinition {
    info?: { title?: string; author?: string }
    pageSize?: "A4"
    background?: PdfContent
    pageOrientation?: "portrait" | "landscape"
    pageMargins?: [number, number, number, number]
    defaultStyle?: { font?: string; fontSize?: number }
    styles?: Record<string, PdfContentNode>
    content: PdfContent[]
    header?: (currentPage: number, pageCount: number) => PdfContent
    footer?: (currentPage: number, pageCount: number) => PdfContent
  }

  export interface PdfDocument {
    download(fileName: string): Promise<void>
    getBlob(): Promise<Blob>
  }

  export interface PdfMakeStatic {
    addVirtualFileSystem(vfs: Record<string, string>): void
    createPdf(definition: PdfDocDefinition): PdfDocument
  }

  const pdfMake: PdfMakeStatic
  export default pdfMake
}

declare module "pdfmake/build/vfs_fonts" {
  const vfs: Record<string, string>
  export default vfs
}
