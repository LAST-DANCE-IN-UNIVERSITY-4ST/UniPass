import { describe, expect, it } from "vitest"
import {
  ORG_TYPE_BUS,
  ORG_TYPE_METRO,
  routesForStaffOrg,
} from "../../../src/features/gate/lib/routesForStaffOrg"
import type { RouteDto } from "../../../src/types/network"

const routes: RouteDto[] = [
  {
    routeId: 1,
    routeCode: "BUS_01",
    routeName: "Bus",
    modeId: 1,
    routeKind: "BUS_CITY",
    isSubsidized: true,
    status: "ACTIVE",
  },
  {
    routeId: 2,
    routeCode: "BRT_01",
    routeName: "BRT",
    modeId: 1,
    routeKind: "BUS_BRT",
    isSubsidized: true,
    status: "ACTIVE",
  },
  {
    routeId: 3,
    routeCode: "BUS_TOUR_01",
    routeName: "Tourist",
    modeId: 1,
    routeKind: "BUS_TOURIST",
    isSubsidized: false,
    status: "ACTIVE",
  },
  {
    routeId: 4,
    routeCode: "METRO_2A",
    routeName: "Metro",
    modeId: 2,
    routeKind: "METRO_LINE",
    isSubsidized: false,
    status: "ACTIVE",
  },
]

describe("routesForStaffOrg", () => {
  it("bus staff sees city bus and BRT only", () => {
    const codes = routesForStaffOrg(routes, ORG_TYPE_BUS).map((r) => r.routeCode)
    expect(codes).toEqual(["BUS_01", "BRT_01"])
  })

  it("metro staff sees metro lines only", () => {
    const codes = routesForStaffOrg(routes, ORG_TYPE_METRO).map((r) => r.routeCode)
    expect(codes).toEqual(["METRO_2A"])
  })

  it("unknown org sees no routes", () => {
    expect(routesForStaffOrg(routes, "CLEARING_CENTER")).toEqual([])
    expect(routesForStaffOrg(routes, undefined)).toEqual([])
  })

  it("falls back to organizationCode when type missing", () => {
    expect(routesForStaffOrg(routes, { organizationCode: "TRANSERCO" }).map((r) => r.routeCode)).toEqual([
      "BUS_01",
      "BRT_01",
    ])
    expect(routesForStaffOrg(routes, { organizationCode: "METRO" }).map((r) => r.routeCode)).toEqual([
      "METRO_2A",
    ])
  })

  it("falls back to seed staff email when type and code missing", () => {
    expect(
      routesForStaffOrg(routes, { email: "transerco.operator-staff@unipass.local" }).map((r) => r.routeCode),
    ).toEqual(["BUS_01", "BRT_01"])
    expect(
      routesForStaffOrg(routes, { email: "metro.operator-staff@unipass.local" }).map((r) => r.routeCode),
    ).toEqual(["METRO_2A"])
  })
})
