import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { LoginForm } from "../../../src/features/auth/components/LoginForm"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser, fail, installFakeApi, ok, setCsrfCookie, typeOtp } from "../../support/fakeApi"

const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }))
vi.mock("next/navigation", () => ({ useRouter: () => router, usePathname: () => "/login" }))

function fillLogin(email: string, password: string): void {
  fireEvent.change(screen.getByLabelText("Email"), { target: { value: email } })
  fireEvent.change(screen.getByLabelText("Mật khẩu"), { target: { value: password } })
  fireEvent.click(screen.getByRole("button", { name: "Đăng nhập" }))
}

describe("LoginForm", () => {
  it("T7 a passenger login starts the session and lands on /home (UNI-80 Q2)", async () => {
    // Given
    setCsrfCookie()
    installFakeApi({ "POST /api/v1/auth/login": ok({ otpRequired: false, user: aUser({ userType: "PASSENGER" }) }) })
    render(<LoginForm />)

    // When
    fillLogin("passenger@unipass.local", "Password@123")

    // Then — SPECS §1.2 mục 7, §1.4 mục 16 (Q12 (d))
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(useAuthStore.getState().status).toBe("authenticated")
  })

  it("T8 a staff login opens the OTP modal and the right code lands on /dashboard", async () => {
    // Given
    setCsrfCookie()
    const calls = installFakeApi({
      "POST /api/v1/auth/login": ok({ otpRequired: true }),
      "POST /api/v1/auth/login/verify-otp": ok(aUser({ userType: "STAFF", email: "fmc.sys-admin@unipass.local" })),
    })
    render(<LoginForm />)
    fillLogin("fmc.sys-admin@unipass.local", "Password@123")
    await screen.findByText("Nhập mã đăng nhập")

    // When
    typeOtp(document.body, "123456")
    fireEvent.click(screen.getByRole("button", { name: "Xác nhận và đăng nhập" }))

    // Then — SPECS §1.3 mục 11, §1.4 mục 16
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/dashboard"))
    expect(calls.find((call) => call.url.endsWith("/login/verify-otp"))?.body).toEqual({
      email: "fmc.sys-admin@unipass.local",
      code: "123456",
    })
  })

  it("T9 a 401 shows the server message and stays on the form", async () => {
    // Given
    setCsrfCookie()
    installFakeApi({ "POST /api/v1/auth/login": fail(401, "Email hoặc mật khẩu không chính xác") })
    render(<LoginForm />)

    // When
    fillLogin("passenger@unipass.local", "Wrong@1234")

    // Then — SPECS §1.2 mục 8, §1.1 mục 2 (Q14 (a))
    expect(await screen.findByText("Email hoặc mật khẩu không chính xác")).toBeTruthy()
    expect(router.replace).not.toHaveBeenCalled()
  })

  it("T11 a user who must change the password lands on /change-password", async () => {
    // Given
    setCsrfCookie()
    installFakeApi({ "POST /api/v1/auth/login": ok({ otpRequired: false, user: aUser({ mustChangePassword: true }) }) })
    render(<LoginForm />)

    // When
    fillLogin("passenger@unipass.local", "Password@123")

    // Then — SPECS §1.4 mục 16 (Q19)
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/change-password"))
  })

  it("T5 an ended session shows the Q15 (4) notice on the login page", () => {
    // Given
    useAuthStore.setState({ status: "anonymous", user: null, notice: "SESSION_ENDED" })

    // When
    render(<LoginForm />)

    // Then — SPECS §1.4 mục 18; Q15 (4)
    expect(
      screen.getByText(
        "Phiên đăng nhập đã hết hạn hoặc tài khoản đã đăng nhập ở nơi khác. Vui lòng đăng nhập lại.",
      ),
    ).toBeTruthy()
  })

  it("T21a an empty NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN hides the seeded-account box", () => {
    // Given
    vi.stubEnv("NEXT_PUBLIC_DEMO_STAFF_EMAIL_DOMAIN", "")

    // When
    render(<LoginForm />)

    // Then — SPECS §1.2 mục 10 (Q17)
    expect(screen.queryByText("Tài khoản thử nghiệm")).toBeNull()
    expect(screen.queryAllByTitle(/@/)).toHaveLength(0)
  })

  it("T21b the demo box fills the selected operator manager's email", () => {
    vi.stubEnv("NEXT_PUBLIC_DEMO_STAFF_PASSWORD", "")
    render(<LoginForm />)

    fireEvent.click(screen.getByText("Tài khoản thử nghiệm"))
    for (const org of ["transerco", "metro"]) {
      const email = `${org}.operator-manager@unipass.local`
      const button = screen.getByTitle(email)
      expect(button.textContent).toBe("Quản lý vận hành")
      fireEvent.click(button)
      expect(screen.getByLabelText<HTMLInputElement>("Email").value).toBe(email)
    }
    expect(screen.getByLabelText<HTMLInputElement>("Mật khẩu").value).toBe("")
  })

  it("submits a selected manager with the configured demo password and still requires OTP", async () => {
    setCsrfCookie()
    vi.stubEnv("NEXT_PUBLIC_DEMO_STAFF_PASSWORD", "demo-only")
    const calls = installFakeApi({ "POST /api/v1/auth/login": ok({ otpRequired: true }) })
    render(<LoginForm />)

    fireEvent.click(screen.getByText("Tài khoản thử nghiệm"))
    const email = "metro.operator-manager@unipass.local"
    fireEvent.click(screen.getByTitle(email))
    expect(await screen.findByText("Nhập mã đăng nhập")).toBeTruthy()
    expect(calls.map((call) => call.body)).toEqual([{ email, password: "demo-only" }])
    expect(router.replace).not.toHaveBeenCalled()
  })

  it("lists the wallet demos separately from passengers needing registration", async () => {
    setCsrfCookie()
    vi.stubEnv("NEXT_PUBLIC_DEMO_STAFF_PASSWORD", "demo-only")
    const calls = installFakeApi({ "POST /api/v1/auth/login": ok({ otpRequired: false, user: aUser() }) })
    render(<LoginForm />)
    fireEvent.click(screen.getByText("Tài khoản thử nghiệm"))
    const passengers = screen.getByRole("group", { name: "Hành khách" })
    for (const name of ["pax01", "pax02", "pax03"]) {
      expect(passengers.contains(screen.getByTitle(`${name}@unipass.local`))).toBe(true)
    }
    expect(passengers.contains(screen.getByTitle("passenger.student@unipass.local"))).toBe(false)
    fireEvent.click(screen.getByTitle("pax02@unipass.local"))
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(calls[0].body).toEqual({ email: "pax02@unipass.local", password: "demo-only" })
  })

  it("T26 on the English page a known server error is shown in English", async () => {
    // Given
    setCsrfCookie()
    installFakeApi({ "POST /api/v1/auth/login": fail(400, "Đã vượt số lần gửi mã OTP, vui lòng thử lại sau") })
    render(
      <I18nProvider initialLocale="en">
        <LoginForm />
      </I18nProvider>,
    )

    // When
    fireEvent.change(screen.getByLabelText("Email"), { target: { value: "fmc.sys-admin@unipass.local" } })
    fireEvent.change(screen.getByLabelText("Password"), { target: { value: "Password@123" } })
    fireEvent.click(screen.getByRole("button", { name: "Log in" }))

    // Then — SPECS §1.1 mục 2 (Q23); en.json auth.errors.server.OTP_SEND_LIMIT_EXCEEDED
    expect(await screen.findByText("Too many codes were sent, please try again later")).toBeTruthy()
    expect(screen.queryByText("Đã vượt số lần gửi mã OTP, vui lòng thử lại sau")).toBeNull()
  })

  it("T27 OTP_RESEND_TOO_SOON on login asks /login/resend-otp and opens the code step instead of an error", async () => {
    // Given
    setCsrfCookie()
    const calls = installFakeApi({
      "POST /api/v1/auth/login": fail(400, "Vui lòng chờ trước khi yêu cầu mã OTP mới"),
      "POST /api/v1/auth/login/resend-otp": ok(),
    })
    render(<LoginForm />)

    // When
    fillLogin("fmc.sys-admin@unipass.local", "Password@123")

    // Then — SPECS §1.3 mục 12a (Q24 as changed 27/10/2026)
    expect(await screen.findByText("Nhập mã đăng nhập")).toBeTruthy()
    expect(calls.find((call) => call.url.endsWith("/login/resend-otp"))?.body).toEqual({ email: "fmc.sys-admin@unipass.local" })
    expect(screen.getByText("Mã 6 chữ số đã được gửi tới hộp thư fmc.sys-admin@unipass.local.")).toBeTruthy()
    expect(screen.queryByText("Vui lòng chờ trước khi yêu cầu mã OTP mới")).toBeNull()
  })

  it("T22 with English chosen the form labels come from en.json", () => {
    // Given / When
    render(
      <I18nProvider initialLocale="en">
        <LoginForm />
      </I18nProvider>,
    )

    // Then — SPECS §1.9 mục 31; en.json auth.login.submit, auth.login.passwordLabel
    expect(screen.getByRole("button", { name: "Log in" })).toBeTruthy()
    expect(screen.getByLabelText("Password")).toBeTruthy()
  })
})
