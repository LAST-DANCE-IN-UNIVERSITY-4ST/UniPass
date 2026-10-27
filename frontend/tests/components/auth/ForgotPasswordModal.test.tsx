import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { ForgotPasswordModal } from "../../../src/features/auth/components/ForgotPasswordModal"
import { fail, installFakeApi, ok, setCsrfCookie, typeOtp } from "../../support/fakeApi"

async function reachCodeStep(): Promise<void> {
  fireEvent.change(screen.getByLabelText("Email tài khoản"), { target: { value: "passenger@unipass.local" } })
  fireEvent.click(screen.getByRole("button", { name: "Gửi mã" }))
  await screen.findByRole("button", { name: "Kiểm tra mã" })
}

describe("ForgotPasswordModal", () => {
  it("T12 email → code → new password calls the three endpoints in order and reports success", async () => {
    // Given
    setCsrfCookie()
    const onSuccess = vi.fn()
    const calls = installFakeApi({
      "POST /api/v1/auth/forgot-password": ok(),
      "POST /api/v1/auth/forgot-password/verify-otp": ok(),
      "POST /api/v1/auth/reset-password": ok(),
    })
    render(<ForgotPasswordModal open onCancel={() => {}} onSuccess={onSuccess} />)
    await reachCodeStep()
    typeOtp(document.body, "123456")
    fireEvent.click(screen.getByRole("button", { name: "Kiểm tra mã" }))
    await screen.findByLabelText("Mật khẩu mới")

    // When
    fireEvent.change(screen.getByLabelText("Mật khẩu mới"), { target: { value: "Password@123" } })
    fireEvent.change(screen.getByLabelText("Nhập lại mật khẩu mới"), { target: { value: "Password@123" } })
    fireEvent.click(screen.getByRole("button", { name: "Đổi mật khẩu" }))

    // Then — SPECS §1.5 mục 21–22 (UNI-13 Q79: step 3 sends the code again)
    await waitFor(() => expect(onSuccess).toHaveBeenCalledTimes(1))
    expect(calls.map((call) => [call.url, call.body])).toEqual([
      ["/api/v1/auth/forgot-password", { email: "passenger@unipass.local" }],
      ["/api/v1/auth/forgot-password/verify-otp", { email: "passenger@unipass.local", code: "123456" }],
      ["/api/v1/auth/reset-password", { email: "passenger@unipass.local", code: "123456", newPassword: "Password@123" }],
    ])
  })

  it("T13 a wrong code shows the server message and stays on the code step", async () => {
    // Given
    setCsrfCookie()
    installFakeApi({
      "POST /api/v1/auth/forgot-password": ok(),
      "POST /api/v1/auth/forgot-password/verify-otp": fail(400, "Mã OTP không đúng"),
    })
    render(<ForgotPasswordModal open onCancel={() => {}} onSuccess={() => {}} />)
    await reachCodeStep()

    // When
    typeOtp(document.body, "000000")
    fireEvent.click(screen.getByRole("button", { name: "Kiểm tra mã" }))

    // Then — SPECS §1.5 mục 21; ErrorCode.OTP_INVALID
    expect(await screen.findByText("Mã OTP không đúng")).toBeTruthy()
    expect(screen.getByRole("button", { name: "Kiểm tra mã" })).toBeTruthy()
  })
})
