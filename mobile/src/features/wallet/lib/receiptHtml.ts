import type { Translate } from "../../../lib/i18n/i18nContext"
import { formatDateTime } from "../../clearing/lib/clearingFormat"
import { formatVnd } from "./ledgerLabel"
import { shortOrderCode } from "./topUpFlow"

/** What the receipt prints: only values the server returned (UNI-80 Q13). */
export interface ReceiptData {
  amountVnd: number
  /** ZaloPay order code, or the ledger line id for a direct demo credit. */
  reference: string
  paidAt: string
  /** The balance now, never the balance "right after" this credit. */
  balanceVnd: number | null
  sandbox: boolean
  direct: boolean
}

function escapeHtml(text: string): string {
  return text.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;")
}

/**
 * The receipt of one successful top-up as an HTML page the phone turns into a PDF. Pure: no clock and no network. The same lines
 * as the web receipt: time, code, type, balance now; a label when the money is simulated or credited directly (demo).
 */
export function buildReceiptHtml(receipt: ReceiptData, t: Translate): string {
  const rows: [string, string][] = [
    [t("wallet.receiptTime", { fallback: "Thời gian" }), formatDateTime(receipt.paidAt)],
    [t("wallet.receiptCode", { fallback: "Mã giao dịch" }), shortOrderCode(receipt.reference)],
    [t("wallet.receiptType", { fallback: "Loại giao dịch" }), t("wallet.receiptTypeTopup", { fallback: "Nạp tiền vào ví" })],
  ]
  if (receipt.balanceVnd != null) rows.push([t("wallet.receiptBalanceNow", { fallback: "Số dư hiện tại" }), formatVnd(receipt.balanceVnd)])
  const labels: string[] = []
  if (receipt.sandbox) labels.push(t("wallet.receiptSandbox", { fallback: "SANDBOX · TIỀN GIẢ LẬP" }))
  if (receipt.direct) labels.push(t("wallet.receiptDirectDemo", { fallback: "Nạp trực tiếp (chế độ demo)" }))
  const body = rows.map(([label, value]) => `<tr><td class="k">${escapeHtml(label)}</td><td class="v">${escapeHtml(value)}</td></tr>`).join("")
  return `<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<style>body{font-family:Helvetica,Arial,sans-serif;color:#233b3b;padding:32px}h1{font-size:20px;text-align:center;margin:8px 0}
.brand{text-align:center;color:#718582;font-size:12px}.amount{text-align:center;font-size:32px;font-weight:700;color:#159957;margin:12px 0}
.tag{text-align:center;font-weight:700;color:#e99a16;margin-bottom:8px}table{width:100%;border-collapse:collapse;margin-top:16px}
td{padding:10px 0;border-bottom:1px solid #e4ebe8;font-size:14px}.k{color:#718582}.v{text-align:right;font-weight:600}</style></head>
<body><div class="brand">${escapeHtml(t("wallet.receiptBrand", { fallback: "UniPass · Vé liên thông" }))}</div>
<h1>${escapeHtml(t("wallet.receiptTitle", { fallback: "Giao dịch thành công" }))}</h1>
<div class="amount">${escapeHtml(formatVnd(receipt.amountVnd))}</div>
${labels.map((label) => `<div class="tag">${escapeHtml(label)}</div>`).join("")}
<table>${body}</table></body></html>`
}
