// Minimal types for the parts of pdfmake 0.3 the reports use (UNI-78 Q17). No @types/pdfmake is adopted.
declare module "pdfmake/build/pdfmake" {
  export type PdfContent = string | PdfContentNode | PdfContent[]

  export type PdfCanvasShape =
    | { type: "line"; x1: number; y1: number; x2: number; y2: number; lineWidth?: number; lineColor?: string }
    | { type: "rect"; x: number; y: number; w: number; h: number; r?: number; color?: string }
    | { type: "ellipse"; x: number; y: number; r1: number; r2: number; color?: string }

  export interface PdfContentNode {
    text?: string | PdfContent[]
    table?: {
      headerRows?: number
      widths?: (string | number)[]
      body: PdfContent[][]
      dontBreakRows?: boolean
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
    canvas?: PdfCanvasShape[]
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
