import { fireEvent, render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { AppHeader } from "../../../src/components/layout/AppHeader"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser } from "../../support/fakeApi"
import * as authService from "../../../src/services/authService"

const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }))
vi.mock("next/navigation", () => ({
  useRouter: () => router,
  usePathname: () => "/dashboard",
}))

describe("AppHeader", () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it("T1 renders user details, brand title, notification button, and language switcher", () => {
    useAuthStore.getState().signedIn(
      aUser({
        userType: "STAFF",
        email: "staff@unipass.local",
        fullName: "Nguyễn Văn Quản Trị",
      })
    )

    render(<AppHeader />)

    expect(screen.getByText("UniPass")).toBeDefined()
    expect(screen.getByText("Nguyễn Văn Quản Trị")).toBeDefined()
    expect(screen.getByRole("button", { name: /Thông báo/i })).toBeDefined()
    expect(screen.getByText("VI")).toBeDefined()
  })

  it("T2 clicking logout ends server session and redirects to /login", async () => {
    const logoutSpy = vi.spyOn(authService, "logout").mockResolvedValue(undefined)
    useAuthStore.getState().signedIn(
      aUser({
        userType: "STAFF",
        email: "staff@unipass.local",
        fullName: "Nguyễn Văn Quản Trị",
      })
    )

    render(<AppHeader />)

    // Open account dropdown
    const userButton = screen.getByRole("button", { name: /Tài khoản/i })
    fireEvent.click(userButton)

    // Click logout
    const logoutOption = await screen.findByText("Đăng xuất")
    fireEvent.click(logoutOption)

    await waitFor(() => expect(logoutSpy).toHaveBeenCalled())
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/login"))
    expect(useAuthStore.getState().status).toBe("anonymous")
  })
})
