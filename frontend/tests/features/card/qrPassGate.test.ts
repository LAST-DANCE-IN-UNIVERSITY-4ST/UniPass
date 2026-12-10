import { describe, expect, it } from "vitest"
import { qrPassKind, qrPassUnlocked } from "../../../src/features/card/lib/qrPassGate"

/**
 * UNI-97 TEST.md T-QR4: the virtual card opens with no balance check (SPECS §4.15 Q97, direction A).
 * The 8,000 VND minimum is checked at the metro gate, not when the QR opens.
 */
const none = { balanceVnd: 0, hasPass: false, passIsPriority: false, freeApproved: false, priorityApproved: false }

describe("qrPassKind", () => {
  it("T-QR4a a rider with a 0 VND balance, no ticket and no entitlement still opens the QR as a standard rider", () => {
    const kind = qrPassKind(none)
    expect(kind).toBe("standard")
    expect(qrPassUnlocked(kind)).toBe(true)
  })

  it("T-QR4b an unknown balance (null) does not lock the QR either", () => {
    expect(qrPassUnlocked(qrPassKind({ ...none, balanceVnd: null }))).toBe(true)
  })

  it("T-QR4c a rider with an approved priority entitlement and no ticket opens the QR as priority", () => {
    const kind = qrPassKind({ ...none, priorityApproved: true })
    expect(kind).toBe("priority")
    expect(qrPassUnlocked(kind)).toBe(true)
  })

  it("T-QR4d a FREE entitlement wins over a ticket and a priority entitlement", () => {
    expect(qrPassKind({ ...none, freeApproved: true, hasPass: true, priorityApproved: true })).toBe("free")
  })

  it("T-QR4e a priority ticket gives the priority kind", () => {
    expect(qrPassKind({ ...none, hasPass: true, passIsPriority: true })).toBe("priority")
  })
})
