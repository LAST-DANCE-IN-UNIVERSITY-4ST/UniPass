import { describe, expect, it } from "vitest"
import { notificationHref } from "../../../src/features/notifications/lib/notificationLink"
import type { NotificationDto } from "../../../src/types/notification"

// UNI-98 TEST.md T19, T20: the page each notification code opens. The table is the one of SPECS section 5 (Q4 A, Q11); the server's
// NotificationDeepLinkTest checks the same table, so the mail button and the bell open the same page.

const RUN = "11111111-2222-3333-4444-555555555555"
const STATEMENT = "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"

function notification(code: string, ids: Record<string, string> = {}): NotificationDto {
  return {
    notificationId: 1,
    channel: "IN_APP",
    title: "t",
    body: "b",
    payload: JSON.stringify({ code, ...ids }),
    status: "SENT",
    createdAt: "2026-11-25T00:00:00Z",
    readAt: null,
  }
}

describe("notificationHref (T19, T20)", () => {
  it.each([
    ["SETTLEMENT_PENDING_APPROVAL", { settlementRunId: RUN }, `/approvals/${RUN}`],
    ["SETTLEMENT_PENDING_APPROVAL", {}, "/approvals"],
    ["SETTLEMENT_SUBMITTED", { settlementRunId: RUN }, `/settlement/${RUN}`],
    ["SETTLEMENT_STEP_APPROVED", { settlementRunId: RUN }, `/settlement/${RUN}`],
    ["SETTLEMENT_APPROVED", { settlementRunId: RUN }, `/settlement/${RUN}`],
    ["SETTLEMENT_REJECTED", { settlementRunId: RUN }, `/settlement/${RUN}`],
    ["SETTLEMENT_REJECTED", {}, "/settlement"],
    ["SETTLEMENT_STATEMENT_READY", { settlementRunId: RUN, operatorStatementId: STATEMENT }, `/statements/${STATEMENT}`],
    ["SETTLEMENT_STATEMENT_READY", { settlementRunId: RUN }, "/statements"],
    ["SETTLEMENT_STATEMENT_CONFIRMED", { operatorStatementId: STATEMENT }, `/statements/${STATEMENT}`],
    ["SETTLEMENT_STATEMENT_DISPUTED", { operatorStatementId: STATEMENT }, `/statements/${STATEMENT}`],
    ["WALLET_TOPUP", {}, "/wallet"],
    ["WALLET_TOPUP_FAILED", {}, "/wallet"],
    ["TAP_DENIED_INSUFFICIENT_BALANCE", {}, "/wallet?tab=topup"],
    ["TICKET_PURCHASED", {}, "/tickets"],
    ["TICKET_ACTIVATED", {}, "/tickets"],
    ["TICKET_CANCELLED", {}, "/tickets"],
    ["RIDE_CHARGED", {}, "/trips"],
    ["IDENTITY_REVIEWED", {}, "/profile"],
    ["IDENTITY_RECEIVED", {}, "/profile"],
    ["ENTITLEMENT_REVIEWED", {}, "/profile"],
    ["ENTITLEMENT_RECEIVED", {}, "/profile"],
    ["IDENTITY_SUBMITTED", {}, "/entitlements/review"],
    ["ENTITLEMENT_SUBMITTED", {}, "/entitlements/review"],
  ])("T19 T20 %s %j opens %s", (code, ids, expected) => {
    expect(notificationHref(notification(code, ids))).toBe(expected)
  })

  it("a short balance opens the top-up form with 10,000 filled", () => {
    const item = notification("TAP_DENIED_INSUFFICIENT_BALANCE")
    item.payload = JSON.stringify({ code: "TAP_DENIED_INSUFFICIENT_BALANCE", topUpVnd: 10000 })
    expect(notificationHref(item)).toBe("/wallet?tab=topup&amount=10000")
  })

  it("T19 a payload with no readable code has no page", () => {
    expect(notificationHref({ ...notification("X"), payload: "not json" })).toBeNull()
    expect(notificationHref({ ...notification("X"), payload: null })).toBeNull()
  })
})
