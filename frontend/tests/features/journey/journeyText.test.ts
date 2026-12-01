import { describe, expect, it } from "vitest"
import { emptyReasonText, foldText, rankingReasonText, stopMatches } from "../../../src/features/journey/lib/journeyText"
import type { Translate } from "../../../src/lib/i18n/i18nContext"
import type { Journey } from "../../../src/features/journey/types"

/** Returns the key, and the reason when there is one, so a test can see which text was asked for. */
const t: Translate = (key, options) => (options?.reason !== undefined ? `${key}:${String(options.reason)}` : key)

const journey = (contrib?: Record<string, number>): Journey =>
  ({ rank: 1, recommended: true, totalMinutes: 30, transfers: 0, totalFareVnd: 0, standardFareVnd: 0, totalDistanceM: 0, walkMetres: 0, farWalk: false, insufficientBalance: false, legs: [], guide: [], contrib }) as Journey

/** UNI-91 Q10 (search without accents), SPECS 1.26 (the reason a journey is first), D4 (why nothing was found). */
describe("journeyText", () => {
  it("foldText: lower case without accents, đ as d, so 'cat linh' finds 'Cát Linh'", () => {
    expect(foldText("Cát Linh")).toBe("cat linh")
    expect(foldText("  Đống Đa ")).toBe("dong da")
  })

  it("stopMatches: the folded query is inside the folded name or code; an empty query matches all", () => {
    const stop = { stopName: "Cát Linh", stopCode: "METRO_2A_cat-linh" }

    expect(stopMatches(stop, "cat linh")).toBe(true)
    expect(stopMatches(stop, "METRO_2A")).toBe(true)
    expect(stopMatches(stop, "hà đông")).toBe(false)
    expect(stopMatches(stop, "")).toBe(true)
  })

  it("emptyReasonText: each reason has its own message and NONE has none", () => {
    expect(emptyReasonText("NO_NEARBY_ORIGIN_STOP", t)).toBe("journey.emptyOrigin")
    expect(emptyReasonText("NO_NEARBY_DESTINATION_STOP", t)).toBe("journey.emptyDestination")
    expect(emptyReasonText("NOT_CONNECTED", t)).toBe("journey.emptyNotConnected")
    expect(emptyReasonText("NONE", t)).toBe("")
  })

  it("rankingReasonText: names the factor where the first journey beats the next one the most", () => {
    const best = journey({ in_vehicle: -1, wait: -0.3, walk: -0.3, transfer: 0, cost: -1 })
    const next = journey({ in_vehicle: -0.9, wait: -0.3, walk: -0.3, transfer: -0.9, cost: -1 })

    expect(rankingReasonText(best, next, t)).toBe("journey.aiReasonPrefix:journey.whyTransfer")
  })

  it("rankingReasonText: nothing to say without a second journey, without factor shares, or when they are equal", () => {
    const shares = { in_vehicle: -1, wait: -0.3, walk: -0.3, transfer: 0, cost: -1 }

    expect(rankingReasonText(journey(shares), undefined, t)).toBe("")
    expect(rankingReasonText(journey(undefined), journey(shares), t)).toBe("")
    expect(rankingReasonText(journey(shares), journey(shares), t)).toBe("")
  })
})
