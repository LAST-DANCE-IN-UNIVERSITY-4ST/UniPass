import type { RouteDto } from "../../../types/network"

/** Staff org types from `tblOrganization.OrganizationType` (V17 seed). */
export const ORG_TYPE_BUS = "BUS_OPERATOR"
export const ORG_TYPE_METRO = "METRO_OPERATOR"

const BUS_AND_BRT_KINDS = new Set(["BUS_CITY", "BUS_BRT"])

export type StaffOrgHint = {
  organizationType?: string | null
  organizationCode?: string | null
  email?: string | null
}

/**
 * Resolve bus vs metro gate catalog from auth fields (type preferred, then code, then email).
 */
export function resolveGateNetwork(hint: StaffOrgHint | null | undefined): "BUS" | "METRO" | null {
  const type = hint?.organizationType?.trim().toUpperCase()
  if (type === ORG_TYPE_METRO) return "METRO"
  if (type === ORG_TYPE_BUS) return "BUS"

  const code = hint?.organizationCode?.trim().toUpperCase()
  if (code === "METRO") return "METRO"
  if (code === "TRANSERCO") return "BUS"

  const email = hint?.email?.trim().toLowerCase() ?? ""
  if (email.startsWith("metro.")) return "METRO"
  if (email.startsWith("transerco.")) return "BUS"

  return null
}

/**
 * Gate route catalog: metro staff → metro lines; bus staff → city bus + BRT only (not tourist).
 */
export function routesForStaffOrg(
  allRoutes: RouteDto[],
  organizationTypeOrHint: string | null | undefined | StaffOrgHint,
): RouteDto[] {
  const hint: StaffOrgHint =
    typeof organizationTypeOrHint === "string" || organizationTypeOrHint == null
      ? { organizationType: organizationTypeOrHint }
      : organizationTypeOrHint

  // A closed or suspended line has no gate (the two settlement-only lines are CLOSED).
  const routes = allRoutes.filter((r) => r.status === "ACTIVE")
  const network = resolveGateNetwork(hint)
  if (network === "METRO") {
    return routes.filter((r) => r.modeId === 2 || r.routeKind === "METRO_LINE")
  }
  if (network === "BUS") {
    return routes.filter((r) => BUS_AND_BRT_KINDS.has(r.routeKind))
  }
  return []
}
