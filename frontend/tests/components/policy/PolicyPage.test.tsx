import { fireEvent, render, screen, within } from "@testing-library/react"
import { afterEach, describe, expect, it, vi } from "vitest"
import { PolicyPage } from "../../../src/features/policy/components/PolicyPage"
import { I18nProvider, type Locale } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi } from "../../support/fakeApi"

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }),
  usePathname: () => "/policy",
}))

/** Renders the page inside the i18n provider, as `Providers` does in the app (the content keys have no inline fallback). */
function renderPage(locale: Locale = "vi"): void {
  render(
    <I18nProvider initialLocale={locale}>
      <PolicyPage />
    </I18nProvider>,
  )
}

function openTab(name: string): HTMLElement {
  fireEvent.click(screen.getByRole("tab", { name }))
  return screen.getByRole("tabpanel")
}

afterEach(() => {
  window.location.hash = ""
})

describe("PolicyPage", () => {
  it("T1 shows the four tabs in order with the first one open", () => {
    // Given / When
    renderPage()

    // Then — SPECS Q4 B
    const tabs = screen.getAllByRole("tab")
    expect(tabs.map((tab) => tab.textContent)).toEqual(["Liên thông", "Giá vé", "Miễn giảm", "Quy định"])
    expect(screen.getByRole("tab", { name: "Liên thông" }).getAttribute("aria-selected")).toBe("true")
  })

  it("T2 the system tab names the two metro lines, the start date, one active card and the 30-second QR", () => {
    // Given / When
    renderPage()
    const panel = screen.getByRole("tabpanel")

    // Then — SPECS §1.1 A2, A3, A5
    expect(within(panel).getByText(/2A \(Cát Linh – Hà Đông\), 3\.1 \(Nhổn – Cầu Giấy\)/)).toBeTruthy()
    expect(within(panel).getByText(/Từ 01\/09\/2026/)).toBeTruthy()
    expect(within(panel).getByText(/một tài khoản chỉ có một thẻ đang hoạt động/)).toBeTruthy()
    expect(within(panel).getByText(/đổi mỗi 30 giây/)).toBeTruthy()
  })

  it("T3 the fares tab states both formulas and the worked fares 8.595, 18.625, 3.450 and 4.000", () => {
    // Given
    renderPage()

    // When
    const panel = openTab("Giá vé")

    // Then — SPECS §1.1 B1, B3 (can-cu-qd-3316.md §2.3, §4.1), Q8
    expect(within(panel).getByText(/Xe buýt: 3\.000 đ \+ 450 đ\/km\. Metro: 8\.000 đ \+ 850 đ\/km\./)).toBeTruthy()
    expect(within(panel).getByRole("cell", { name: "8.595 đ" })).toBeTruthy()
    expect(within(panel).getByRole("cell", { name: "18.625 đ" })).toBeTruthy()
    expect(within(panel).getByRole("cell", { name: "3.450 đ" })).toBeTruthy()
    expect(within(panel).getByRole("cell", { name: "4.000 đ" })).toBeTruthy()
  })

  it("T4 the fares tab explains the bus hold, the release on tap-out and no release without tap-out", () => {
    // Given
    renderPage()

    // When
    const panel = openTab("Giá vé")

    // Then — SPECS §1.1 B4
    expect(within(panel).getByText(/tạm giữ trong ví số tiền cước tính đến cuối tuyến/)).toBeTruthy()
    expect(within(panel).getByText(/hoàn lại phần chênh lệch giữa số đã tạm giữ và giá thực của chuyến/)).toBeTruthy()
    expect(within(panel).getByText(/quên quẹt thẻ khi xuống, phần đã tạm giữ không được hoàn/)).toBeTruthy()
  })

  it("T5 the fares tab lists the three multimodal ticket prices and validity from first use", () => {
    // Given
    renderPage()

    // When
    const panel = openTab("Giá vé")

    // Then — SPECS §1.1 B5, B6
    expect(
      within(panel).getByText(/vé ngày 50\.000 đ, vé tuần 200\.000 đ, vé tháng 500\.000 đ \(phổ thông\) hoặc 250\.000 đ \(ưu tiên\)/),
    ).toBeTruthy()
    expect(within(panel).getByText(/Thời hạn tính từ lần dùng đầu tiên/)).toBeTruthy()
  })

  it("T6 the concessions tab says from age 60 and the Ring 1 waiver dates without tourist buses", () => {
    // Given
    renderPage()

    // When
    const panel = openTab("Miễn giảm")

    // Then — SPECS §1.1 C1, C3
    expect(within(panel).getByText(/người cao tuổi \(từ đủ 60 tuổi\)/)).toBeTruthy()
    expect(within(panel).getByText(/Từ 01\/07\/2026 đến 30\/06\/2027/)).toBeTruthy()
    expect(within(panel).getByText(/Không áp dụng cho xe buýt du lịch/)).toBeTruthy()
  })

  it("T7 the rules tab names the five legal documents and the password and lockout rules", () => {
    // Given
    renderPage()

    // When
    const panel = openTab("Quy định")

    // Then — SPECS §1.1 D1–D3, E1, E2
    expect(within(panel).getByText(/QĐ 3316\/QĐ-UBND ngày 27\/06\/2025/)).toBeTruthy()
    expect(within(panel).getByText(/QĐ 3553\/QĐ-UBND ngày 30\/06\/2025/)).toBeTruthy()
    expect(within(panel).getByText(/Nghị quyết 07\/2019\/NQ-HĐND ngày 10\/07\/2019 và QĐ 5290\/QĐ-UBND/)).toBeTruthy()
    expect(within(panel).getByText(/QĐ 3680\/QĐ-UBND ngày 16\/07\/2024/)).toBeTruthy()
    expect(within(panel).getByText(/tối thiểu 8 ký tự/)).toBeTruthy()
    expect(within(panel).getByText(/sai 5 lần liên tiếp thì tài khoản bị tạm khóa 15 phút/)).toBeTruthy()
  })

  it("T8 shows the update date and one source line under each block of the open tab", () => {
    // Given / When
    renderPage()

    // Then — SPECS Q10 (the system tab has three blocks)
    expect(screen.getByText("Cập nhật 29/10/2026")).toBeTruthy()
    expect(within(screen.getByRole("tabpanel")).getAllByText(/^Nguồn:/)).toHaveLength(3)
  })

  it("T9 in English the tabs are translated and the document numbers stay as issued", () => {
    // Given
    renderPage("en")

    // When
    const panel = openTab("Rules")

    // Then — SPECS Q9
    expect(screen.getAllByRole("tab").map((tab) => tab.textContent)).toEqual(["How it works", "Fares", "Concessions", "Rules"])
    expect(within(panel).getByText(/Decision 3316\/QĐ-UBND of 27\/06\/2025/)).toBeTruthy()
  })

  it("T13 the page calls no API", () => {
    // Given
    const calls = installFakeApi({})

    // When
    renderPage()
    openTab("Giá vé")

    // Then — SPECS Q5 A, PLAN D3
    expect(calls).toHaveLength(0)
  })

  it("T16 opening /policy#rules shows the rules tab", () => {
    // Given — jsdom has no scrollIntoView (SPECS §6.2 F1)
    Element.prototype.scrollIntoView = vi.fn()
    window.location.hash = "#rules"

    // When
    renderPage()

    // Then — SPECS Q15 B
    expect(screen.getByRole("tab", { name: "Quy định" }).getAttribute("aria-selected")).toBe("true")
    expect(within(screen.getByRole("tabpanel")).getByRole("heading", { name: "Văn bản áp dụng" })).toBeTruthy()
  })
})
