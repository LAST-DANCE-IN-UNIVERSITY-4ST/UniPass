import { beforeEach, describe, expect, it } from "vitest"
import { useNotificationStore } from "../../../src/stores/notificationStore"
import type { NotificationDto } from "../../../src/types/notification"
import { installFakeApi, networkError, ok, setCsrfCookie } from "../../support/fakeApi"

function notice(id: number, status: NotificationDto["status"]): NotificationDto {
  return {
    notificationId: id,
    channel: "IN_APP",
    title: `Thông báo ${id}`,
    body: `Nội dung ${id}`,
    payload: '{"code":"WALLET_TOPUP"}',
    status,
    createdAt: "2026-11-11T07:05:00Z",
    readAt: status === "READ" ? "2026-11-11T08:00:00Z" : null,
  }
}

function page(items: NotificationDto[]) {
  return { page: 0, size: 10, totalElements: items.length, totalPages: 1, items }
}

describe("notificationStore", () => {
  beforeEach(() => {
    useNotificationStore.getState().reset()
  })

  it("T19 refresh loads the unread count and the 10 newest in-app notifications for the bell (UNI-81 Q16 (a))", async () => {
    // Given
    const calls = installFakeApi({
      "GET /api/v1/notifications/unread-count": ok({ unread: 2 }),
      "GET /api/v1/notifications?page=0&size=10": ok(page([notice(2, "SENT"), notice(1, "SENT")])),
    })

    // When
    await useNotificationStore.getState().refresh()

    // Then
    const state = useNotificationStore.getState()
    expect(state.unread).toBe(2)
    expect(state.latest.map((item) => item.notificationId)).toEqual([2, 1])
    expect(state.failed).toBe(false)
    expect(calls.map((call) => `${call.method} ${call.url}`).sort()).toEqual([
      "GET /api/v1/notifications/unread-count",
      "GET /api/v1/notifications?page=0&size=10",
    ])
  })

  it("T19 marking one notification read sends POST /read and then asks the server again, so the count drops by one", async () => {
    // Given
    setCsrfCookie()
    const calls = installFakeApi({
      "GET /api/v1/notifications/unread-count": [ok({ unread: 2 }), ok({ unread: 1 })],
      "GET /api/v1/notifications?page=0&size=10": [ok(page([notice(2, "SENT"), notice(1, "SENT")])), ok(page([notice(2, "SENT"), notice(1, "READ")]))],
      "POST /api/v1/notifications/1/read": ok(notice(1, "READ")),
    })
    await useNotificationStore.getState().refresh()

    // When
    await useNotificationStore.getState().markRead(1)

    // Then
    expect(useNotificationStore.getState().unread).toBe(1)
    expect(useNotificationStore.getState().latest.find((item) => item.notificationId === 1)?.status).toBe("READ")
    expect(calls.some((call) => call.method === "POST" && call.url === "/api/v1/notifications/1/read")).toBe(true)
  })

  it("T19 marking all read sends POST /read-all and the count falls to 0", async () => {
    // Given
    setCsrfCookie()
    installFakeApi({
      "GET /api/v1/notifications/unread-count": [ok({ unread: 3 }), ok({ unread: 0 })],
      "GET /api/v1/notifications?page=0&size=10": [ok(page([notice(3, "SENT")])), ok(page([notice(3, "READ")]))],
      "POST /api/v1/notifications/read-all": ok(3),
    })
    await useNotificationStore.getState().refresh()

    // When
    await useNotificationStore.getState().markAllRead()

    // Then
    expect(useNotificationStore.getState().unread).toBe(0)
  })

  it("T23 a server that cannot be reached keeps what the bell already shows and marks the state failed (UNI-81 Q13 (2), Q14)", async () => {
    // Given
    installFakeApi({
      "GET /api/v1/notifications/unread-count": [ok({ unread: 2 }), networkError],
      "GET /api/v1/notifications?page=0&size=10": [ok(page([notice(2, "SENT")])), networkError],
    })
    await useNotificationStore.getState().refresh()

    // When
    await useNotificationStore.getState().refresh()

    // Then
    const state = useNotificationStore.getState()
    expect(state.failed).toBe(true)
    expect(state.unread).toBe(2)
    expect(state.latest).toHaveLength(1)
  })
})
