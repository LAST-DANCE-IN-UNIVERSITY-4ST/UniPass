import { describe, expect, it } from "vitest"
import {
  getNavItemsForUserType,
  isAllowedRoute,
  STAFF_NAV_ITEMS,
  PASSENGER_NAV_ITEMS,
} from "../../../src/components/layout/navConfig"

describe("navConfig unit tests", () => {
  it("U1 getNavItemsForUserType returns 7 items for STAFF with correct routes", () => {
    const items = getNavItemsForUserType("STAFF")
    expect(items).toHaveLength(7)
    expect(items.map((i) => i.href)).toEqual([
      "/dashboard",
      "/settlement",
      "/statements",
      "/approvals",
      "/staff",
      "/gate",
      "/fraud-alerts",
    ])
  })

  it("U2 getNavItemsForUserType returns 6 items for PASSENGER with correct routes", () => {
    const items = getNavItemsForUserType("PASSENGER")
    expect(items).toHaveLength(6)
    expect(items.map((i) => i.href)).toEqual([
      "/tickets",
      "/card",
      "/wallet",
      "/history",
      "/recommendations",
      "/profile",
    ])
  })

  it("U3 isAllowedRoute returns false when PASSENGER accesses staff routes", () => {
    for (const item of STAFF_NAV_ITEMS) {
      expect(isAllowedRoute(item.href, "PASSENGER")).toBe(false)
    }
    // Allowed passenger routes
    for (const item of PASSENGER_NAV_ITEMS) {
      expect(isAllowedRoute(item.href, "PASSENGER")).toBe(true)
    }
  })

  it("U4 isAllowedRoute returns false when STAFF accesses passenger-exclusive routes", () => {
    const passengerExclusive = PASSENGER_NAV_ITEMS.filter((i) => i.href !== "/profile")
    for (const item of passengerExclusive) {
      expect(isAllowedRoute(item.href, "STAFF")).toBe(false)
    }
    // Allowed staff routes and shared profile
    for (const item of STAFF_NAV_ITEMS) {
      expect(isAllowedRoute(item.href, "STAFF")).toBe(true)
    }
    expect(isAllowedRoute("/profile", "STAFF")).toBe(true)
  })
})
