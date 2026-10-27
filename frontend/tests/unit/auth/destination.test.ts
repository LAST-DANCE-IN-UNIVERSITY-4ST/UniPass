import { describe, expect, it } from "vitest"
import { destinationFor } from "../../../src/features/auth/lib/destination"

describe("destinationFor", () => {
  it.each([
    { id: "staff", user: { userType: "STAFF", mustChangePassword: false }, path: "/dashboard" },
    { id: "passenger", user: { userType: "PASSENGER", mustChangePassword: false }, path: "/tickets" },
    { id: "staff who must change the password", user: { userType: "STAFF", mustChangePassword: true }, path: "/change-password" },
    { id: "passenger who must change the password", user: { userType: "PASSENGER", mustChangePassword: true }, path: "/change-password" },
  ] as const)("U6 $id lands on $path", ({ user, path }) => {
    // SPECS §1.4 mục 16; Q12 (d), Q19
    expect(destinationFor(user)).toBe(path)
  })
})
