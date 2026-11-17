/** One refunded month pass on a refund bill. Mirrors ConcessionRefundReceiptResponse.Line.java; amounts are integer VND. */
export type RefundReceiptLine = {
  ticketNo: string
  productCode: string
  standardPriceVnd: number
  concessionPriceVnd: number
  differenceVnd: number
  validityDays: number
  refundDays: number
  effectiveFrom: string
  refundVnd: number
}

/** The refund bill opened from the refund notification. Mirrors ConcessionRefundReceiptResponse.java (UNI-90). */
export type RefundReceipt = {
  receiptId: string
  receiptNo: string
  entitlementName: string
  holderName: string
  legalBasis: string
  approvedAt: string
  totalRefundVnd: number
  balanceAfterVnd: number
  lines: RefundReceiptLine[]
}
