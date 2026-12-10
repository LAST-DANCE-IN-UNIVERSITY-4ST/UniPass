import type { JourneyModelCard, RankerKey, RankerMetrics } from "../../../types/aiModel"

/** Times out of 100 that a hit rate stands for: 0.736 is 74. A display of a rate the server computed, not a calculation of money. */
export function outOf100(rate: number): number {
  return Math.round(rate * 100)
}

/** Standard error of a hit rate over n held-out queries: sqrt(p (1 - p) / n). Shows how much a small gap can be noise. */
export function top1StdError(top1: number, n: number): number {
  return n > 0 ? Math.sqrt((top1 * (1 - top1)) / n) : 0
}

export type Verdict = "better" | "same" | "worse"

/** The model against the hand-set weights: "same" when the gap is within two standard errors (only noise), else better or worse. UNI-91 SPECS 1.35. */
export function verdictVsHand(card: JourneyModelCard): Verdict {
  const gap = card.metrics.learnedModel.top1 - card.metrics.handWeights.top1
  if (Math.abs(gap) <= 2 * top1StdError(card.metrics.learnedModel.top1, card.nTest)) {
    return "same"
  }
  return gap > 0 ? "better" : "worse"
}

/** True when `name` is already in `existing`, ignoring case and extra spaces; an empty name is never taken (SPECS 1.47). */
export function isNameTaken(name: string, existing: readonly string[]): boolean {
  const norm = (value: string): string => value.trim().replace(/\s+/g, " ").toLowerCase()
  const wanted = norm(name)
  return wanted !== "" && existing.some((other) => norm(other) === wanted)
}

/** The four rankers as bars out of 100, the AI first. */
export const HIT_ORDER: readonly RankerKey[] = ["learnedModel", "handWeights", "alwaysFastest", "alwaysCheapest"]

export function hitRows(card: JourneyModelCard): Array<{ key: RankerKey; value: number }> {
  return HIT_ORDER.map((key) => ({ key, value: outOf100(card.metrics[key].top1) }))
}

/** One bar of "what the AI cares about": minutes on the vehicle a factor is worth. */
export type FactorRow = { key: string; value: number; unit: "minutes" }

/** The factors the version weighs most, largest first, as minutes on the vehicle (LOGIT is the only algorithm). */
export function factorRows(card: JourneyModelCard): FactorRow[] {
  const m = card.betaMeaning
  return [
    { key: "transfer", value: m.transferInVehicleMin },
    { key: "walk", value: m.walkMinInVehicleMin },
    { key: "wait", value: m.waitMinInVehicleMin },
    { key: "cost", value: m.thousandVndInVehicleMin },
  ]
    .filter((row) => Number.isFinite(row.value))
    .map((row) => ({ ...row, unit: "minutes" as const }))
    .sort((a, b) => b.value - a.value)
}

/** Rows of the grouped bar chart in the technical details: one row per metric, one column per ranker. */
export function chartRows(
  metrics: Record<RankerKey, RankerMetrics>,
  labelOf: (metric: "top1" | "mrr" | "ndcg3") => string,
): Array<Record<string, number | string>> {
  return (["top1", "mrr", "ndcg3"] as const).map((metric) => {
    const row: Record<string, number | string> = { metric: labelOf(metric) }
    for (const key of Object.keys(metrics) as RankerKey[]) {
      row[key] = Number(metrics[key][metric].toFixed(3))
    }
    return row
  })
}

/** The factors of the weight table in the technical details, each with its meaning in minutes on the vehicle. */
export function betaRows(card: JourneyModelCard): Array<{ key: string; weight: number; inVehicleMin: number }> {
  const base = card.betas.in_vehicle
  return ["in_vehicle", "wait", "walk", "transfer", "cost"]
    .filter((key) => card.betas[key] !== undefined)
    .map((key) => ({ key, weight: card.betas[key], inVehicleMin: base > 0 ? card.betas[key] / base : 0 }))
}

/** One row per entitlement code of the version: its query count and the weight of waiting, walking and transfers that group is scored with (the common weight plus its own extra, which is 0 for a group without one; never below 0, as the ranking clamps it, api/domain/journey_ranking.py). UNI-91 SPECS 1.56. */
export function groupRows(card: JourneyModelCard): Array<{ code: string; count: number; wait: number; walk: number; transfer: number }> {
  const deltas = card.deltas ?? {}
  return Object.entries(card.entitlementCounts)
    .map(([code, count]) => {
      const d = deltas[code]
      return {
        code,
        count,
        wait: Math.max(0, (card.betas.wait ?? 0) + (d?.wait ?? 0)),
        walk: Math.max(0, (card.betas.walk ?? 0) + (d?.walk ?? 0)),
        transfer: Math.max(0, (card.betas.transfer ?? 0) + (d?.transfer ?? 0)),
      }
    })
    .sort((x, y) => y.count - x.count)
}
