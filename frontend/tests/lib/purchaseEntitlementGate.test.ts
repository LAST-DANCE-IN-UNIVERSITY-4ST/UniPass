import { describe, expect, it } from "vitest"
import {
  purchaseEntitlementGate,
  resolvePurchaseStepAfterBenefit,
  activeFreeRow,
} from "../../src/features/tickets/lib/purchaseEntitlementGate"
import type { EntitlementApplicationDto } from "../../src/types/entitlement"

const base = (over: Partial<EntitlementApplicationDto>): EntitlementApplicationDto => ({
  passengerEntitlementId: "e-1",
  passengerId: "p-1",
  entitlementCode: "PRIORITY_STUDENT",
  entitlementClass: "PRIORITY",
  approvalStatus: "PENDING",
  validFrom: "2026-01-01",
  sourceChannel: "APP",
  evidenceFiles: [],
  ...over,
})

describe("purchaseEntitlementGate", () => {
  it("active FREE holder needs no ticket (action free), not even a 0 VND one", () => {
    const free = base({ approvalStatus: "APPROVED", entitlementClass: "FREE", entitlementCode: "FREE_ELDERLY" })
    expect(purchaseEntitlementGate([free]).action).toBe("free")
    expect(resolvePurchaseStepAfterBenefit([free]).next).toBe("free")
  })

  it("skips to confirm when APPROVED is active", () => {
    expect(purchaseEntitlementGate([base({ approvalStatus: "APPROVED" })]).action).toBe("confirm")
  })

  it("goes to face when PENDING without FACE_PHOTO", () => {
    const gate = purchaseEntitlementGate([base({ approvalStatus: "PENDING", evidenceFiles: [] })])
    expect(gate.action).toBe("face")
    if (gate.action === "face") expect(gate.passengerEntitlementId).toBe("e-1")
  })

  it("skips benefit when PENDING with face already uploaded", () => {
    expect(
      purchaseEntitlementGate([
        base({
          evidenceFiles: [{ evidenceId: 1, documentType: "FACE_PHOTO", sha256: "x", uploadedAt: "2026-01-01" }],
        }),
      ]).action,
    ).toBe("confirm")
  })

  it("shows benefit when no applications", () => {
    expect(purchaseEntitlementGate([]).action).toBe("benefit")
  })

  it("resolvePurchaseStepAfterBenefit routes to face when PENDING lacks face", () => {
    const next = resolvePurchaseStepAfterBenefit([base({ approvalStatus: "PENDING", evidenceFiles: [] })])
    expect(next.next).toBe("face")
  })
})
describe("activeFreeRow", () => {
  const now = new Date("2026-06-01").getTime()
  const free = base({ approvalStatus: "APPROVED", entitlementClass: "FREE", validTo: "2026-12-31" })

  it("returns the FREE row in force", () => {
    expect(activeFreeRow([free], now)?.passengerEntitlementId).toBe("e-1")
  })

  it("ignores an expired FREE row, so the ticket picker comes back", () => {
    expect(activeFreeRow([{ ...free, validTo: "2026-01-01" }], now)).toBeNull()
    expect(purchaseEntitlementGate([{ ...free, validTo: "2026-01-01" }], now).action).not.toBe("free")
  })

  it("ignores PRIORITY and PENDING rows", () => {
    expect(activeFreeRow([base({ approvalStatus: "APPROVED" })], now)).toBeNull()
    expect(activeFreeRow([{ ...free, approvalStatus: "PENDING" }], now)).toBeNull()
  })
})
