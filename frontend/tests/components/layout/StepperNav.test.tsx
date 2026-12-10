import { render, screen } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { StepperNav } from "../../../src/components/layout/StepperNav"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"

describe("StepperNav", () => {
  it("shows every step label on a narrow five-step bar", () => {
    render(
      <I18nProvider>
      <div style={{ width: 360 }}>
        <StepperNav
          current={1}
          steps={[
            { label: "Chọn loại vé" },
            { label: "Căn cước" },
            { label: "Miễn giảm" },
            { label: "Ảnh khuôn mặt" },
            { label: "Xác nhận & thanh toán" },
          ]}
        />
      </div>
      </I18nProvider>,
    )
    expect(screen.getByText("Miễn giảm")).toBeTruthy()
    expect(screen.getByText("Xác nhận & thanh toán")).toBeTruthy()
  })
})