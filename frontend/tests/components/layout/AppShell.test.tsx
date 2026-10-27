import { fireEvent, render, screen } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { AppShell } from "../../../src/components/layout/AppShell"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser } from "../../support/fakeApi"

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }),
  usePathname: () => "/dashboard",
}))

describe("AppShell", () => {
  beforeEach(() => {
    useAuthStore.getState().signedIn(aUser({ userType: "STAFF" }))
  })

  it("T11 opens mobile navigation drawer when clicking mobile menu button", () => {
    render(
      <AppShell>
        <div>Content text</div>
      </AppShell>
    )

    expect(screen.getByText("Content text")).toBeDefined()

    // Find and click mobile menu button
    const mobileButton = screen.getByRole("button", { name: /Mở danh mục điều hướng/i })
    fireEvent.click(mobileButton)

    // Check Drawer opens and contains navigation
    expect(screen.getAllByText("Tổng quan").length).toBeGreaterThan(0)
  })
})
