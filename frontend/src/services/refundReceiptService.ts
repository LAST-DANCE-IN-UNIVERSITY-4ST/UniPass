import { apiRequest, ApiError } from "../lib/api/apiClient"
import type { RefundReceipt } from "../types/refund"

/** Narrows `data` of `GET /refund-receipts/{id}`; a body without the bill's key fields is treated as an unreadable answer. */
function toRefundReceipt(data: unknown): RefundReceipt {
  const receipt = data as Partial<RefundReceipt> | null
  if (
    receipt === null ||
    typeof receipt !== "object" ||
    typeof receipt.receiptNo !== "string" ||
    typeof receipt.totalRefundVnd !== "number" ||
    !Array.isArray(receipt.lines)
  ) {
    throw new ApiError(0, "")
  }
  return receipt as RefundReceipt
}

/** The caller's own refund bill. Source: GET /refund-receipts/{id} (UNI-90 SPECS 4b R9). */
export async function getRefundReceipt(receiptId: string): Promise<RefundReceipt> {
  return toRefundReceipt(await apiRequest<unknown>(`/refund-receipts/${encodeURIComponent(receiptId)}`))
}
