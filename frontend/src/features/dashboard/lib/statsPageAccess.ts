/** The four staff statistics pages (simplified operations dashboard). */
export type StatsPageKey = "overview" | "routes" | "revenue" | "exceptions"

const ALL_PAGES: readonly StatsPageKey[] = ["overview", "routes", "revenue", "exceptions"]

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

/**
 * Which statistics tabs a staff role may open. Operations: overview, routes, exceptions; accounting: revenue,
 * exceptions; regulators and clearing officers see all four.
 */
export function visibleStatsPages(roles: readonly string[]): StatsPageKey[] {
  const roleSet = new Set(roles)
  if (FULL_ACCESS_ROLES.some((role) => roleSet.has(role))) {
    return [...ALL_PAGES]
  }

  const pages: StatsPageKey[] = []
  const accountant = roleSet.has("OPERATOR_ACCOUNTANT")
  const gateOps = roleSet.has("OPERATOR_STAFF")

  if (accountant) {
    pages.push("revenue", "exceptions")
  }
  if (!accountant || gateOps) {
    pages.push("overview", "routes")
    if (!pages.includes("exceptions")) {
      pages.push("exceptions")
    }
  }

  if (pages.length === 0) {
    return ["overview", "routes", "revenue", "exceptions"]
  }
  return pages.filter((page, index) => pages.indexOf(page) === index)
}

export function statsPageLabelKey(page: StatsPageKey): string {
  switch (page) {
    case "overview":
      return "dashboard.stats.tab.overview"
    case "routes":
      return "dashboard.stats.tab.routesStops"
    case "revenue":
      return "dashboard.stats.tab.revenue"
    case "exceptions":
      return "dashboard.stats.tab.exceptions"
  }
}