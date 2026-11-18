import * as Print from "expo-print"
import * as Sharing from "expo-sharing"
import type { Translate } from "../../../lib/i18n/i18nContext"
import { buildReceiptHtml, type ReceiptData } from "./receiptHtml"

/**
 * Turns the receipt into a PDF on the phone and opens the share sheet (save to Files, send by Zalo or mail). Returns false when
 * this phone cannot share a file. An error from printing is thrown for the screen to show.
 */
export async function shareReceipt(receipt: ReceiptData, t: Translate): Promise<boolean> {
  const { uri } = await Print.printToFileAsync({ html: buildReceiptHtml(receipt, t) })
  if (!(await Sharing.isAvailableAsync())) return false
  await Sharing.shareAsync(uri, { mimeType: "application/pdf", dialogTitle: t("wallet.receiptTitle", { fallback: "Giao dịch thành công" }) })
  return true
}
