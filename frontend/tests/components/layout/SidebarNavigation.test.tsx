import { render, screen } from "@testing-library/react"
import { beforeEach, describe, expect, it, vi } from "vitest"
import { SidebarNavigation } from "../../../src/components/layout/SidebarNavigation"
import { useAuthStore } from "../../../src/stores/authStore"
import { aUser } from "../../support/fakeApi"

let currentPathname = "/dashboard"
vi.mock("next/navigation", () => ({
  usePathname: () => currentPathname,
}))

describe("SidebarNavigation", () => {
  beforeEach(() => {
    currentPathname = "/dashboard"
  })

  it("T3 renders all 8 staff menu items for STAFF user including Mạng lưới", () => {
    // UNI-50 T1 / Q2 a
    useAuthStore.getState().signedIn(aUser({ userType: "STAFF" }))

    render(<SidebarNavigation />)

    expect(screen.getByText("Tổng quan")).toBeDefined()
    expect(screen.getByText("Chốt kỳ bù trừ")).toBeDefined()
    expect(screen.getByText("Sao kê đơn vị")).toBeDefined()
    expect(screen.getByText("Duyệt bù trừ")).toBeDefined()
    expect(screen.getByText("Quản lý nhân viên")).toBeDefined()
    expect(screen.getByText("Mạng lưới")).toBeDefined()
    expect(screen.getByText("Cổng soát vé")).toBeDefined()
    expect(screen.getByText("Cảnh báo gian lận")).toBeDefined()

    // Does not render passenger items
    expect(screen.queryByText("Vé của tôi")).toBeNull()
    expect(screen.queryByText("Ví điện tử")).toBeNull()
  })

  it("T4 renders all 5 passenger menu items for PASSENGER user", () => {
    currentPathname = "/tickets"
    useAuthStore.getState().signedIn(aUser({ userType: "PASSENGER" }))

    render(<SidebarNavigation />)

    expect(screen.getByText("Vé của tôi")).toBeDefined()
    expect(screen.getByText("Thẻ của tôi & QR")).toBeDefined()
    expect(screen.getByText("Ví điện tử")).toBeDefined()
    expect(screen.getByText("Lịch sử chuyến đi")).toBeDefined()
    expect(screen.getByText("Hồ sơ cá nhân")).toBeDefined()

    // Does not render staff items
    expect(screen.queryByText("Tổng quan")).toBeNull()
    expect(screen.queryByText("Chốt kỳ bù trừ")).toBeNull()
  })

  it("T5 marks active item based on current pathname", () => {
    currentPathname = "/dashboard"
    useAuthStore.getState().signedIn(aUser({ userType: "STAFF" }))

    render(<SidebarNavigation />)

    const dashboardLink = screen.getByRole("link", { name: /Tổng quan/i })
    expect(dashboardLink.getAttribute("aria-current")).toBe("page")
    expect(dashboardLink.className).toContain("bg-primary")

    const settlementLink = screen.getByRole("link", { name: /Chốt kỳ bù trừ/i })
    expect(settlementLink.getAttribute("aria-current")).toBeNull()
  })
})
