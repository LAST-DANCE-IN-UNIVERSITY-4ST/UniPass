import type { PdfContent, PdfDocDefinition } from "pdfmake/build/pdfmake"
import type { Translate } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "./ledgerLabel"

/** What the PDF receipt prints: only values the server returned (UNI-80 Q13). */
export interface TopUpReceiptData {
  amountVnd: number
  /** ZaloPay order code, or the ledger line id for a direct demo credit. */
  reference: string
  /** ISO time of the credit. */
  paidAt: string
  /** Balance printed on the slip. */
  balanceVnd: number
  /** True when it is the balance now rather than the balance right after this credit. */
  balanceIsCurrent: boolean
  /** True when the money moved through the gateway sandbox: the slip says it is simulated. */
  sandbox: boolean
  /** True for the demo credit that has no gateway. */
  direct: boolean
}

function timeLabel(iso: string): string {
  const parsed = new Date(iso)
  if (Number.isNaN(parsed.getTime())) return "—"
  return parsed.toLocaleString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh", hour12: false })
}

/** The receipt of one successful top-up as a pdfmake definition. Pure: no clock, no network. */
export function buildTopUpReceiptDocument(receipt: TopUpReceiptData, t: Translate): PdfDocDefinition {
  const rows: [string, string][] = [
    [t("wallet.receiptTime", { fallback: "Thời gian" }), timeLabel(receipt.paidAt)],
    [t("wallet.receiptCode", { fallback: "Mã giao dịch" }), receipt.reference],
    [t("wallet.receiptType", { fallback: "Loại giao dịch" }), t("wallet.receiptTypeTopup", { fallback: "Nạp tiền vào ví" })],
    [
      receipt.balanceIsCurrent
        ? t("wallet.receiptBalanceNow", { fallback: "Số dư hiện tại" })
        : t("wallet.receiptBalance", { fallback: "Số dư sau giao dịch" }),
      formatVnd(receipt.balanceVnd),
    ],
  ]
  const content: PdfContent[] = [
    { text: t("wallet.receiptBrand", { fallback: "UniPass · Vé liên thông" }), fontSize: 10, alignment: "center" },
    { text: t("wallet.receiptTitle", { fallback: "Giao dịch thành công" }), fontSize: 16, bold: true, alignment: "center", margin: [0, 6, 0, 2] },
    { text: formatVnd(receipt.amountVnd), fontSize: 24, bold: true, alignment: "center", margin: [0, 6, 0, 12] },
  ]
  if (receipt.sandbox) {
    content.push({
      text: t("wallet.receiptSandbox", { fallback: "SANDBOX · TIỀN GIẢ LẬP" }),
      bold: true,
      alignment: "center",
      margin: [0, 0, 0, 12],
    })
  }
  if (receipt.direct) {
    content.push({
      text: t("wallet.receiptDirectDemo", { fallback: "Nạp trực tiếp (chế độ demo)" }),
      bold: true,
      alignment: "center",
      margin: [0, 0, 0, 12],
    })
  }
  content.push({
    table: {
      widths: ["40%", "60%"],
      body: rows.map(([label, value]) => [{ text: label, color: "gray" }, { text: value, alignment: "right" as const }]),
    },
    layout: "lightHorizontalLines",
  })
  return {
    info: { title: t("wallet.receiptTitle", { fallback: "Giao dịch thành công" }), author: "UniPass" },
    pageSize: "A4",
    pageMargins: [60, 60, 60, 60],
    defaultStyle: { font: "Roboto", fontSize: 11 },
    content,
  }
}
