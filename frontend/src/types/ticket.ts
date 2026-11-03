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
}

/** `PayTicketOrderResponse.java`. */
export interface PayTicketOrderResult {
  order: TicketOrder
  tickets: PassengerTicket[]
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
