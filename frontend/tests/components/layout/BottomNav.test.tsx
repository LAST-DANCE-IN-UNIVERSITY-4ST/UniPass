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

  it("T12 renders 5 bottom navigation items for PASSENGER", () => {
    useAuthStore.getState().signedIn(aUser({ userType: "PASSENGER" }))

    render(<BottomNav />)

    expect(screen.getByText("Vé của tôi")).toBeDefined()
    expect(screen.getByText("Thẻ của tôi & QR")).toBeDefined()
    expect(screen.getByText("Ví điện tử")).toBeDefined()
    expect(screen.getByText("Lịch sử chuyến đi")).toBeDefined()
    expect(screen.getByText("Hồ sơ cá nhân")).toBeDefined()
  })

  it("does not render BottomNav for STAFF", () => {
    useAuthStore.getState().signedIn(aUser({ userType: "STAFF" }))

    const { container } = render(<BottomNav />)
    expect(container.firstChild).toBeNull()
  })
})
