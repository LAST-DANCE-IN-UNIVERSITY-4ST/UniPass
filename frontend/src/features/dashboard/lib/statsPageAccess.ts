/** Staff statistics pages (operations metrics only — no fare amounts on this screen). */
export type StatsPageKey = "overview" | "routes" | "exceptions"

const ALL_PAGES: readonly StatsPageKey[] = ["overview", "routes", "exceptions"]

const FULL_ACCESS_ROLES = [
  "SYS_ADMIN",
  "ORG_ADMIN",
  "CLEARING_OPERATOR",
  "CLEARING_APPROVER",
  "REGULATOR_APPROVER",
  "FINANCE_APPROVER",
  "FINANCE_VIEWER",
  "AUDITOR",
] as const

/** Which statistics tabs a staff role may open. Fare and clearing figures use the settlement screen. */
export function visibleStatsPages(roles: readonly string[]): StatsPageKey[] {
  const roleSet = new Set(roles)
  if (FULL_ACCESS_ROLES.some((role) => roleSet.has(role))) {
    return [...ALL_PAGES]
  }

  const pages: StatsPageKey[] = []
  const accountant = roleSet.has("OPERATOR_ACCOUNTANT")
  const gateOps = roleSet.has("OPERATOR_STAFF")

  if (accountant || gateOps || roleSet.size === 0) {
    pages.push("overview", "routes", "exceptions")
  }

  if (pages.length === 0) {
    return [...ALL_PAGES]
  }
  return pages.filter((page, index) => pages.indexOf(page) === index)
}

export function statsPageLabelKey(page: StatsPageKey): string {
  switch (page) {
    case "overview":
      return "dashboard.stats.tab.overview"
    case "routes":
      return "dashboard.stats.tab.routesStops"
    case "exceptions":
      return "dashboard.stats.tab.exceptions"
  }
}