import { describe, expect, it } from "vitest"
import { FARE_EXAMPLE_KEYS, POLICY_TABS } from "../../../src/features/policy/policyContent"
import { translate } from "../../../src/lib/i18n/i18nContext"

const GROUPS = POLICY_TABS.flatMap((tab) => tab.groups)

const ALL_KEYS = [
  ...POLICY_TABS.map((tab) => tab.labelKey),
  ...GROUPS.flatMap((group) => [group.titleKey, group.sourceKey, ...group.itemKeys]),
  ...FARE_EXAMPLE_KEYS.flatMap((key) => [`policy.fareExamples.rows.${key}.trip`, `policy.fareExamples.rows.${key}.amount`]),
]

describe("policyContent", () => {
  it("U1 the tabs are system, fares, concessions, rules in that order", () => {
    // Given / When
    const keys = POLICY_TABS.map((tab) => tab.key)

    // Then — SPECS Q4 B
    expect(keys).toEqual(["system", "fares", "concessions", "rules"])
  })

  it.each(GROUPS)("U2 the block $key has at least one sentence and a source", (group) => {
    // Then — SPECS Q10
    expect(group.itemKeys.length).toBeGreaterThan(0)
    expect(group.sourceKey).toMatch(/\.source$/)
  })

  it.each(ALL_KEYS)("U3 %s exists in both the vi and en dictionaries", (key) => {
    // Then — SPECS Q9: translate returns the key itself when the dictionary has no entry and no fallback is given
    expect(translate("vi", key)).not.toBe(key)
    expect(translate("en", key)).not.toBe(key)
  })
})
