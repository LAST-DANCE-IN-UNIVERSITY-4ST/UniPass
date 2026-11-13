import { describe, expect, it } from "vitest"
import { buildSpendingCsv } from "../../../src/features/spending/lib/csv"
import type { RideHistory } from "../../../src/types/ride"

function ride(partial: Partial<RideHistory>): RideHistory {
  return {
    rideId: 1,
    routeCode: "07",
    routeName: "Test",
    mode: "BUS",
    originStopName: "Cát Linh",
    originStopCode: null,
    originLatitude: null,
    originLongitude: null,
    destinationStopName: "Yên Nghĩa",
    destinationStopCode: null,
    destinationLatitude: null,
    destinationLongitude: null,
    boardedAt: "2026-11-07T01:00:00Z",
    alightedAt: "2026-11-07T01:20:00Z",
    distanceM: 6000,
    fareAmountVnd: 5700,
    heldAmountVnd: null,
    paymentClass: "ELECTRONIC",
    coverageType: "STORED_VALUE",
    status: "COMPLETED",
    ...partial,
  }
}

describe("buildSpendingCsv (UNI-89 U9, Q16)", () => {
  it("U9 writes the header and one row per ride, amounts and metres as the integers the API sent", () => {
    const csv = buildSpendingCsv([ride({}), ride({ rideId: 2, fareAmountVnd: 8595, distanceM: 700 })], ["id", "fare"])
    const lines = csv.split("\r\n")
    expect(lines).toHaveLength(3)
    expect(lines[0]).toBe("id,fare")
    expect(lines[1]).toContain(",5700,")
    expect(lines[2]).toContain("700,8595")
  })

  it("U9 wraps a cell with a comma or a quote in quotes and doubles the quote", () => {
    const csv = buildSpendingCsv([ride({ originStopName: 'Bến "A", Cầu Giấy' })], ["h"])
    expect(csv.split("\r\n")[1]).toContain('"Bến ""A"", Cầu Giấy"')
  })

  it("leaves a missing value empty", () => {
    const csv = buildSpendingCsv([ride({ alightedAt: null, fareAmountVnd: null })], ["h"])
    expect(csv.split("\r\n")[1]).toContain(",,")
  })
})
