import { describe, expect, it } from "vitest"
import { entitlementSubmittedAt, sortEntitlementHistory } from "../../src/features/profile/lib/entitlementHistoryDates"
import type { EntitlementApplicationDto } from "../../src/types/entitlement"

const base = (over: Partial<EntitlementApplicationDto>): EntitlementApplicationDto => ({
  passengerEntitlementId: "1",
  passengerId: "p",
  entitlementCode: "PRIORITY_STUDENT",
  entitlementClass: "PRIORITY",
  approvalStatus: "PENDING",
  validFrom: "2026-01-01",
  sourceChannel: "APP",
  ...over,
})

describe("entitlementHistoryDates", () => {
  it("uses earliest evidence upload as submit time", () => {
    expect(
      entitlementSubmittedAt(
        base({
          evidenceFiles: [
            { evidenceId: 1, documentType: "STUDENT_CARD", sha256: "a", uploadedAt: "2026-03-01T10:00:00Z" },
            { evidenceId: 2, documentType: "FACE_PHOTO", sha256: "b", uploadedAt: "2026-02-01T10:00:00Z" },
          ],
        }),
      ),
    ).toBe("2026-02-01T10:00:00Z")
  })

  it("sorts newest submit first", () => {
    const sorted = sortEntitlementHistory([
      base({ passengerEntitlementId: "old", evidenceFiles: [{ evidenceId: 1, documentType: "X", sha256: "x", uploadedAt: "2026-01-01T00:00:00Z" }] }),
      base({ passengerEntitlementId: "new", evidenceFiles: [{ evidenceId: 2, documentType: "X", sha256: "y", uploadedAt: "2026-06-01T00:00:00Z" }] }),
    ])
    expect(sorted.map((r) => r.passengerEntitlementId)).toEqual(["new", "old"])
  })
})