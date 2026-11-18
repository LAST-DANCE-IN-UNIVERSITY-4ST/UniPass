import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { App } from "antd"
import { beforeEach, describe, expect, it } from "vitest"
import { NotificationPreferenceForm } from "../../../src/features/notifications/components/NotificationPreferenceForm"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

function renderForm() {
  return render(
    <App>
      <I18nProvider initialLocale="vi">
        <NotificationPreferenceForm />
      </I18nProvider>
    </App>,
  )
}

describe("NotificationPreferenceForm", () => {
  beforeEach(() => {
    setCsrfCookie()
  })

  it("T40 quiet hours are shown only while the email switch is on: turning email off hides them (UNI-81 Q10, Q31 (4))", async () => {
    // Given
    installFakeApi({
      "GET /api/v1/notifications/preferences": ok([{ channel: "EMAIL", enabled: true, quietHoursStart: null, quietHoursEnd: null }]),
    })
    renderForm()
    const emailSwitch = await screen.findByRole("switch", { name: "Nhận thông báo qua email" })
    expect(screen.getByText("Đặt giờ yên tĩnh cho email")).toBeTruthy()

    // When
    fireEvent.click(emailSwitch)

    // Then
    await waitFor(() => expect(screen.queryByText("Đặt giờ yên tĩnh cho email")).toBeNull())
    fireEvent.click(emailSwitch)
    await waitFor(() => expect(screen.getByText("Đặt giờ yên tĩnh cho email")).toBeTruthy())
  })

  it("T40 saving with email off sends no quiet hours, even when the passenger had saved some (the block is hidden, so the server is not left with hidden times)", async () => {
    // Given
    const calls = installFakeApi({
      "GET /api/v1/notifications/preferences": ok([{ channel: "EMAIL", enabled: true, quietHoursStart: "22:00:00", quietHoursEnd: "06:00:00" }]),
      "PATCH /api/v1/notifications/preferences/EMAIL": ok({ channel: "EMAIL", enabled: false, quietHoursStart: null, quietHoursEnd: null }),
    })
    renderForm()
    fireEvent.click(await screen.findByRole("switch", { name: "Nhận thông báo qua email" }))

    // When
    fireEvent.click(screen.getByRole("button", { name: "Lưu cài đặt" }))

    // Then
    await waitFor(() => expect(calls.some((call) => call.method === "PATCH")).toBe(true))
    expect(calls.find((call) => call.method === "PATCH")?.body).toEqual({ enabled: false, quietHoursStart: null, quietHoursEnd: null })
  })

  it("T21 the saved email setting and quiet hours come back from the server, and saving keeps them (UNI-81 Q10, Q16 (c))", async () => {
    // Given
    const calls = installFakeApi({
      "GET /api/v1/notifications/preferences": ok([{ channel: "EMAIL", enabled: true, quietHoursStart: "22:00:00", quietHoursEnd: "06:00:00" }]),
      "PATCH /api/v1/notifications/preferences/EMAIL": ok({ channel: "EMAIL", enabled: true, quietHoursStart: "22:00:00", quietHoursEnd: "06:00:00" }),
    })
    renderForm()
    const emailSwitch = await screen.findByRole("switch", { name: "Nhận thông báo qua email" })
    expect(emailSwitch.getAttribute("aria-checked")).toBe("true")
    expect(screen.getAllByRole("textbox").map((input) => (input as HTMLInputElement).value)).toEqual(["22:00", "06:00"])

    // When
    fireEvent.click(screen.getByRole("button", { name: "Lưu cài đặt" }))

    // Then
    await waitFor(() => expect(calls.some((call) => call.method === "PATCH")).toBe(true))
    expect(calls.find((call) => call.method === "PATCH")?.body).toEqual({ enabled: true, quietHoursStart: "22:00:00", quietHoursEnd: "06:00:00" })
  })

  it("T21 quiet hours ticked but not chosen block the save button (the server wants both times or neither)", async () => {
    // Given
    installFakeApi({
      "GET /api/v1/notifications/preferences": ok([{ channel: "EMAIL", enabled: true, quietHoursStart: null, quietHoursEnd: null }]),
    })
    renderForm()
    await screen.findByRole("switch", { name: "Nhận thông báo qua email" })

    // When
    fireEvent.click(screen.getByLabelText("Đặt giờ yên tĩnh cho email"))

    // Then
    const save = screen.getByRole("button", { name: "Lưu cài đặt" }) as HTMLButtonElement
    expect(save.disabled).toBe(true)
  })
})
