import { describe, expect, it } from "vitest"
import { demoStaffEmails, demoStaffGroups } from "../../../src/features/auth/lib/demoStaffEmails"

describe("demoStaffEmails", () => {
  it("U7 an empty domain gives no email, so the box is hidden", () => {
    // Q17
    expect(demoStaffEmails("")).toEqual([])
  })

  it("U7 groups demo accounts by organization and excludes organization admins", () => {
    const groups = demoStaffGroups(" unipass.local ")
    expect(groups.map(({ org, accounts }) => [org, accounts.length])).toEqual([
      ["FMC", 7], ["Sở GTVT", 1], ["Sở Tài chính", 2], ["Transerco", 3], ["Metro Hà Nội", 3],
    ])
    const emails = groups.flatMap(({ accounts }) => accounts.map(({ email }) => email))
    expect(new Set(emails).size).toBe(16)
    expect(emails).toContain("fmc.sys-admin@unipass.local")
    expect(emails).toContain("fmc.auditor@unipass.local")
    expect(emails).toContain("stc.finance-viewer@unipass.local")
    for (const org of ["fmc", "sgtvt", "stc", "transerco", "metro"]) {
      expect(emails).not.toContain(`${org}.org-admin@unipass.local`)
    }
    for (const org of ["transerco", "metro"]) {
      for (const role of ["accountant", "staff", "manager"]) {
        expect(emails).toContain(`${org}.operator-${role}@unipass.local`)
      }
    }
  })
})
