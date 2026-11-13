import type { Translate } from "../../../lib/i18n/i18nContext"
import type { PassengerTicket } from "../../../types/ticket"

export type TicketGroup = "current" | "ended"

const ENDED_STATUSES = new Set<PassengerTicket["status"]>(["EXPIRED", "EXHAUSTED", "CANCELLED", "REFUNDED"])

/**
 * "Đang dùng" holds an ISSUED ticket (bought, not tapped yet) and an ACTIVE ticket still inside its end time.
 * Everything else, and an ACTIVE ticket past `validTo`, is "Đã hết hạn" (UNI-80 Q11, G8). The clock only decides how a
 * ticket is shown; the server still decides whether a tap is accepted.
 */
export function ticketGroupOf(ticket: PassengerTicket, nowMs: number): TicketGroup {
  if (ENDED_STATUSES.has(ticket.status)) return "ended"
  if (ticket.status === "ACTIVE" && ticket.validTo) {
    const end = Date.parse(ticket.validTo)
    if (!Number.isNaN(end) && nowMs > end) return "ended"
  }
  return "current"
}

/** Splits the tickets into the two groups, keeping the order given (newest first from the API). */
export function groupTickets(
  tickets: readonly PassengerTicket[],
  nowMs: number,
): { current: PassengerTicket[]; ended: PassengerTicket[] } {
  const current: PassengerTicket[] = []
  const ended: PassengerTicket[] = []
  for (const ticket of tickets) {
    if (ticketGroupOf(ticket, nowMs) === "current") current.push(ticket)
    else ended.push(ticket)
  }
  return { current, ended }
}

const MINUTE_MS = 60_000
const HOUR_MS = 60 * MINUTE_MS
const DAY_MS = 24 * HOUR_MS

/** Time left until `validTo`, as the two largest units. Empty string when there is no end time yet. */
export function formatCountdown(t: Translate, validTo: string | null | undefined, nowMs: number): string {
  if (!validTo) return ""
  const end = Date.parse(validTo)
  if (Number.isNaN(end)) return ""
  const left = end - nowMs
  if (left <= 0) return t("ticket.countdownEnded", { fallback: "Đã hết hạn" })
  if (left < MINUTE_MS) return t("ticket.countdownLessThanMinute", { fallback: "dưới 1 phút" })
  const days = Math.floor(left / DAY_MS)
  const hours = Math.floor((left % DAY_MS) / HOUR_MS)
  const minutes = Math.floor((left % HOUR_MS) / MINUTE_MS)
  if (days > 0) {
    return t("ticket.countdownDaysHours", { days, hours, fallback: "{{days}} ngày {{hours}} giờ" })
  }
  if (hours > 0) {
    return t("ticket.countdownHoursMinutes", { hours, minutes, fallback: "{{hours}} giờ {{minutes}} phút" })
  }
  return t("ticket.countdownMinutes", { minutes, fallback: "{{minutes}} phút" })
}

/** Remaining time as a clock that moves every second: "05:07:12", or "3 ngày 18:07:05" when a day or more is left. */
export function formatLiveCountdown(t: Translate, validTo: string | null | undefined, nowMs: number): string {
  if (!validTo) return ""
  const end = Date.parse(validTo)
  if (Number.isNaN(end)) return ""
  const left = end - nowMs
  if (left <= 0) return t("ticket.countdownEnded", { fallback: "Đã hết hạn" })
  const totalSeconds = Math.floor(left / 1000)
  const days = Math.floor(totalSeconds / 86_400)
  const hours = Math.floor((totalSeconds % 86_400) / 3_600)
  const minutes = Math.floor((totalSeconds % 3_600) / 60)
  const seconds = totalSeconds % 60
  const clock = [hours, minutes, seconds].map((part) => String(part).padStart(2, "0")).join(":")
  if (days > 0) return t("ticket.countdownLiveDays", { days, clock, fallback: "{{days}} ngày {{clock}}" })
  return clock
}
