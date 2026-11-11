import type { PassengerTicket } from "../../../types/ticket"

function time(value: string | null | undefined): number {
  if (!value) return Number.NaN
  return Date.parse(value)
}

function byId(a: PassengerTicket, b: PassengerTicket): number {
  return a.passengerTicketId.localeCompare(b.passengerTicketId)
}

/**
 * The ticket the gate would use now: an ACTIVE pass still inside ValidTo (latest end first),
 * otherwise the newest ISSUED pass. Expired, cancelled and refunded passes are ignored.
 * Dates are compared, never computed. Source: TicketLifecycleCalculator.pick, without the expire-only fallback.
 */
export function pickQrTicket(tickets: readonly PassengerTicket[], nowMs: number): PassengerTicket | null {
  const usableActive = tickets
    .filter((ticket) => ticket.status === "ACTIVE" && !Number.isNaN(time(ticket.validTo)) && nowMs <= time(ticket.validTo))
    .sort((a, b) => time(b.validTo) - time(a.validTo) || byId(a, b))
  if (usableActive.length > 0) return usableActive[0]

  const issued = tickets
    .filter((ticket) => ticket.status === "ISSUED")
    .sort((a, b) => time(b.purchasedAt) - time(a.purchasedAt) || byId(a, b))
  return issued[0] ?? null
}
