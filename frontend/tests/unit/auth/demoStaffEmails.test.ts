import { describe, expect, it } from "vitest"
import { demoStaffEmails } from "../../../src/features/auth/lib/demoStaffEmails"

describe("demoStaffEmails", () => {
  it("U7 an empty domain gives no email, so the box is hidden", () => {
    // Q17
    expect(demoStaffEmails("")).toEqual([])
  })

  it("U7 unipass.local gives the 16 seeded accounts in StaffSeeder order", () => {
    // When
    const emails = demoStaffEmails("unipass.local")

    // Then — Q17; StaffSeeder.java dòng 44 (first) and 59 (last); UNI-13 Q78 domain
    expect(emails).toHaveLength(16)
    expect(emails[0]).toBe("fmc.sys-admin@unipass.local")
    expect(emails[15]).toBe("metro.operator-staff@unipass.local")
  })
})
