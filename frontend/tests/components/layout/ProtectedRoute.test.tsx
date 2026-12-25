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

  it("T6 redirects anonymous visitors to /login and remembers the page they wanted (UNI-98 T15, Q5 B)", async () => {
    useAuthStore.getState().anonymous()

    render(
      <ProtectedRoute>
        <div>dashboard content</div>
      </ProtectedRoute>
    )

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/login?next=%2Fdashboard"))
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

  it("T9 redirects PASSENGER trying to access staff routes to /home (UNI-80 Q2)", async () => {
    currentPathname = "/settlement"
    useAuthStore.getState().signedIn(aUser({ mustChangePassword: false, userType: "PASSENGER" }))

    render(
      <ProtectedRoute>
        <div>settlement content</div>
      </ProtectedRoute>
    )

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/home"))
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

  it.each([
    ["OPERATOR_STAFF", "/dashboard", "/gate"],
    ["OPERATOR_MANAGER", "/gate", "/dashboard"],
  ])("redirects %s from %s to %s without rendering the restricted page", (role, path, home) => {
    currentPathname = path
    useAuthStore.getState().signedIn(aUser({ userType: "STAFF", roles: [role] }))
    render(<ProtectedRoute>restricted page</ProtectedRoute>)
    expect(router.replace).toHaveBeenCalledWith(home)
    expect(screen.queryByText("restricted page")).toBeNull()
  })

  it("redirects CLEARING_OPERATOR trying to access unauthorized route /approvals to /dashboard", async () => {
    currentPathname = "/approvals"
    useAuthStore.getState().signedIn(
      aUser({
        mustChangePassword: false,
        userType: "STAFF",
        roles: ["CLEARING_OPERATOR"],
        permissions: ["SETTLEMENT:RUN", "SETTLEMENT:READ"],
      })
    )

    render(
      <ProtectedRoute>
        <div>approvals content</div>
      </ProtectedRoute>
    )

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/dashboard"))
    expect(screen.queryByText("approvals content")).toBeNull()
  })

  it("redirects OPERATOR_ACCOUNTANT trying to access unauthorized route /settlement to /dashboard", async () => {
    currentPathname = "/settlement"
    useAuthStore.getState().signedIn(
      aUser({
        mustChangePassword: false,
        userType: "STAFF",
        roles: ["OPERATOR_ACCOUNTANT"],
        permissions: ["SETTLEMENT:READ", "STATEMENT:CONFIRM"],
      })
    )

    render(
      <ProtectedRoute>
        <div>settlement content</div>
      </ProtectedRoute>
    )

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/dashboard"))
    expect(screen.queryByText("settlement content")).toBeNull()
  })

  it("allows CLEARING_OPERATOR to access authorized route /settlement", async () => {
    currentPathname = "/settlement"
    useAuthStore.getState().signedIn(
      aUser({
        mustChangePassword: false,
        userType: "STAFF",
        roles: ["CLEARING_OPERATOR"],
        permissions: ["SETTLEMENT:RUN", "SETTLEMENT:READ"],
      })
    )

    render(
      <ProtectedRoute>
        <div>settlement content</div>
      </ProtectedRoute>
    )

    expect(screen.getByText("settlement content")).toBeDefined()
    expect(router.replace).not.toHaveBeenCalled()
  })
})
