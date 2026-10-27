import { describe, expect, it } from "vitest"
import { checkPasswordPolicy } from "../../../src/features/auth/lib/passwordPolicy"

describe("checkPasswordPolicy", () => {
  it("U1 accepts the seed password Password@123", () => {
    // UNI-13 Q77: "Password@123" meets UP-IAM-28
    expect(checkPasswordPolicy("Password@123")).toEqual([])
  })

  it.each([
    { id: "7 characters", password: "Pass@12", failed: ["minLength"] },
    { id: "8 characters", password: "Pass@123", failed: [] },
  ])("U2 lower bound: $id", ({ password, failed }) => {
    // UP-IAM-28: 8–64 characters
    expect(checkPasswordPolicy(password)).toEqual(failed)
  })

  it.each([
    { id: "64 characters", password: `Aa1@${"x".repeat(60)}`, failed: [] },
    { id: "65 characters", password: `Aa1@${"x".repeat(61)}`, failed: ["maxLength"] },
  ])("U3 upper bound: $id", ({ password, failed }) => {
    // UP-IAM-28: 8–64 characters
    expect(checkPasswordPolicy(password)).toEqual(failed)
  })

  it.each([
    { id: "no upper-case", password: "password@123", failed: ["upper"] },
    { id: "no lower-case", password: "PASSWORD@123", failed: ["lower"] },
    { id: "no digit", password: "Password@abc", failed: ["digit"] },
    { id: "no special", password: "Password1234", failed: ["special"] },
  ])("U4 reports the missing kind: $id", ({ password, failed }) => {
    // UP-IAM-28: upper, lower, digit and special character
    expect(checkPasswordPolicy(password)).toEqual(failed)
  })

  it("U5 more than 72 UTF-8 bytes is refused although it has 34 characters", () => {
    // UNI-13 Q75: at most 72 UTF-8 bytes; "ệ" takes 3 bytes, so 4 + 30 × 3 = 94 bytes
    expect(checkPasswordPolicy(`Aa1@${"ệ".repeat(30)}`)).toEqual(["maxBytes"])
  })
})
