import { describe, expect, it } from "vitest"
import { pickQrTicket } from "../../../src/features/card/lib/pickQrTicket"
import type { PassengerTicket } from "../../../src/types/ticket"

function ticket(partial: Partial<PassengerTicket> & Pick<PassengerTicket, "passengerTicketId" | "status">): PassengerTicket {
  return {
    ticketNo: partial.passengerTicketId,
    productCode: "MULTI_DAY",
    riderClass: "STANDARD",
    pricePaidVnd: 15000,
    purchasedAt: "2026-11-01T00:00:00Z",
    ...partial,
  }
}

const now = Date.parse("2026-11-10T08:00:00Z")

describe("pickQrTicket", () => {
  it("prefers the active pass that ends latest", () => {
    const early = ticket({
      passengerTicketId: "a",
      status: "ACTIVE",
      validFrom: "2026-11-09T00:00:00Z",
      validTo: "2026-11-10T12:00:00Z",
    })
    const later = ticket({
      passengerTicketId: "b",
      status: "ACTIVE",
      validFrom: "2026-11-01T00:00:00Z",
      validTo: "2026-12-01T00:00:00Z",
    })
    expect(pickQrTicket([early, later], now)?.passengerTicketId).toBe("b")
  })

  it("uses the newest unused pass when none is active", () => {
    const older = ticket({ passengerTicketId: "a", status: "ISSUED", purchasedAt: "2026-11-01T00:00:00Z" })
    const newer = ticket({ passengerTicketId: "b", status: "ISSUED", purchasedAt: "2026-11-08T00:00:00Z" })
    expect(pickQrTicket([older, newer], now)?.passengerTicketId).toBe("b")
  })

  it("ignores an expired active pass and a cancelled pass", () => {
    const expired = ticket({
      passengerTicketId: "a",
      status: "ACTIVE",
      validTo: "2026-11-01T00:00:00Z",
    })
    const cancelled = ticket({ passengerTicketId: "b", status: "CANCELLED" })
    expect(pickQrTicket([expired, cancelled], now)).toBeNull()
  })
})
