import { afterEach, describe, expect, it } from "vitest"
import { landingFor } from "../../../src/features/auth/lib/destination"
import { loginHrefFor, nextFromLocation, safeNextPath } from "../../../src/features/auth/lib/nextPath"

// UNI-98 TEST.md T15–T18, U8, U9: after login the person returns to the page the link wanted (SPECS Q5 B).

function setAddress(path: string): void {
  window.history.pushState({}, "", path)
}

afterEach(() => {
  setAddress("/")
})

describe("safeNextPath (U8, T17)", () => {
  it.each([
    ["U8 an in-site path is kept", "/settlement/S?tab=1", "/settlement/S?tab=1"],
    ["U8 the approvals list is kept", "/approvals", "/approvals"],
  ])("%s", (_name, raw, expected) => {
    expect(safeNextPath(raw)).toBe(expected)
  })

  it.each([
    ["T17 U8 another site by scheme", "https://evil.example"],
    ["T17 U8 another site by two slashes", "//evil.example"],
    ["T17 U8 a backslash", "/\\evil"],
    ["T17 U8 a javascript address", "javascript:alert(1)"],
    ["T17 U8 the login page itself", "/login"],
    ["T17 U8 the login page with a query", "/login?next=%2Fa"],
    ["T17 U8 the register page", "/register"],
    ["T17 U8 a page under register", "/register/verify"],
    ["T17 U8 empty", ""],
    ["T17 U8 no slash", "settlement/S"],
    ["T17 U8 a control character", "/a\nb"],
    ["T17 U8 too long", "/" + "a".repeat(2001)],
  ])("%s is refused", (_name, raw) => {
    expect(safeNextPath(raw)).toBeNull()
  })

  it("U8 null and undefined are refused", () => {
    expect(safeNextPath(null)).toBeNull()
    expect(safeNextPath(undefined)).toBeNull()
  })
})

describe("loginHrefFor (T15, U9)", () => {
  it("T15 U9 an address opened without a session goes to /login with the address kept", () => {
    expect(loginHrefFor("/settlement/S", "")).toBe("/login?next=%2Fsettlement%2FS")
    expect(loginHrefFor("/approvals/S", "?tab=2")).toBe("/login?next=%2Fapprovals%2FS%3Ftab%3D2")
  })

  it("U9 the login page is not remembered, so there is no loop /login?next=/login", () => {
    expect(loginHrefFor("/login", "")).toBe("/login")
    expect(loginHrefFor("/register", "?x=1")).toBe("/login")
  })
})

describe("landingFor (T16, T17, T18)", () => {
  const staff = { userType: "STAFF", mustChangePassword: false } as const
  const passenger = { userType: "PASSENGER", mustChangePassword: false } as const

  it("T16 a safe next in the address is where the person lands after login, staff and passenger alike", () => {
    setAddress("/login?next=%2Fsettlement%2FS")

    expect(nextFromLocation()).toBe("/settlement/S")
    expect(landingFor(staff)).toBe("/settlement/S")
    expect(landingFor(passenger)).toBe("/settlement/S")
  })

  it("T17 an unsafe next is ignored: staff land on /dashboard, passengers on /home", () => {
    setAddress("/login?next=" + encodeURIComponent("//evil.example"))

    expect(landingFor(staff)).toBe("/dashboard")
    expect(landingFor(passenger)).toBe("/home")
  })

  it("T17 no next at all gives the usual landing page", () => {
    setAddress("/login")

    expect(landingFor(staff)).toBe("/dashboard")
  })

  it.each([
    ["OPERATOR_STAFF", "/dashboard", "/gate"],
    ["OPERATOR_MANAGER", "/gate", "/dashboard"],
  ])("directs %s to a permitted page after login", (role, blocked, home) => {
    const user = { ...staff, roles: [role] }
    setAddress("/login")
    expect(landingFor(user)).toBe(home)
    setAddress("/login?next=" + encodeURIComponent(blocked + "?tab=1"))
    expect(landingFor(user)).toBe(home)
    setAddress("/login?next=" + encodeURIComponent("/fraud-alerts?status=OPEN"))
    expect(landingFor(user)).toBe("/fraud-alerts?status=OPEN")
  })

  it("T18 a user who must change the password goes there first, whatever next says", () => {
    setAddress("/login?next=%2Fsettlement%2FS")

    expect(landingFor({ userType: "STAFF", mustChangePassword: true })).toBe("/change-password")
  })
})
