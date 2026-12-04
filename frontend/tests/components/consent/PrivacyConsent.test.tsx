import { fireEvent, render, screen } from "@testing-library/react"
import { useState } from "react"
import { describe, expect, it } from "vitest"
import { PhotoPrivacyNote, PrivacyConsent } from "../../../src/features/consent/components/PrivacyConsent"

function Harness() {
  const [checked, setChecked] = useState(false)
  return <PrivacyConsent checked={checked} onChange={setChecked} />
}

describe("PrivacyConsent (UNI-97 Q81)", () => {
  it("starts unticked and ticks on click", () => {
    render(<Harness />)
    const box = screen.getByRole("checkbox") as HTMLInputElement
    expect(box.checked).toBe(false)
    fireEvent.click(box)
    expect(box.checked).toBe(true)
  })

  it("the policy link opens the three sections on the same screen and Đã hiểu leaves the tick as it was (the screen and its photos are not left)", async () => {
    render(<Harness />)
    fireEvent.click(screen.getByRole("checkbox"))
    fireEvent.click(screen.getByRole("button", { name: "Chính sách bảo mật dữ liệu cá nhân" }))

    await screen.findByText("Dữ liệu được thu thập")
    expect(screen.getByText("Mục đích sử dụng")).toBeTruthy()
    expect(screen.getByText("Thời gian lưu và quyền của bạn")).toBeTruthy()
    expect(screen.getByText(/2026\.1/)).toBeTruthy()

    fireEvent.click(screen.getByRole("button", { name: "Đã hiểu" }))
    expect((screen.getByRole("checkbox") as HTMLInputElement).checked).toBe(true)
  })

  it("the photo note says the photos are used only to review eligibility", () => {
    render(<PhotoPrivacyNote />)
    expect(screen.getByText(/chỉ dùng để xét duyệt đối tượng sử dụng dịch vụ/)).toBeTruthy()
  })
})
