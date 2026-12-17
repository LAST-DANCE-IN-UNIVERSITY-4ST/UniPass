import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it } from "vitest"
import { NotificationInbox } from "../../../src/features/notifications/components/NotificationInbox"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import { useNotificationStore } from "../../../src/stores/notificationStore"
import type { NotificationDto } from "../../../src/types/notification"
import { aUser, installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

function notice(id: number, title: string, status: NotificationDto["status"], hoursAgo: number): NotificationDto {
  return {
    notificationId: id,
    channel: "IN_APP",
    title,
    body: `Nội dung của ${title}`,
    payload: '{"code":"WALLET_TOPUP"}',
    status,
    createdAt: new Date(Date.now() - hoursAgo * 3_600_000).toISOString(),
    readAt: status === "READ" ? new Date().toISOString() : null,
  }
}

function page(items: NotificationDto[]) {
  return { page: 0, size: 10, totalElements: items.length, totalPages: 1, items }
}

describe("NotificationInbox", () => {
  beforeEach(() => {
    useNotificationStore.getState().reset()
    setCsrfCookie()
  })

  it("T20 lists the notifications grouped by day, shows the unread summary, and has the settings link for a passenger (UNI-81 Q16 (b))", async () => {
    // Given
    useAuthStore.getState().signedIn(aUser({ userType: "PASSENGER" }))
    useNotificationStore.setState({ unread: 1 })
    installFakeApi({
      "GET /api/v1/notifications?page=0&size=10": ok(page([notice(1, "Nạp ví hôm nay", "SENT", 0), notice(2, "Mua vé hôm qua", "READ", 30), notice(3, "Duyệt hồ sơ cũ", "READ", 24 * 6)])),
    })

    // When
    render(
      <I18nProvider initialLocale="vi">
        <NotificationInbox />
      </I18nProvider>,
    )

    // Then
    expect(await screen.findByText("Nạp ví hôm nay")).toBeTruthy()
    expect(screen.getByText("Hôm nay")).toBeTruthy()
    expect(screen.getByText("Hôm qua")).toBeTruthy()
    expect(screen.getByText("Trước đó")).toBeTruthy()
    expect(screen.getByText("1 thông báo chưa đọc")).toBeTruthy()
    expect(screen.getByRole("button", { name: /Cài đặt thông báo/ })).toBeTruthy()
  })

  it("T20 a staff account has no settings link, and with nothing to read the page says so (UNI-81 Q16 (c))", async () => {
    // Given
    useAuthStore.getState().signedIn(aUser({ userType: "STAFF", roles: ["CLEARING_OPERATOR"] }))
    installFakeApi({ "GET /api/v1/notifications?page=0&size=10": ok(page([])) })

    // When
    render(
      <I18nProvider initialLocale="vi">
        <NotificationInbox />
      </I18nProvider>,
    )

    // Then
    expect(await screen.findByText("Chưa có thông báo nào")).toBeTruthy()
    expect(screen.getByText("Bạn đã đọc hết thông báo")).toBeTruthy()
    expect(screen.queryByRole("button", { name: /Cài đặt thông báo/ })).toBeNull()
  })

  it("T20 choosing 'Chưa đọc' asks the server for the unread ones only", async () => {
    // Given
    useAuthStore.getState().signedIn(aUser())
    useNotificationStore.setState({ unread: 2 })
    const calls = installFakeApi({
      "GET /api/v1/notifications?page=0&size=10": ok(page([notice(1, "Một", "SENT", 0), notice(2, "Hai", "READ", 1)])),
      "GET /api/v1/notifications?page=0&size=10&unreadOnly=true": ok(page([notice(1, "Một", "SENT", 0)])),
    })
    render(
      <I18nProvider initialLocale="vi">
        <NotificationInbox />
      </I18nProvider>,
    )
    await screen.findByText("Một")

    // When
    fireEvent.click(screen.getByText("Chưa đọc (2)"))

    // Then
    await waitFor(() => expect(calls.some((call) => call.url.endsWith("unreadOnly=true"))).toBe(true))
    await waitFor(() => expect(screen.queryByText("Hai")).toBeNull())
  })

  it("T22 clicking a notification opens the detail dialog with its full text (UNI-81 Q21)", async () => {
    // Given
    useAuthStore.getState().signedIn(aUser())
    installFakeApi({
      "GET /api/v1/notifications?page=0&size=10": ok(page([notice(2, "Hai", "READ", 1)])),
    })
    render(
      <I18nProvider initialLocale="vi">
        <NotificationInbox />
      </I18nProvider>,
    )
    fireEvent.click(await screen.findByRole("button", { name: "Xem chi tiết: Hai" }))

    // When
    const dialog = await screen.findByRole("dialog")

    // Then
    expect(dialog.textContent).toContain("Nội dung của Hai")
    expect(dialog.textContent).not.toContain("Đã đọc")
    expect(dialog.textContent).not.toContain("Chưa đọc")
  })
})
