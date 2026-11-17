import { render, screen } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { ConcessionRefundPolicyNote } from "../../../src/features/tickets/components/ConcessionRefundPolicyNote"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"

describe("ConcessionRefundPolicyNote", () => {
  it("TR-15 tells the buyer the concession counts from approval, how the refund is worked out and that it rounds down", () => {
    render(
      <I18nProvider initialLocale="vi">
        <ConcessionRefundPolicyNote />
      </I18nProvider>,
    )

    expect(screen.getByText("Mua vé khi hồ sơ miễn giảm chưa được duyệt")).toBeTruthy()
    expect(screen.getByText(/có hiệu lực từ lúc hồ sơ được duyệt/)).toBeTruthy()
    expect(screen.getByText(/làm tròn xuống đến đồng/)).toBeTruthy()
  })
})
