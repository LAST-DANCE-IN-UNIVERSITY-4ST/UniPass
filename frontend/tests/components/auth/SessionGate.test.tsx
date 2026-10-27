import { render, screen, waitFor } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { SessionGate } from "../../../src/features/auth/components/SessionGate"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser } from "../../support/fakeApi"

const router = vi.hoisted(() => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }))
vi.mock("next/navigation", () => ({ useRouter: () => router, usePathname: () => "/" }))

describe("SessionGate", () => {
  it("T19a a logged-in passenger opening a guest page goes to /tickets and does not see it", async () => {
    // Given
    useAuthStore.getState().signedIn(aUser({ userType: "PASSENGER" }))

    // When
    render(<SessionGate mode="guest"><p>login form</p></SessionGate>)

    // Then — SPECS §1.4 mục 16–17 (Q15 (3))
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/tickets"))
    expect(screen.queryByText("login form")).toBeNull()
  })

  it("T19b a guest opening a signed-in page goes to /login and does not see it", async () => {
    // Given
    useAuthStore.getState().anonymous()

    // When
    render(<SessionGate mode="signedIn"><p>change password form</p></SessionGate>)

    // Then — SPECS §1.7 mục 28
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/login"))
    expect(screen.queryByText("change password form")).toBeNull()
  })
})
