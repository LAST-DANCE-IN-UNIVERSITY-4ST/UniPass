import { describe, expect, it } from "vitest"
import {
  lineDistanceKm,
  riderSummary,
  sumKnown,
  sumKnownKm,
} from "../../../src/features/clearing/lib/lineMetrics"

// UNI-84 TEST.md T12, T13, T21, T14: kilometres and totals of a settlement line come from the API only (SPECS B7, Q7, Q10).
describe("UNI-84 lineMetrics", () => {
  it("T12 lineDistanceKm gives null when the API sent no metres, never 22 or 13", () => {
    expect(lineDistanceKm({ totalDistanceM: undefined, biDistanceKm: undefined })).toBeNull()
    expect(lineDistanceKm({ totalDistanceM: null as unknown as undefined, biDistanceKm: undefined })).toBeNull()
  })

  it("T13 lineDistanceKm turns 3500 metres into 3.5 km", () => {
    expect(lineDistanceKm({ totalDistanceM: 3500 })).toBe(3.5)
  })

  it("T21 lineDistanceKm keeps 0 metres as 0, not null", () => {
    expect(lineDistanceKm({ totalDistanceM: 0 })).toBe(0)
  })

  it("T14 sumKnown skips null values and is null when every value is null", () => {
    expect(sumKnown([10, null, 2.5])).toBe(12.5)
    expect(sumKnown([null, null])).toBeNull()
  })

  it("T22 sumKnownKm keeps one decimal", () => {
    expect(sumKnownKm([10, null, 2.55])).toBe(12.6)
  })

  it("T29 riderSummary lists the names and counts the riders not listed; null when the line has no rider figure", () => {
    expect(riderSummary({ passengerNames: ["An", "Bình", "Chi"], passengerCount: 5 })).toEqual({
      names: ["An", "Bình", "Chi"],
      others: 2,
    })
    expect(riderSummary({ passengerNames: [], passengerCount: 1 })).toEqual({ names: [], others: 1 })
    expect(riderSummary({})).toBeNull()
  })
})
