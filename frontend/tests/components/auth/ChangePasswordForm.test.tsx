import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { ChangePasswordForm } from "../../../src/features/auth/components/ChangePasswordForm"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser, installFakeApi, networkError, ok, setCsrfCookie } from "../../support/fakeApi"

const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }))
vi.mock("next/navigation", () => ({ useRouter: () => router, usePathname: () => "/change-password" }))

describe("ChangePasswordForm", () => {
  it("T17 a required change sends both passwords, reloads the user and lands on /dashboard", async () => {
    // Given
    setCsrfCookie()
    useAuthStore.setState({ status: "passwordChangeRequired", user: null, notice: null })
    const calls = installFakeApi({
      "POST /api/v1/auth/change-password": ok(),
      "GET /api/v1/auth/me": ok(aUser({ userType: "STAFF", mustChangePassword: false })),
    })
    render(<ChangePasswordForm />)

    // When
    fireEvent.change(screen.getByLabelText("Mật khẩu hiện tại"), { target: { value: "Temp@1234" } })
    fireEvent.change(screen.getByLabelText("Mật khẩu mới"), { target: { value: "Password@123" } })
    fireEvent.change(screen.getByLabelText("Nhập lại mật khẩu mới"), { target: { value: "Password@123" } })
    fireEvent.click(screen.getByRole("button", { name: "Đổi mật khẩu" }))

    // Then — SPECS §1.7 mục 27, §1.4 mục 16
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/dashboard"))
    expect(calls.find((call) => call.url.endsWith("/change-password"))?.body).toEqual({
      currentPassword: "Temp@1234",
      newPassword: "Password@123",
    })
    expect(useAuthStore.getState().status).toBe("authenticated")
  })

  it("T18 logout ends the server session, forgets the user and goes to /login", async () => {
    // Given
    setCsrfCookie()
    useAuthStore.getState().signedIn(aUser())
    const calls = installFakeApi({ "POST /api/v1/auth/logout": ok() })
    render(<ChangePasswordForm />)

    // When
    fireEvent.click(screen.getByRole("button", { name: "Đăng xuất" }))

    // Then — SPECS §1.7 mục 29 (UP-IAM-25)
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/login"))
    expect(calls.map((call) => `${call.method} ${call.url}`)).toEqual(["POST /api/v1/auth/logout"])
    expect(useAuthStore.getState()).toMatchObject({ status: "anonymous", user: null })
  })

  it("T24 a failed logout shows the error, keeps the user and stays on the page", async () => {
    // Given
    setCsrfCookie()
    const user = aUser()
    useAuthStore.getState().signedIn(user)
    installFakeApi({ "POST /api/v1/auth/logout": networkError })
    render(<ChangePasswordForm />)

    // When
    fireEvent.click(screen.getByRole("button", { name: "Đăng xuất" }))

    // Then — SPECS §6.1 R2; text = fallback of auth.errors.network
    expect(await screen.findByText("Không kết nối được máy chủ. Vui lòng thử lại sau.")).toBeTruthy()
    expect(useAuthStore.getState()).toMatchObject({ status: "authenticated", user })
    expect(router.replace).not.toHaveBeenCalled()
  })
})
