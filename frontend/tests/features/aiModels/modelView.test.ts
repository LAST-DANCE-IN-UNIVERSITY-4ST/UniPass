import { describe, expect, it } from "vitest"
import { factorRows, groupRows, hitRows, isNameTaken, outOf100, top1StdError, verdictVsHand } from "../../../src/features/aiModels/lib/modelView"
import type { JourneyModelCard, RankerKey, RankerMetrics } from "../../../src/types/aiModel"

const metrics = (top1: number): RankerMetrics => ({ top1, mrr: 0, ndcg3: 0 })

/** A card with only what the views read: hit rates of the four rankers, the size of the held-out set, the weights or the importance. */
function card(rates: Record<RankerKey, number>, extra: Partial<JourneyModelCard> = {}): JourneyModelCard {
  return {
    nTest: 159,
    contribAvailable: true,
    betaMeaning: {},
    importance: {},
    metrics: {
      learnedModel: metrics(rates.learnedModel),
      handWeights: metrics(rates.handWeights),
      alwaysFastest: metrics(rates.alwaysFastest),
      alwaysCheapest: metrics(rates.alwaysCheapest),
    },
    ...extra,
  } as JourneyModelCard
}

const RUN = { learnedModel: 0.736, handWeights: 0.748, alwaysFastest: 0.459, alwaysCheapest: 0.453 }

/** UNI-91 TEST.md U45, T100, T114: what the admin screen says about a model, from the numbers on its card. */
describe("modelView", () => {
  it("U45 outOf100: a hit rate as a count out of 100, rounded", () => {
    expect(outOf100(0.736)).toBe(74)
    expect(outOf100(0.459)).toBe(46)
    expect(outOf100(0.748)).toBe(75)
  })

  it("top1StdError: sqrt(p(1-p)/n) over the held-out queries", () => {
    expect(top1StdError(0.736, 159)).toBeCloseTo(Math.sqrt((0.736 * 0.264) / 159), 10)
    expect(top1StdError(0.5, 0)).toBe(0)
  })

  it("U45 verdictVsHand: a gap of 0.012 with 159 queries is inside two standard errors, so 'same'", () => {
    expect(verdictVsHand(card(RUN))).toBe("same")
  })

  it("verdictVsHand: a gap beyond two standard errors is better or worse", () => {
    expect(verdictVsHand(card({ ...RUN, learnedModel: 0.9, handWeights: 0.7 }))).toBe("better")
    expect(verdictVsHand(card({ ...RUN, learnedModel: 0.5, handWeights: 0.8 }))).toBe("worse")
  })

  it("hitRows: the AI first, then hand-set weights, always fastest, always cheapest, as counts out of 100", () => {
    expect(hitRows(card(RUN))).toEqual([
      { key: "learnedModel", value: 74 },
      { key: "handWeights", value: 75 },
      { key: "alwaysFastest", value: 46 },
      { key: "alwaysCheapest", value: 45 },
    ])
  })

  it("factorRows (logit): the four weights in minutes on the vehicle, the biggest first", () => {
    const rows = factorRows(
      card(RUN, { betaMeaning: { transferInVehicleMin: 18.87, waitMinInVehicleMin: 2.9, walkMinInVehicleMin: 3.18, thousandVndInVehicleMin: 2.24 } }),
    )

    expect(rows.map((row) => row.key)).toEqual(["transfer", "walk", "wait", "cost"])
    expect(rows.every((row) => row.unit === "minutes")).toBe(true)
    expect(rows[0].value).toBe(18.87)
  })

  it("T114 isNameTaken: the same name ignoring case and extra spaces is taken; an empty name never is", () => {
    expect(isNameTaken(" thử   a ", ["Thử A", "Thử B"])).toBe(true)
    expect(isNameTaken("Thử C", ["Thử A", "Thử B"])).toBe(false)
    expect(isNameTaken("   ", ["", "Thử B"])).toBe(false)
  })

  it("U72 groupRows: a group without its own weights shows exactly the common weights; one with them shows common plus its extra", () => {
    const card = {
      betas: { wait: 0.153, walk: 0.132, transfer: 0.693 },
      entitlementCounts: { NONE: 380, FREE_POOR: 53 },
      deltas: { FREE_POOR: { wait: 0.5, walk: 0.1, transfer: 0.2 } },
    } as unknown as JourneyModelCard

    const rows = groupRows(card)

    expect(rows.map((r) => r.code)).toEqual(["NONE", "FREE_POOR"])
    expect(rows[0]).toMatchObject({ count: 380, wait: 0.153, walk: 0.132, transfer: 0.693 })
    expect(rows[1].wait).toBeCloseTo(0.653, 9)
    expect(rows[1].walk).toBeCloseTo(0.232, 9)
    expect(rows[1].transfer).toBeCloseTo(0.893, 9)
  })
})
