import { describe, expect, it } from "vitest"
import {
  getNavItemsForUserType,
  isAllowedRoute,
  STAFF_NAV_ITEMS,
  PASSENGER_NAV_ITEMS,
} from "../../../src/components/layout/navConfig"

describe("navConfig unit tests", () => {
  it("U1 getNavItemsForUserType returns 8 items for STAFF with correct routes", () => {
    // UNI-50 Q2 a / U7 — /network before /gate
    const items = getNavItemsForUserType("STAFF")
    expect(items).toHaveLength(8)
    expect(items.map((i) => i.href)).toEqual([
      "/dashboard",
      "/settlement",
      "/statements",
      "/approvals",
      "/staff",
      "/network",
      "/gate",
      "/fraud-alerts",
    ])
  })

  it("T9 isAllowedRoute denies /network for PASSENGER", () => {
    // UNI-50 T9 / Q3 a
    expect(isAllowedRoute("/network", "PASSENGER")).toBe(false)
  })

  it("T10 isAllowedRoute allows /network for STAFF", () => {
    // UNI-50 T10 / Q3 a
    expect(isAllowedRoute("/network", "STAFF")).toBe(true)
  })

  it("U2 getNavItemsForUserType returns 5 items for PASSENGER with correct routes", () => {
    const items = getNavItemsForUserType("PASSENGER")
    expect(items).toHaveLength(5)
    expect(items.map((i) => i.href)).toEqual([
      "/tickets",
      "/card",
      "/wallet",
      "/history",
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
