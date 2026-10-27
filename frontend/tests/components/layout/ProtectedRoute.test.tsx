import { render, screen, waitFor } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { ProtectedRoute } from "../../../src/components/layout/ProtectedRoute"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser } from "../../support/fakeApi"

const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }))
let currentPathname = "/dashboard"
vi.mock("next/navigation", () => ({
  useRouter: () => router,
  usePathname: () => currentPathname,
}))

describe("ProtectedRoute", () => {
  beforeEach(() => {
    vi.clearAllMocks()
    currentPathname = "/dashboard"
  })

  it("T6 redirects anonymous visitors to /login", async () => {
    useAuthStore.getState().anonymous()

    render(
      <ProtectedRoute>
        <div>dashboard content</div>
      </ProtectedRoute>
    )

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/login"))
    expect(screen.queryByText("dashboard content")).toBeNull()
  })

  it("T7 redirects visitors with passwordChangeRequired to /change-password", async () => {
    useAuthStore.getState().signedIn(aUser({ mustChangePassword: true, userType: "STAFF" }))

    render(
      <ProtectedRoute>
        <div>dashboard content</div>
      </ProtectedRoute>
    )

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/change-password"))
    expect(screen.queryByText("dashboard content")).toBeNull()
  })

  it("T8 redirects STAFF trying to access passenger routes to /dashboard", async () => {
    currentPathname = "/tickets"
    useAuthStore.getState().signedIn(aUser({ mustChangePassword: false, userType: "STAFF" }))

    render(
      <ProtectedRoute>
        <div>tickets content</div>
      </ProtectedRoute>
    )

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/dashboard"))
    expect(screen.queryByText("tickets content")).toBeNull()
  })

  it("T9 redirects PASSENGER trying to access staff routes to /tickets", async () => {
    currentPathname = "/settlement"
    useAuthStore.getState().signedIn(aUser({ mustChangePassword: false, userType: "PASSENGER" }))

    render(
      <ProtectedRoute>
        <div>settlement content</div>
      </ProtectedRoute>
    )

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/tickets"))
    expect(screen.queryByText("settlement content")).toBeNull()
  })

  it("renders children when STAFF accesses allowed staff route", async () => {
    currentPathname = "/dashboard"
    useAuthStore.getState().signedIn(aUser({ mustChangePassword: false, userType: "STAFF" }))

    render(
      <ProtectedRoute>
        <div>dashboard content</div>
      </ProtectedRoute>
    )

    expect(screen.getByText("dashboard content")).toBeDefined()
    expect(router.replace).not.toHaveBeenCalled()
  })
})
