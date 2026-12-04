import { describe, expect, it } from "vitest"
import { hasExpiredConcession, pickExpressConcession } from "../../src/features/tickets/lib/purchaseExpressConcession"
import type { EntitlementApplicationDto } from "../../src/types/entitlement"

const base = (over: Partial<EntitlementApplicationDto>): EntitlementApplicationDto => ({
  passengerEntitlementId: "e-1",
  passengerId: "p-1",
  entitlementCode: "PRIORITY_STUDENT",
  entitlementClass: "PRIORITY",
  approvalStatus: "APPROVED",
  validFrom: "2026-01-01",
  validTo: "2027-01-01",
  sourceChannel: "APP",
  evidenceFiles: [{ evidenceId: 1, documentType: "FACE_PHOTO", sha256: "x", uploadedAt: "2026-01-01" }],
  ...over,
})

describe("purchaseExpressConcession", () => {
  const now = new Date("2026-06-01").getTime()

  it("express when approved, active, with face", () => {
    expect(pickExpressConcession([base({})], now)?.passengerEntitlementId).toBe("e-1")
  })

  it("no express without face", () => {
    expect(pickExpressConcession([base({ evidenceFiles: [] })], now)).toBeNull()
  })

  it("expired when validTo passed", () => {
    expect(pickExpressConcession([base({ validTo: "2026-01-01" })], now)).toBeNull()
    expect(hasExpiredConcession([base({ validTo: "2026-01-01" })], now)).toBe(true)
  })

  it("FREE holder gets no express purchase and is not flagged expired", () => {
    const free = base({ entitlementCode: "FREE_ELDERLY", entitlementClass: "FREE" })
    expect(pickExpressConcession([free], now)).toBeNull()
    expect(hasExpiredConcession([free], now)).toBe(false)
  })
})
