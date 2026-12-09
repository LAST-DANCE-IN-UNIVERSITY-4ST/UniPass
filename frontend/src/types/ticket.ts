/** DTOs of the UNI-30/UNI-37/UNI-38 ticket-order and recommendation API. Field names match the Spring Boot classes. */

export type RiderClass = "STANDARD" | "PRIORITY"
export type TicketOrderStatus =
  | "DRAFT"
  | "AWAITING_PAYMENT"
  | "PAID"
  | "ISSUING"
  | "ISSUED"
  | "CANCELLED"
  | "REFUNDED"
  | "PARTIAL_REFUND"

/** `TicketOrderLineResponse.java`. */
export interface TicketOrderLine {
  lineNo: number
  productCode: string
  quantity: number
  riderClass: RiderClass
  unitPriceVnd: number
  lineAmountVnd: number
}

/** `TicketOrderResponse.java`. */
export interface TicketOrder {
  ticketOrderId: string
  orderNo: string
  status: TicketOrderStatus
  subtotalVnd: number
  discountVnd: number
  totalAmountVnd: number
  paidAmountVnd: number
  lines: TicketOrderLine[]
  placedAt: string
  paidAt?: string
}

export type PassengerTicketStatus = "ISSUED" | "ACTIVE" | "EXHAUSTED" | "EXPIRED" | "CANCELLED" | "REFUNDED"

/** `PassengerTicketResponse.java`. */
export interface PassengerTicket {
  passengerTicketId: string
  ticketNo: string
  productCode: string
  riderClass: RiderClass
  pricePaidVnd: number
  status: PassengerTicketStatus
  purchasedAt: string
  /** Empty until the first tap. The server sets both; the screen does not add days. */
  validFrom?: string | null
  validTo?: string | null
}

/** `PayTicketOrderResponse.java`. */
export interface PayTicketOrderResult {
  order: TicketOrder
  tickets: PassengerTicket[]
  payment?: { paymentId: string; method: string; status: string; amountVnd: number; paidAt: string } | null
  /** Wallet balance right after the payment. */
  balanceAfterVnd?: number | null
}

/** `TicketRecommendationResponse.java` (UNI-37, read endpoint added UNI-38 Q2). */
export interface TicketRecommendation {
  recommendationId: string
  recommendedProductCode: string
  recommendedRiderClass: RiderClass
  estimatedSavingVnd: number
  baselineCostVnd: number
  validUntil: string
  generatedAt: string
}

/** `MyTicketSuggestionResponse.java`. Amounts are computed on the server when the passenger opens Gợi ý vé. */
export interface TicketSuggestion {
  suggested: boolean
  recommendedProductCode: string
  recommendedRiderClass: RiderClass
  baselineCostVnd: number
  cheapestScaledVnd: number
  estimatedSavingVnd: number
  ridesCount: number
  validUntil?: string
  generatedAt?: string
}

/** One row of GET /ticket-products/shelf. Amounts are server prices; the screen does not halve them. */
export type TicketShelfPrice = {
  productCode: string
  allowsPriorityPrice: boolean
  standardPriceVnd: number
  priorityPriceVnd: number | null
  appliedRiderClass: RiderClass
  appliedPriceVnd: number
  /** True for the month pass while a concession application waits for staff (409 ENTITLEMENT_REVIEW_PENDING on buy). */
  blockedByPendingReview: boolean
}

/** A legal document a ticket price rests on (tblLegalDocument). */
export type LegalDocumentDto = {
  documentCode: string
  documentNo: string | null
  title: string
  issuingBody: string
  effectiveDate: string | null
}
