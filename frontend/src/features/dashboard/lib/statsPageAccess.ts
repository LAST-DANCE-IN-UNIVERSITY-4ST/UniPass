/** Staff statistics pages (operations metrics only — no fare amounts on this screen). */
export type StatsPageKey = "overview" | "routes" | "exceptions"

const ALL_PAGES: readonly StatsPageKey[] = ["overview", "routes", "exceptions"]

const RIDE_READ_ROLES: readonly string[] = [
  "SYS_ADMIN",
  "OPERATOR_MANAGER",
  "OPERATOR_ACCOUNTANT",
  "CLEARING_OPERATOR",
  "CLEARING_APPROVER",
  "REGULATOR_APPROVER",
  "FINANCE_APPROVER",
  "FINANCE_VIEWER",
  "SUPPORT_AGENT",
  "AUDITOR",
]

/** Use the API's RIDE:READ grant when present. Only role-only callers need the role mapping. */
export function visibleStatsPages(roles: readonly string[], permissions?: readonly string[]): readonly StatsPageKey[] {
  const allowed = permissions?.includes("RIDE:READ") ?? roles.some((role) => RIDE_READ_ROLES.includes(role))
  return allowed ? ALL_PAGES : []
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
