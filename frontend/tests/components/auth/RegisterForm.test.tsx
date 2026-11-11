import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { RegisterForm } from "../../../src/features/auth/components/RegisterForm"
import { aUser, fail, installFakeApi, ok, setCsrfCookie, typeOtp } from "../../support/fakeApi"

const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }))
vi.mock("next/navigation", () => ({ useRouter: () => router, usePathname: () => "/register" }))

function fillAccount(fullName: string, email: string, password: string): void {
  fireEvent.change(screen.getByLabelText("Họ và tên"), { target: { value: fullName } })
  fireEvent.change(screen.getByLabelText("Email"), { target: { value: email } })
  fireEvent.change(screen.getByLabelText("Mật khẩu"), { target: { value: password } })
  fireEvent.change(screen.getByLabelText("Nhập lại mật khẩu"), { target: { value: password } })
  fireEvent.click(screen.getByRole("button", { name: "Gửi mã xác thực" }))
}

describe("RegisterForm", () => {
  it("T14 step 1 sends the code, step 2 sends the name again and lands on /home (UNI-80 Q2)", async () => {
    // Given
    setCsrfCookie()
    const calls = installFakeApi({
      "POST /api/v1/auth/register": ok(),
      "POST /api/v1/auth/register/verify-otp": ok(aUser({ fullName: "Nguyễn Văn A" })),
    })
    render(<RegisterForm />)
    fillAccount("Nguyễn Văn A", "passenger@unipass.local", "Password@123")
    await screen.findByRole("button", { name: "Xác minh và tạo tài khoản" })

    // When
    typeOtp(document.body, "123456")
    fireEvent.click(screen.getByRole("button", { name: "Xác minh và tạo tài khoản" }))

    // Then — SPECS §1.6 mục 25–26
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(calls.find((call) => call.url.endsWith("/register/verify-otp"))?.body).toEqual({
      email: "passenger@unipass.local",
      code: "123456",
      fullName: "Nguyễn Văn A",
    })
  })

  it("T15 a 409 shows the server message and stays on step 1", async () => {
    // Given
    setCsrfCookie()
    installFakeApi({ "POST /api/v1/auth/register": fail(409, "Email đã được đăng ký") })
    render(<RegisterForm />)

    // When
    fillAccount("Nguyễn Văn A", "passenger@unipass.local", "Password@123")

    // Then — SPECS §1.6 mục 25; ErrorCode.EMAIL_ALREADY_REGISTERED
    expect(await screen.findByText("Email đã được đăng ký")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Gửi mã xác thực" })).toBeTruthy()
  })

  it("T16 a password without upper case, digit and special character is stopped before any request", async () => {
    // Given
    const calls = installFakeApi({})
    render(<RegisterForm />)

    // When
    fillAccount("Nguyễn Văn A", "passenger@unipass.local", "password")

    // Then — SPECS §1.8 mục 30 (UP-IAM-28)
    expect(await screen.findByText("Mật khẩu chưa đạt các điều kiện bên dưới")).toBeTruthy()
    expect(calls).toHaveLength(0)
  })

  it("T25 back to step 1 with the same email keeps the pending sign-up and sends only the new name", async () => {
    // Given
    setCsrfCookie()
    const calls = installFakeApi({
      "POST /api/v1/auth/register": ok(),
      "POST /api/v1/auth/register/verify-otp": ok(aUser({ fullName: "Nguyễn Văn B" })),
    })
    render(<RegisterForm />)
    fillAccount("Nguyễn Văn A", "passenger@unipass.local", "Password@123")
    fireEvent.click(await screen.findByRole("button", { name: "Quay lại sửa email" }))

    // When
    fireEvent.change(screen.getByLabelText("Họ và tên"), { target: { value: "Nguyễn Văn B" } })
    fireEvent.click(screen.getByRole("button", { name: "Tiếp tục nhập mã" }))
    await screen.findByRole("button", { name: "Xác minh và tạo tài khoản" })
    typeOtp(document.body, "123456")
    fireEvent.click(screen.getByRole("button", { name: "Xác minh và tạo tài khoản" }))

    // Then — SPECS §6.1 R3 (UNI-13 Q80: the same email would get 409)
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
    expect(calls.filter((call) => call.url === "/api/v1/auth/register")).toHaveLength(1)
    expect(calls.find((call) => call.url.endsWith("/register/verify-otp"))?.body).toMatchObject({ fullName: "Nguyễn Văn B" })
  })
})
