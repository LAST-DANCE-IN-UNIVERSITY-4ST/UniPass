import { render, screen } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { BottomNav } from "../../../src/components/layout/BottomNav"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser } from "../../support/fakeApi"

let currentPathname = "/tickets"
vi.mock("next/navigation", () => ({
  usePathname: () => currentPathname,
}))

describe("BottomNav", () => {
  beforeEach(() => {
    currentPathname = "/tickets"
  })

  it("T12 renders 5 icon-only bottom tabs for PASSENGER", () => {
    useAuthStore.getState().signedIn(aUser({ userType: "PASSENGER" }))

    render(<BottomNav />)

    // UNI-80 Q2: home, tickets, wallet, trips, profile — labels on aria-label only.
    expect(screen.getByRole("link", { name: "Trang chủ" })).toBeDefined()
    expect(screen.getByRole("link", { name: "Vé" })).toBeDefined()
    expect(screen.getByRole("link", { name: "Nạp tiền vé" })).toBeDefined()
    expect(screen.getByRole("link", { name: "Chuyến đi" })).toBeDefined()
    expect(screen.getByRole("link", { name: "Hồ sơ cá nhân" })).toBeDefined()
    expect(screen.queryByText("Trang chủ")).toBeNull()
  })

  it("does not render BottomNav for STAFF", () => {
    useAuthStore.getState().signedIn(aUser({ userType: "STAFF" }))

    const { container } = render(<BottomNav />)
    expect(container.firstChild).toBeNull()
  })
})
