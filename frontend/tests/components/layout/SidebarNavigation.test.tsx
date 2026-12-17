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

  it("T3 renders all 7 staff menu items for STAFF user with all permissions", () => {
    useAuthStore.getState().signedIn(
      aUser({
        userType: "STAFF",
        roles: ["SYS_ADMIN", "CLEARING_OPERATOR", "CLEARING_APPROVER", "OPERATOR_STAFF"],
        permissions: [
          "SETTLEMENT:RUN",
          "SETTLEMENT:READ",
          "SETTLEMENT:APPROVE",
          "STAFF:READ",
          "GATE:TAP",
          "FRAUD:VIEW",
        ],
      })
    )

    render(<SidebarNavigation />)

    expect(screen.getByText("Tổng quan")).toBeDefined()
    expect(screen.getByText("Chốt kỳ bù trừ")).toBeDefined()
    expect(screen.getByText("Sao kê đơn vị")).toBeDefined()
    expect(screen.getByText("Duyệt bù trừ")).toBeDefined()
    expect(screen.getByText("Quản lý nhân viên")).toBeDefined()
    expect(screen.getByText("Cổng soát vé")).toBeDefined()
    // UNI-97 Q19: this user holds OPERATOR_STAFF, whose fraud alert review page is now in the menu.
    expect(screen.getByText("Cảnh báo gian lận")).toBeDefined()

    // Does not render passenger items
    expect(screen.queryByText("Vé của tôi")).toBeNull()
    expect(screen.queryByText("Ví điện tử")).toBeNull()
  })

  it("renders role-specific menu items for CLEARING_OPERATOR (Người lập kỳ)", () => {
    useAuthStore.getState().signedIn(
      aUser({
        userType: "STAFF",
        roles: ["CLEARING_OPERATOR"],
        permissions: ["SETTLEMENT:RUN", "SETTLEMENT:READ"],
      })
    )

    render(<SidebarNavigation />)

    expect(screen.getByText("Tổng quan")).toBeDefined()
    expect(screen.getByText("Chốt kỳ bù trừ")).toBeDefined()
    expect(screen.getByText("Sao kê đơn vị")).toBeDefined()

    expect(screen.queryByText("Duyệt bù trừ")).toBeNull()
    expect(screen.queryByText("Quản lý nhân viên")).toBeNull()
    expect(screen.queryByText("Cổng soát vé")).toBeNull()
    expect(screen.queryByText("Cảnh báo gian lận")).toBeNull()
  })

  it("renders role-specific menu items for CLEARING_APPROVER (Người duyệt bước 1)", () => {
    useAuthStore.getState().signedIn(
      aUser({
        userType: "STAFF",
        roles: ["CLEARING_APPROVER"],
        permissions: ["SETTLEMENT:READ", "SETTLEMENT:APPROVE", "FRAUD:VIEW"],
      })
    )

    render(<SidebarNavigation />)

    expect(screen.getByText("Tổng quan")).toBeDefined()
    expect(screen.getByText("Sao kê đơn vị")).toBeDefined()
    expect(screen.getByText("Duyệt bù trừ")).toBeDefined()
    expect(screen.queryByText("Cảnh báo gian lận")).toBeNull()

    expect(screen.queryByText("Chốt kỳ bù trừ")).toBeNull()
    expect(screen.queryByText("Quản lý nhân viên")).toBeNull()
    expect(screen.queryByText("Cổng soát vé")).toBeNull()
  })

  it("renders role-specific menu items for OPERATOR_ACCOUNTANT (Kế toán nhà vận hành)", () => {
    useAuthStore.getState().signedIn(
      aUser({
        userType: "STAFF",
        roles: ["OPERATOR_ACCOUNTANT"],
        permissions: ["SETTLEMENT:READ", "STATEMENT:CONFIRM"],
      })
    )

    render(<SidebarNavigation />)

    expect(screen.getByText("Tổng quan")).toBeDefined()
    expect(screen.getByText("Sao kê đơn vị")).toBeDefined()

    expect(screen.queryByText("Chốt kỳ bù trừ")).toBeNull()
    expect(screen.queryByText("Duyệt bù trừ")).toBeNull()
    expect(screen.queryByText("Quản lý nhân viên")).toBeNull()
    expect(screen.queryByText("Cổng soát vé")).toBeNull()
    expect(screen.queryByText("Cảnh báo gian lận")).toBeNull()
  })

  it("T4 renders all 5 passenger menu items for PASSENGER user (UNI-80 Q2)", () => {
    currentPathname = "/tickets"
    useAuthStore.getState().signedIn(aUser({ userType: "PASSENGER" }))

    render(<SidebarNavigation />)

    expect(screen.getByText("Trang chủ")).toBeDefined()
    expect(screen.getByText("Vé")).toBeDefined()
    expect(screen.getByText("Nạp tiền vé")).toBeDefined()
    expect(screen.getByText("Chuyến đi")).toBeDefined()
    expect(screen.getByText("Hồ sơ cá nhân")).toBeDefined()

    // Does not render staff items
    expect(screen.queryByText("Tổng quan")).toBeNull()
    expect(screen.queryByText("Chốt kỳ bù trừ")).toBeNull()
  })

  it("T5 marks active item based on current pathname", () => {
    currentPathname = "/dashboard"
    useAuthStore.getState().signedIn(
      aUser({
        userType: "STAFF",
        roles: ["CLEARING_OPERATOR"],
        permissions: ["SETTLEMENT:RUN", "SETTLEMENT:READ"],
      })
    )

    render(<SidebarNavigation />)

    const dashboardLink = screen.getByRole("link", { name: /Tổng quan/i })
    expect(dashboardLink.getAttribute("aria-current")).toBe("page")
    expect(dashboardLink.className).toContain("bg-primary")

    const settlementLink = screen.getByRole("link", { name: /Chốt kỳ bù trừ/i })
    expect(settlementLink.getAttribute("aria-current")).toBeNull()
  })
})
