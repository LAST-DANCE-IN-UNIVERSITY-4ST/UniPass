import { fireEvent, render, screen, waitFor, within } from "@testing-library/react"
import { beforeEach, describe, expect, it } from "vitest"
import { NotificationBell } from "../../../src/features/notifications/components/NotificationBell"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import { useNotificationStore } from "../../../src/stores/notificationStore"
import type { NotificationDto } from "../../../src/types/notification"
import { aUser, installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const UNREAD: NotificationDto = {
  notificationId: 1,
  channel: "IN_APP",
  title: "Nạp ví thành công: +100.000đ",
  body: "Ví của bạn vừa được nạp 100.000đ qua ZaloPay lúc 14:05 11/11/2026. Số dư hiện tại: 250.000đ.",
  payload: '{"code":"WALLET_TOPUP"}',
  status: "SENT",
  createdAt: new Date().toISOString(),
  readAt: null,
}
const READ: NotificationDto = {
  notificationId: 2,
  channel: "IN_APP",
  title: "Hồ sơ định danh đã được duyệt",
  body: "Hồ sơ định danh (CCCD ****1234) của bạn đã được duyệt.",
  payload: '{"code":"IDENTITY_REVIEWED"}',
  status: "READ",
  createdAt: new Date(Date.now() - 3_600_000).toISOString(),
  readAt: new Date().toISOString(),
}

function page(items: NotificationDto[]) {
  return { page: 0, size: 10, totalElements: items.length, totalPages: 1, items }
}

describe("NotificationBell", () => {
  beforeEach(() => {
    useNotificationStore.getState().reset()
    setCsrfCookie()
    useAuthStore.getState().signedIn(aUser())
  })

  it("T19 shows the unread count on the bell and the newest notifications in the drop-down, an unread one marked (UNI-81 Q16 (a))", async () => {
    // Given
    installFakeApi({
      "GET /api/v1/notifications/unread-count": ok({ unread: 1 }),
      "GET /api/v1/notifications?page=0&size=10": ok(page([UNREAD, READ])),
    })

    // When
    render(
      <I18nProvider initialLocale="vi">
        <NotificationBell />
      </I18nProvider>,
    )
    const bell = await screen.findByRole("button", { name: "Thông báo, 1 chưa đọc" })
    fireEvent.click(bell)

    // Then
    expect(await screen.findByText("Nạp ví thành công: +100.000đ")).toBeTruthy()
    expect(screen.getByText("Hồ sơ định danh đã được duyệt")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Đánh dấu tất cả đã đọc" })).toBeTruthy()
  })

  it("T22 opening an unread notification shows its full text, time and status in a dialog and marks it read, so the count drops (UNI-81 Q21)", async () => {
    // Given
    const calls = installFakeApi({
      "GET /api/v1/notifications/unread-count": [ok({ unread: 1 }), ok({ unread: 0 })],
      "GET /api/v1/notifications?page=0&size=10": [ok(page([UNREAD, READ])), ok(page([{ ...UNREAD, status: "READ", readAt: new Date().toISOString() }, READ]))],
      "POST /api/v1/notifications/1/read": ok({ ...UNREAD, status: "READ" }),
    })
    render(
      <I18nProvider initialLocale="vi">
        <NotificationBell />
      </I18nProvider>,
    )
    fireEvent.click(await screen.findByRole("button", { name: "Thông báo, 1 chưa đọc" }))

    // When
    fireEvent.click(await screen.findByRole("button", { name: "Xem chi tiết: Nạp ví thành công: +100.000đ" }))

    // Then
    const dialog = await screen.findByRole("dialog")
    expect(within(dialog).getByText(UNREAD.body)).toBeTruthy()
    expect(within(dialog).getByText("Nhận lúc")).toBeTruthy()
    expect(within(dialog).getByText("Loại thông báo")).toBeTruthy()
    expect(within(dialog).getAllByText("Ví").length).toBeGreaterThan(0)
    await waitFor(() => expect(calls.some((call) => call.method === "POST" && call.url === "/api/v1/notifications/1/read")).toBe(true))
    await waitFor(() => expect(screen.getByRole("button", { name: "Thông báo" })).toBeTruthy())
    fireEvent.click(within(dialog).getByRole("button", { name: "Đóng" }))
  })

  it("T22 opening an already read notification shows the dialog but does not send a second read", async () => {
    // Given
    const calls = installFakeApi({
      "GET /api/v1/notifications/unread-count": ok({ unread: 1 }),
      "GET /api/v1/notifications?page=0&size=10": ok(page([UNREAD, READ])),
    })
    render(
      <I18nProvider initialLocale="vi">
        <NotificationBell />
      </I18nProvider>,
    )
    fireEvent.click(await screen.findByRole("button", { name: "Thông báo, 1 chưa đọc" }))

    // When
    fireEvent.click(await screen.findByRole("button", { name: "Xem chi tiết: Hồ sơ định danh đã được duyệt" }))

    // Then
    const dialog = await screen.findByRole("dialog")
    expect(within(dialog).getByText(READ.body)).toBeTruthy()
    expect(within(dialog).getByText("Nhận lúc")).toBeTruthy()
    expect(within(dialog).queryByText("Đọc lúc")).toBeNull()
    expect(within(dialog).queryByText("Đã đọc")).toBeNull()
    expect(calls.some((call) => call.method === "POST")).toBe(false)
  })
})
