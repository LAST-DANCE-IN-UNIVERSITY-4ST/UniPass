import { describe, expect, it } from "vitest"
import {
  getNavItemsForUserType,
  getNavItemsForUser,
  canAccessRoute,
  isAllowedRoute,
  STAFF_NAV_ITEMS,
  PASSENGER_NAV_ITEMS,
} from "../../../src/components/layout/navConfig"

describe("navConfig unit tests", () => {
  it("U1 getNavItemsForUserType returns all 10 STAFF entries with correct routes (two share /fraud-alerts: hidden FRAUD:VIEW and the OPERATOR_STAFF review, UNI-97 Q19)", () => {
    const items = getNavItemsForUserType("STAFF")
    expect(items).toHaveLength(10)
    expect(items.map((i) => i.href)).toEqual([
      "/dashboard",
      "/settlement",
      "/statements",
      "/approvals",
      "/staff",
      "/ai-models",
      "/gate",
      "/fraud-alerts",
      "/fraud-alerts",
      "/entitlements/review",
    ])
  })

  it("U2 registers the passenger routes with trip history at /trips", () => {
    const items = getNavItemsForUserType("PASSENGER")
    expect(items.map((i) => i.href)).toEqual([
      "/home", "/journey", "/tickets", "/wallet", "/trips", "/profile", "/verify-identity",
    ])
    expect(items.find((i) => i.href === "/trips")?.fallbackLabel).toBe("Lịch sử chuyến đi")
  })

  it("U8 every passenger menu item has its own icon (UNI-80 Q14)", () => {
    const icons = PASSENGER_NAV_ITEMS.map((i) => i.icon)
    expect(new Set(icons).size).toBe(icons.length)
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

  describe("Role-based navigation and route filtering (Người lập kỳ, duyệt bước 1, nhà vận hành, duyệt bước 2)", () => {
    it("U5 CLEARING_OPERATOR (Người lập kỳ) sees only dashboard, settlement, statements", () => {
      const user = {
        userType: "STAFF" as const,
        roles: ["CLEARING_OPERATOR"],
        permissions: ["SETTLEMENT:RUN", "SETTLEMENT:READ"],
      }
      const items = getNavItemsForUser(user)
      expect(items.map((i) => i.href)).toEqual(["/dashboard", "/settlement", "/statements"])

      expect(canAccessRoute("/dashboard", user)).toBe(true)
      expect(canAccessRoute("/settlement", user)).toBe(true)
      expect(canAccessRoute("/settlement/some-run-id", user)).toBe(true)
      expect(canAccessRoute("/statements", user)).toBe(true)
      expect(canAccessRoute("/approvals", user)).toBe(false)
      expect(canAccessRoute("/approvals/some-run-id", user)).toBe(false)
      expect(canAccessRoute("/staff", user)).toBe(false)
      expect(canAccessRoute("/gate", user)).toBe(false)
      expect(canAccessRoute("/fraud-alerts", user)).toBe(false)
    })

    it("U6 CLEARING_APPROVER can open statements directly from approvals (UNI-99-ui §1D)", () => {
      const user = {
        userType: "STAFF" as const,
        roles: ["CLEARING_APPROVER"],
        permissions: ["SETTLEMENT:READ", "SETTLEMENT:APPROVE", "FRAUD:VIEW"],
      }
      const items = getNavItemsForUser(user)
      expect(items.map((i) => i.href)).toEqual(["/dashboard", "/approvals"])

      expect(canAccessRoute("/dashboard", user)).toBe(true)
      expect(canAccessRoute("/statements", user)).toBe(true)
      expect(canAccessRoute("/approvals", user)).toBe(true)
      expect(canAccessRoute("/fraud-alerts", user)).toBe(false)
      expect(canAccessRoute("/settlement", user)).toBe(false)
      expect(canAccessRoute("/settlement/some-run-id", user)).toBe(false)
      expect(canAccessRoute("/staff", user)).toBe(false)
      expect(canAccessRoute("/gate", user)).toBe(false)
    })

    it("U7 REGULATOR_APPROVER can open statements directly from approvals (UNI-99-ui §1D)", () => {
      const user = {
        userType: "STAFF" as const,
        roles: ["REGULATOR_APPROVER"],
        permissions: ["SETTLEMENT:READ", "SETTLEMENT:APPROVE", "FRAUD:VIEW"],
      }
      const items = getNavItemsForUser(user)
      expect(items.map((i) => i.href)).toEqual(["/dashboard", "/approvals"])

      expect(canAccessRoute("/dashboard", user)).toBe(true)
      expect(canAccessRoute("/statements", user)).toBe(true)
      expect(canAccessRoute("/approvals", user)).toBe(true)
      expect(canAccessRoute("/fraud-alerts", user)).toBe(false)
      expect(canAccessRoute("/settlement", user)).toBe(false)
      expect(canAccessRoute("/staff", user)).toBe(false)
    })

    it("U8 OPERATOR_ACCOUNTANT (Kế toán nhà vận hành) sees only dashboard, statements", () => {
      const user = {
        userType: "STAFF" as const,
        roles: ["OPERATOR_ACCOUNTANT"],
        permissions: ["SETTLEMENT:READ", "STATEMENT:CONFIRM"],
      }
      const items = getNavItemsForUser(user)
      expect(items.map((i) => i.href)).toEqual(["/dashboard", "/statements"])

      expect(canAccessRoute("/dashboard", user)).toBe(true)
      expect(canAccessRoute("/statements", user)).toBe(true)
      expect(canAccessRoute("/settlement", user)).toBe(false)
      expect(canAccessRoute("/approvals", user)).toBe(false)
      expect(canAccessRoute("/staff", user)).toBe(false)
      expect(canAccessRoute("/gate", user)).toBe(false)
    })

    it("U9 OPERATOR_STAFF (Nhân viên quầy/ga nhà vận hành) sees dashboard, gate and the fraud alerts to review (UNI-97 Q19)", () => {
      const user = {
        userType: "STAFF" as const,
        roles: ["OPERATOR_STAFF"],
        permissions: ["GATE:TAP", "TICKET:SELL_COUNTER", "AI:FRAUD_REVIEW"],
      }
      const items = getNavItemsForUser(user)
      expect(items.map((i) => i.href)).toEqual(["/dashboard", "/gate", "/fraud-alerts"])
      expect(canAccessRoute("/fraud-alerts", user)).toBe(true)

      expect(canAccessRoute("/dashboard", user)).toBe(true)
      expect(canAccessRoute("/gate", user)).toBe(true)
      expect(canAccessRoute("/settlement", user)).toBe(false)
      expect(canAccessRoute("/statements", user)).toBe(false)
      expect(canAccessRoute("/approvals", user)).toBe(false)
      expect(canAccessRoute("/staff", user)).toBe(false)
    })

    it("U10 SYS_ADMIN keeps direct staff access while ORG_ADMIN keeps the staff menu item", () => {
      const user = {
        userType: "STAFF" as const,
        roles: ["SYS_ADMIN"],
        permissions: ["STAFF:READ", "STAFF:CREATE", "AI:READ", "AI:MANAGE", "RIDE:READ"],
      }
      const items = getNavItemsForUser(user)
      expect(items.map((i) => i.href)).toEqual(["/dashboard", "/ai-models"])
      expect(canAccessRoute("/ai-models", user)).toBe(true)

      const orgAdmin = { userType: "STAFF" as const, roles: ["ORG_ADMIN"], permissions: ["STAFF:READ", "STAFF:CREATE"] }
      expect(getNavItemsForUser(orgAdmin).map((i) => i.href)).toEqual(["/dashboard", "/staff"])
      expect(canAccessRoute("/staff", orgAdmin)).toBe(true)
      expect(canAccessRoute("/ai-models", orgAdmin)).toBe(false)

      expect(canAccessRoute("/dashboard", user)).toBe(true)
      expect(canAccessRoute("/staff", user)).toBe(true)
      expect(canAccessRoute("/settlement", user)).toBe(false)
      expect(canAccessRoute("/statements", user)).toBe(false)
      expect(canAccessRoute("/approvals", user)).toBe(false)
    })
  })
})

describe("AI accounts (UNI-97 Q39 a)", () => {
  it("U20 AI_TRAINER sees only the AI model screen: no overview, no card pages", () => {
    const user = { userType: "STAFF" as const, roles: ["AI_TRAINER"], permissions: ["AI:READ", "AI:MODEL_TRAIN"] }
    expect(getNavItemsForUser(user).map((i) => i.href)).toEqual(["/ai-models"])
    expect(canAccessRoute("/dashboard", user)).toBe(false)
    expect(canAccessRoute("/ai-models/guard/3", user)).toBe(true)
  })

  it("U21 AI_APPROVER sees only the AI model screen", () => {
    const user = { userType: "STAFF" as const, roles: ["AI_APPROVER"], permissions: ["AI:READ", "AI:MODEL_PROMOTE"] }
    expect(getNavItemsForUser(user).map((i) => i.href)).toEqual(["/ai-models"])
  })

  it("U22 a staff account without AI:FRAUD_REVIEW cannot open the fraud alert review page", () => {
    const user = { userType: "STAFF" as const, roles: ["CLEARING_OPERATOR"], permissions: ["SETTLEMENT:RUN"] }
    expect(canAccessRoute("/fraud-alerts", user)).toBe(false)
  })
})
