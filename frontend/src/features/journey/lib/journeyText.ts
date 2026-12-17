import type { Translate } from "../../../lib/i18n/i18nContext"
import type { GuideStep, Journey, JourneyComparison, JourneyEmptyReason } from "../types"

/** Lower-case text without accents, so "cat linh" finds "Cát Linh" (UNI-91 Q10). */
export function foldText(text: string): string {
  return text
    .normalize("NFD")
    .replace(/\p{M}+/gu, "")
    .replace(/đ/gi, "d")
    .toLowerCase()
    .trim()
}

type NamedStop = { stopName: string; stopCode: string }

/** True when the folded query is inside the folded stop name or code. An empty query matches every stop. */
export function stopMatches(stop: NamedStop, query: string): boolean {
  const needle = foldText(query)
  if (needle === "") return true
  return foldText(stop.stopName).includes(needle) || foldText(stop.stopCode).includes(needle)
}

/** One guide sentence from the step code and the numbers of its leg (UNI-91 SPECS 1.12). Times are estimates. */
export function guideStepText(step: GuideStep, t: Translate): string {
  const params = {
    distance: step.distanceM,
    minutes: step.minutes,
    stops: step.stopCount,
    route: step.routeCode,
    from: step.fromName,
    to: step.toName,
  }
  switch (step.code) {
    case "WALK_TO_STOP":
      return t("journey.step.WALK_TO_STOP", { fallback: "Walk {{distance}} m (about {{minutes}} min) to {{to}}.", ...params })
    case "RIDE_BUS":
      return t("journey.step.RIDE_BUS", {
        fallback: "Take bus {{route}} from {{from}}, ride {{stops}} stops and get off at {{to}}.",
        ...params,
      })
    case "RIDE_METRO":
      return t("journey.step.RIDE_METRO", {
        fallback: "Take metro {{route}} from {{from}}, ride {{stops}} stops and get off at {{to}}.",
        ...params,
      })
    case "TAP_OUT_REMINDER":
      return t("journey.step.TAP_OUT_REMINDER", {
        fallback: "Remember to tap out when you get off at {{to}} so the held fare is refunded.",
        ...params,
      })
    case "TRANSFER_WALK":
      return t("journey.step.TRANSFER_WALK", {
        fallback: "Walk {{distance}} m (about {{minutes}} min) to {{to}} to change.",
        ...params,
      })
    case "WALK_TO_DESTINATION":
      return t("journey.step.WALK_TO_DESTINATION", {
        fallback: "Walk {{distance}} m (about {{minutes}} min) to your destination.",
        ...params,
      })
  }
}

/** The "why this one" sentence: how the recommended journey differs from the next one. Numbers come from the server. */
export function comparisonText(comparison: JourneyComparison, t: Translate): string {
  const parts: string[] = []
  if (comparison.minutesFaster > 0) {
    parts.push(t("journey.cmpFaster", { fallback: "{{n}} min faster", n: comparison.minutesFaster }))
  } else if (comparison.minutesFaster < 0) {
    parts.push(t("journey.cmpSlower", { fallback: "{{n}} min slower", n: -comparison.minutesFaster }))
  }
  if (comparison.fareDifferenceVnd > 0) {
    parts.push(t("journey.cmpCheaper", { fallback: "{{n}} ₫ cheaper", n: comparison.fareDifferenceVnd.toLocaleString("vi-VN") }))
  } else if (comparison.fareDifferenceVnd < 0) {
    parts.push(t("journey.cmpPricier", { fallback: "{{n}} ₫ more", n: (-comparison.fareDifferenceVnd).toLocaleString("vi-VN") }))
  }
  if (comparison.transfersDifference > 0) {
    parts.push(t("journey.cmpFewerTransfers", { fallback: "{{n}} fewer transfers", n: comparison.transfersDifference }))
  } else if (comparison.transfersDifference < 0) {
    parts.push(t("journey.cmpMoreTransfers", { fallback: "{{n}} more transfers", n: -comparison.transfersDifference }))
  }
  if (parts.length === 0) return t("journey.cmpSame", { fallback: "Similar to the next option." })
  return t("journey.cmpPrefix", { fallback: "Compared with the next option: {{parts}}.", parts: parts.join(", ") })
}

/** The message for a recommendation that holds no journey. */
export function emptyReasonText(reason: JourneyEmptyReason, t: Translate): string {
  switch (reason) {
    case "NO_NEARBY_ORIGIN_STOP":
      return t("journey.emptyOrigin", { fallback: "No stop near your start. Pick a stop instead." })
    case "NO_NEARBY_DESTINATION_STOP":
      return t("journey.emptyDestination", { fallback: "No stop near your destination. Pick a stop instead." })
    case "NOT_CONNECTED":
      return t("journey.emptyNotConnected", { fallback: "No bus or metro connection found between these two points." })
    case "NONE":
      return ""
  }
}

const REASON_KEYS: Record<string, string> = {
  in_vehicle: "journey.whyInVehicle",
  wait: "journey.whyWait",
  walk: "journey.whyWalk",
  transfer: "journey.whyTransfer",
  cost: "journey.whyCost",
}

/** The factor where the best journey beats the next one the most in the AI score, as a short phrase. Empty when there is none. UNI-91 SPECS 1.26. */
export function rankingReasonText(best: Journey, next: Journey | undefined, t: Translate): string {
  if (!best.contrib || !next?.contrib) {
    return ""
  }
  let topKey = ""
  let topGain = 1e-9
  for (const key of Object.keys(REASON_KEYS)) {
    const gain = (best.contrib[key] ?? 0) - (next.contrib[key] ?? 0)
    if (gain > topGain) {
      topGain = gain
      topKey = key
    }
  }
  if (!topKey) {
    return ""
  }
  return t("journey.aiReasonPrefix", { fallback: "Xếp đầu vì {{reason}}.", reason: t(REASON_KEYS[topKey], { fallback: topKey }) })
}
