export type PolicyTabKey = "system" | "fares" | "concessions" | "rules"

/** One block of a tab: a title, its sentences and the documents they come from (all i18n keys). */
export interface PolicyGroup {
  key: string
  titleKey: string
  itemKeys: readonly string[]
  sourceKey: string
  /** Shows the worked fare examples of UNI-49 SPECS B3 under the sentences. */
  showFareExamples?: boolean
}

export interface PolicyTab {
  key: PolicyTabKey
  labelKey: string
  groups: readonly PolicyGroup[]
}

/** Builds a group whose keys live under `policy.groups.<key>` in both dictionaries. */
function group(key: string, itemNames: readonly string[], showFareExamples = false): PolicyGroup {
  const base = `policy.groups.${key}`
  return {
    key,
    titleKey: `${base}.title`,
    itemKeys: itemNames.map((name) => `${base}.items.${name}`),
    sourceKey: `${base}.source`,
    showFareExamples,
  }
}

/** Rows of the worked fare example table, figures quoted from QĐ 3316 (UNI-49 SPECS B3, Q8). */
export const FARE_EXAMPLE_KEYS: readonly string[] = ["metro1to2", "metro1to12", "busElectronic1km", "busCash1km"]

/** True when a string (for example a URL hash) names one of the four tabs. */
export function isPolicyTabKey(value: string): value is PolicyTabKey {
  return POLICY_TABS.some((tab) => tab.key === value)
}

/** The four tabs of /policy and their content, in display order (UNI-49 SPECS §1.1 A–E, Q4, Q6, Q10). */
export const POLICY_TABS: readonly PolicyTab[] = [
  {
    key: "system",
    labelKey: "policy.tabs.system",
    groups: [
      group("network", ["modes", "coverage"]),
      group("card", ["oneAccount", "oneCard", "qrRefresh", "tapInOut"]),
      group("revenue", ["split"]),
    ],
  },
  {
    key: "fares",
    labelKey: "policy.tabs.fares",
    groups: [
      group("singleRide", ["payPerRide", "formula", "electronic", "cash"], true),
      group("busHold", ["hold", "release", "missedTapOut"]),
      group("passes", ["prices", "validity", "tap", "insurance"]),
    ],
  },
  {
    key: "concessions",
    labelKey: "policy.tabs.concessions",
    groups: [
      group("free", ["groups"]),
      group("priority", ["groups", "apply"]),
      group("ringOne", ["waiver"]),
    ],
  },
  {
    key: "rules",
    labelKey: "policy.tabs.rules",
    groups: [
      group("legal", ["qd3316", "nq07", "qd3680", "notice"]),
      group("account", ["password", "lockout", "session"]),
    ],
  },
]
