import { render, screen } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { PagePlaceholder } from "../../../src/components/layout/PagePlaceholder"
import { TeamOutlined } from "@ant-design/icons"

describe("PagePlaceholder", () => {
  it("T10 renders page title, tag, breadcrumbs, and placeholder description", () => {
    render(
      <PagePlaceholder
        title="Quản lý nhân viên"
        description="Tính năng quản lý nhân viên đang được tích hợp."
        icon={TeamOutlined}
      />
    )

    expect(screen.getAllByText("Quản lý nhân viên").length).toBeGreaterThanOrEqual(1)
    expect(screen.getByText("Đang phát triển")).toBeDefined()
    expect(screen.getByText("Trang chủ")).toBeDefined()
    expect(screen.getByText("Tính năng quản lý nhân viên đang được tích hợp.")).toBeDefined()
  })
})
