import { describe, expect, it } from "vitest"
import { notificationHref } from "../../../src/features/notifications/lib/notificationLink"
import type { NotificationDto } from "../../../src/types/notification"

function refundNotice(payload: string): NotificationDto {
  return {
    notificationId: 9,
    channel: "IN_APP",
    title: "Hoàn tiền chênh lệch vé tháng: +30.000đ",
    body: "UniPass đã hoàn 30.000đ vào ví.",
    payload,
    status: "SENT",
    createdAt: new Date().toISOString(),
    readAt: null,
  }
}

describe("notificationHref for the refund notification", () => {
  it("TR-14 opens the refund bill named by refundReceiptId", () => {
    const href = notificationHref(refundNotice('{"code":"TICKET_CONCESSION_REFUND","refundReceiptId":"7b1d0c2e-1111-4a8f-9c35-0f2d6a4e9a10"}'))

    expect(href).toBe("/receipts/7b1d0c2e-1111-4a8f-9c35-0f2d6a4e9a10")
  })

  it("TR-14 falls back to My tickets when the payload has no bill id", () => {
    expect(notificationHref(refundNotice('{"code":"TICKET_CONCESSION_REFUND"}'))).toBe("/tickets")
  })
})
