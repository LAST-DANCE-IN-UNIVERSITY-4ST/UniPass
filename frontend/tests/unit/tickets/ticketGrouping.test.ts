import { describe, expect, it } from "vitest"
import { formatCountdown, formatLiveCountdown, groupTickets, ticketGroupOf } from "../../../src/features/tickets/lib/ticketGrouping"
import type { Translate } from "../../../src/lib/i18n/i18nContext"
import type { PassengerTicket } from "../../../src/types/ticket"

// Fills {{name}} from the options, the way the app's translator does with a fallback.
const t: Translate = (_key, options) =>
  (options?.fallback ?? "").replace(/\{\{(\w+)\}\}/g, (_m, name: string) => String(options?.[name] ?? ""))

const NOW = Date.parse("2026-11-11T00:00:00Z")

function ticket(status: PassengerTicket["status"], validTo?: string | null): PassengerTicket {
  return {
    passengerTicketId: `id-${status}-${validTo ?? "none"}`,
    ticketNo: "T-1",
    productCode: "MULTI_DAY",
    riderClass: "STANDARD",
    pricePaidVnd: 30_000,
    status,
    purchasedAt: "2026-11-01T00:00:00Z",
    validTo,
  }
}

describe("ticketGroupOf (UNI-80 U4, PLAN G8)", () => {
  it.each([
    { id: "ACTIVE inside validTo", ticket: ticket("ACTIVE", "2026-11-12T00:00:00Z"), group: "current" },
    { id: "ACTIVE with no validTo", ticket: ticket("ACTIVE", null), group: "current" },
    { id: "ISSUED, not tapped yet", ticket: ticket("ISSUED"), group: "current" },
    { id: "ACTIVE past validTo", ticket: ticket("ACTIVE", "2026-11-10T23:59:59Z"), group: "ended" },
    { id: "EXPIRED", ticket: ticket("EXPIRED", "2026-11-20T00:00:00Z"), group: "ended" },
    { id: "EXHAUSTED", ticket: ticket("EXHAUSTED"), group: "ended" },
    { id: "CANCELLED", ticket: ticket("CANCELLED"), group: "ended" },
    { id: "REFUNDED", ticket: ticket("REFUNDED"), group: "ended" },
  ] as const)("U4 $id is $group", ({ ticket: item, group }) => {
    expect(ticketGroupOf(item, NOW)).toBe(group)
  })

  it("U4 groupTickets keeps the order given inside each group", () => {
    const a = ticket("ACTIVE", "2026-11-12T00:00:00Z")
    const b = ticket("EXPIRED")
    const c = ticket("ISSUED")
    const grouped = groupTickets([a, b, c], NOW)
    expect(grouped.current).toEqual([a, c])
    expect(grouped.ended).toEqual([b])
  })
})

describe("formatCountdown (UNI-80 U5)", () => {
  const hours = (h: number, extraMinutes = 0) => new Date(NOW + h * 3_600_000 + extraMinutes * 60_000).toISOString()

  it.each([
    { id: "90 hours", validTo: hours(90), text: "3 ngày 18 giờ" },
    { id: "5 hours 7 minutes", validTo: hours(5, 7), text: "5 giờ 7 phút" },
    { id: "42 minutes", validTo: hours(0, 42), text: "42 phút" },
    { id: "59 seconds", validTo: new Date(NOW + 59_000).toISOString(), text: "dưới 1 phút" },
    { id: "already past", validTo: new Date(NOW - 1000).toISOString(), text: "Đã hết hạn" },
    { id: "no end time", validTo: null, text: "" },
  ])("U5 $id reads $text", ({ validTo, text }) => {
    expect(formatCountdown(t, validTo, NOW)).toBe(text)
  })
})

describe("formatLiveCountdown", () => {
  it("counts days and a clock down to the second", () => {
    const validTo = new Date(NOW + (3 * 86_400 + 18 * 3_600 + 7 * 60 + 5) * 1000).toISOString()
    expect(formatLiveCountdown(t, validTo, NOW)).toBe("3 ngày 18:07:05")
  })

  it("counts a same-day remainder as hours, minutes and seconds", () => {
    const validTo = new Date(NOW + (5 * 3_600 + 7 * 60 + 12) * 1000).toISOString()
    expect(formatLiveCountdown(t, validTo, NOW)).toBe("05:07:12")
  })

  it("reads the last second and an ended pass", () => {
    expect(formatLiveCountdown(t, new Date(NOW + 59_000).toISOString(), NOW)).toBe("00:00:59")
    expect(formatLiveCountdown(t, new Date(NOW - 1000).toISOString(), NOW)).toBe("Đã hết hạn")
    expect(formatLiveCountdown(t, null, NOW)).toBe("")
  })
})
