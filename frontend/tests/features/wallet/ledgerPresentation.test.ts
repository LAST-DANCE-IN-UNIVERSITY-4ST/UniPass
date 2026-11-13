import { describe, expect, it } from "vitest"
import { groupByDay, ledgerDisplayAmount, ledgerStatus } from "../../../src/features/wallet/lib/ledgerPresentation"
import type { LedgerEntryDto } from "../../../src/types/wallet"

function entry(partial: Partial<LedgerEntryDto>): LedgerEntryDto {
  return {
    ledgerEntryId: 1,
    businessDate: "2026-11-13",
    postedAt: "2026-11-13T00:00:00+07:00",
    entryType: "TOPUP",
    direction: "CR",
    amountVnd: 100_000,
    balanceAfterVnd: 100_000,
    cardKind: "LINE",
    summaryCode: null,
    routeName: null,
    boardingStopName: null,
    alightingStopName: null,
    heldVnd: null,
    releasedVnd: null,
    paidVnd: null,
    ...partial,
  }
}

// "Now" is 13 November 2026, 09:00 in Vietnam.
const NOW = new Date("2026-11-13T09:00:00+07:00")

describe("groupByDay (UNI-89 U12, SPECS 4.9 S1)", () => {
  it("U12 groups by the Vietnam day: 00:30 on the 13th is today, 23:30 on the 12th is yesterday", () => {
    const groups = groupByDay(
      [
        entry({ ledgerEntryId: 3, postedAt: "2026-11-13T00:30:00+07:00" }),
        entry({ ledgerEntryId: 2, postedAt: "2026-11-12T23:30:00+07:00" }),
        entry({ ledgerEntryId: 1, postedAt: "2026-11-10T10:00:00+07:00" }),
      ],
      NOW,
    )
    expect(groups.map((group) => group.kind)).toEqual(["today", "yesterday", "date"])
    expect(groups.map((group) => group.day)).toEqual(["2026-11-13", "2026-11-12", "2026-11-10"])
  })

  it("two lines of one day sit in one group, in the order the server sent", () => {
    const groups = groupByDay(
      [entry({ ledgerEntryId: 2, postedAt: "2026-11-13T08:00:00+07:00" }), entry({ ledgerEntryId: 1, postedAt: "2026-11-13T07:00:00+07:00" })],
      NOW,
    )
    expect(groups).toHaveLength(1)
    expect(groups[0].items.map((item) => item.ledgerEntryId)).toEqual([2, 1])
  })
})

describe("ledgerDisplayAmount and ledgerStatus (UNI-89 U13, U14, SPECS 4.9 S2)", () => {
  it("U13 a credit is shown with + and a debit with the minus sign", () => {
    expect(ledgerDisplayAmount(entry({ direction: "CR", amountVnd: 100_000 }))).toMatchObject({ sign: "+", amountVnd: 100_000, tone: "in" })
    expect(ledgerDisplayAmount(entry({ entryType: "TICKET_PURCHASE", direction: "DR", amountVnd: 300_000 }))).toMatchObject({
      sign: "−",
      amountVnd: 300_000,
      tone: "out",
    })
  })

  it("U13 a trip shows what was paid, or what is held while nothing is paid yet", () => {
    const settled = entry({ cardKind: "TRIP", direction: "DR", heldVnd: 9_750, releasedVnd: 4_050, paidVnd: 5_700 })
    expect(ledgerDisplayAmount(settled)).toMatchObject({ sign: "−", amountVnd: 5_700, tone: "out" })
    const open = entry({ cardKind: "TRIP", direction: "DR", heldVnd: 9_750, paidVnd: null })
    expect(ledgerDisplayAmount(open)).toMatchObject({ sign: "−", amountVnd: 9_750, tone: "hold" })
  })

  it("U14 maps the story code to holding, settled or success", () => {
    expect(ledgerStatus(entry({ summaryCode: "HOLD_OPEN" }))).toBe("holding")
    expect(ledgerStatus(entry({ summaryCode: "HOLD_KEPT" }))).toBe("settled")
    expect(ledgerStatus(entry({ summaryCode: "TRIP" }))).toBe("success")
    expect(ledgerStatus(entry({ summaryCode: null }))).toBe("success")
  })
})
