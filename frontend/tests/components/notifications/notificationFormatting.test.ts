import { describe, expect, it } from "vitest"
import { canAccessRoute } from "../../../src/components/layout/navConfig"
import { formatRelativeTime, groupByDay } from "../../../src/features/notifications/lib/formatNotificationTime"
import { notificationCode, notificationMeta, toneColors } from "../../../src/features/notifications/lib/notificationMeta"
import type { NotificationDto } from "../../../src/types/notification"

// 12 November 2026, 10:00 in Vietnam (03:00 UTC)
const NOW = Date.parse("2026-11-12T03:00:00Z")

function at(createdAt: string, payload: string | null = '{"code":"WALLET_TOPUP"}'): NotificationDto {
  return { notificationId: 1, channel: "IN_APP", title: "t", body: "b", payload, status: "SENT", createdAt, readAt: null }
}

describe("notification formatting", () => {
  it("T41 splits a newest-first list into Today, Yesterday and Earlier by the Vietnam calendar day, not the browser's (UNI-81 Q32)", () => {
    // Given: 09:00 and 03:00 on 12/11 (Vietnam) are today, 23:00 on 11/11 is yesterday, 9 November is earlier
    const items = [
      at("2026-11-12T02:00:00Z"),
      at("2026-11-11T20:00:00Z"),
      at("2026-11-11T16:00:00Z"),
      at("2026-11-09T05:00:00Z"),
    ]

    // When
    const groups = groupByDay(items, NOW)

    // Then
    expect(groups.map((group) => [group.bucket, group.items.length])).toEqual([
      ["today", 2],
      ["yesterday", 1],
      ["earlier", 1],
    ])
  })

  it("T41 writes a relative time in the viewer's language and the full date after a week", () => {
    expect(formatRelativeTime("2026-11-12T02:55:00Z", "vi", NOW)).toBe("5 phút trước")
    expect(formatRelativeTime("2026-11-12T00:00:00Z", "vi", NOW)).toBe("3 giờ trước")
    expect(formatRelativeTime("2026-11-09T03:00:00Z", "vi", NOW)).toBe("3 ngày trước")
    expect(formatRelativeTime("2026-11-12T02:55:00Z", "en", NOW)).toBe("5 minutes ago")
    expect(formatRelativeTime("2026-11-02T03:00:00Z", "vi", NOW)).toContain("02/11/2026")
  })

  it("T41 reads the event code of a notification from its payload and gives each code its own icon colour (UNI-81 Q32)", () => {
    expect(notificationCode(at("2026-11-12T02:00:00Z", '{"code":"SETTLEMENT_REJECTED","settlementRunId":"x"}'))).toBe("SETTLEMENT_REJECTED")
    expect(notificationMeta(at("2026-11-12T02:00:00Z", '{"code":"SETTLEMENT_REJECTED"}')).tone).toBe("danger")
    expect(notificationMeta(at("2026-11-12T02:00:00Z", '{"code":"WALLET_TOPUP"}')).tone).toBe("success")
    expect(notificationMeta(at("2026-11-12T02:00:00Z", '{"code":"SETTLEMENT_PENDING_APPROVAL"}')).tone).toBe("warning")
    expect(toneColors("danger")).toEqual({ fg: "var(--color-danger)", bg: "var(--color-danger-soft)" })
  })

  it("T41 an unreadable or empty payload, or a code this screen does not know, still gets a generic look and no error", () => {
    expect(notificationCode(at("2026-11-12T02:00:00Z", "not json"))).toBeNull()
    expect(notificationCode(at("2026-11-12T02:00:00Z", null))).toBeNull()
    expect(notificationMeta(at("2026-11-12T02:00:00Z", "not json")).categoryFallback).toBe("Thông báo")
    expect(notificationMeta(at("2026-11-12T02:00:00Z", '{"code":"SOMETHING_NEW"}')).categoryFallback).toBe("Thông báo")
  })

  it("T21 the inbox is open to every account and the settings page to passengers only: a staff account typing /notifications/settings is refused (UNI-81 Q16 (c))", () => {
    expect(canAccessRoute("/notifications", { userType: "PASSENGER" })).toBe(true)
    expect(canAccessRoute("/notifications", { userType: "STAFF", roles: ["CLEARING_OPERATOR"], permissions: [] })).toBe(true)
    expect(canAccessRoute("/notifications/settings", { userType: "PASSENGER" })).toBe(true)
    expect(canAccessRoute("/notifications/settings", { userType: "STAFF", roles: ["CLEARING_OPERATOR"], permissions: [] })).toBe(false)
  })
})
