import { apiRequest, ApiError } from "../lib/api/apiClient"
import type { PageResponse } from "../types/page"
import type { PassengerTicket, PayTicketOrderResult, TicketOrder, LegalDocumentDto, TicketShelfPrice } from "../types/ticket"

/** Narrows `data` of `POST /ticket-orders` (`TicketOrderResponse.java`). Server-fixed fields only; no price is computed here. */
function toTicketOrder(data: unknown): TicketOrder {
  const order = data as Partial<TicketOrder> | null
  if (
    order === null ||
    typeof order !== "object" ||
    typeof order.ticketOrderId !== "string" ||
    typeof order.status !== "string" ||
    typeof order.totalAmountVnd !== "number" ||
    !Array.isArray(order.lines)
  ) {
    throw new ApiError(0, "")
  }
  return order as TicketOrder
}

/** Narrows `data` of `POST /ticket-orders/{id}/payments` (`PayTicketOrderResponse.java`). */
function toPayResult(data: unknown): PayTicketOrderResult {
  const result = data as Partial<PayTicketOrderResult> | null
  if (result === null || typeof result !== "object" || !result.order || !Array.isArray(result.tickets)) {
    throw new ApiError(0, "")
  }
  return { order: toTicketOrder(result.order), tickets: result.tickets, payment: result.payment ?? null, balanceAfterVnd: result.balanceAfterVnd ?? null }
}

/**
 * Places one order for one product, one ticket. The server fixes today's price and the caller's price class
 * (UNI-38 Q4: one product per call; `docs/api/thu.md` POST /ticket-orders). Never computes a price here.
 * `idempotencyKey` is the caller's to generate and reuse: the same key on a retry of the same attempt is what makes
 * the server's own replay protection work (auto-review round 1 R1) — a fresh key on every call never would.
 */
export async function placeTicketOrder(transitAccountId: string, productCode: string, idempotencyKey: string): Promise<TicketOrder> {
  return toTicketOrder(
    await apiRequest<unknown>("/ticket-orders", {
      method: "POST",
      body: { transitAccountId, lines: [{ productCode, quantity: 1 }] },
      headers: { "Idempotency-Key": idempotencyKey },
    }),
  )
}

/** Pays an AWAITING_PAYMENT order from the wallet and receives the issued tickets. Same `idempotencyKey` contract as above. */
export async function payTicketOrder(ticketOrderId: string, idempotencyKey: string, pin?: string): Promise<PayTicketOrderResult> {
  return toPayResult(
    await apiRequest<unknown>(`/ticket-orders/${ticketOrderId}/payments`, {
      method: "POST",
      // The wallet PIN confirms a payment above 0 VND; the server checks it and ignores it for a free order (UNI-90 Q15, Q16).
      body: { method: "WALLET", ...(pin ? { pin } : {}) },
      headers: { "Idempotency-Key": idempotencyKey },
    }),
  )
}

/** Today's catalog prices for the signed-in passenger. Source: GET /ticket-products/shelf. */
export function listTicketShelf(): Promise<TicketShelfPrice[]> {
  return apiRequest<TicketShelfPrice[]>("/ticket-products/shelf")
}

/** The caller's own purchased tickets, newest first, paged. Source: GET /passenger-tickets/mine (UNI-72 Q1). */
export function listMyTickets(page = 0, size = 20): Promise<PageResponse<PassengerTicket>> {
  return apiRequest<PageResponse<PassengerTicket>>(`/passenger-tickets/mine?page=${page}&size=${size}`)
}

/**
 * Cancels the caller's own ISSUED ticket and refunds it in full to the wallet. `idempotencyKey` is the caller's to
 * generate and reuse on a retry of the same attempt, same contract as `placeTicketOrder` (UNI-75 Q1).
 * Source: POST /passenger-tickets/{id}/cancel.
 */
export function cancelTicket(passengerTicketId: string, idempotencyKey: string): Promise<PassengerTicket> {
  return apiRequest<PassengerTicket>(`/passenger-tickets/${passengerTicketId}/cancel`, {
    method: "POST",
    headers: { "Idempotency-Key": idempotencyKey },
  })
}

/** The official legal documents the ticket prices rest on, for the "Căn cứ pháp lý" lines of the order confirmation (UNI-90 Q14). */
export function listLegalBasis(): Promise<LegalDocumentDto[]> {
  return apiRequest<LegalDocumentDto[]>("/fares/legal-basis")
}
