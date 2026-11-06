import { render, screen } from "@testing-library/react"
import { describe, expect, it, vi } from "vitest"
import { Footer } from "../../../src/components/common/Footer"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: vi.fn(), push: vi.fn(), prefetch: vi.fn() }),
  usePathname: () => "/policy",
}))

/** Renders the footer inside the i18n provider, as `Providers` does in the app (link labels have no inline fallback). */
function renderFooter(): void {
  render(
    <I18nProvider>
      <Footer />
    </I18nProvider>,
  )
}

const LEGAL_DOCUMENTS = [
  { id: "3316", name: /QĐ 3316\/QĐ-UBND/ },
  { id: "3553", name: /QĐ 3553\/QĐ-UBND/ },
  { id: "07/2019", name: /NQ 07\/2019\/NQ-HĐND/ },
  { id: "5290", name: /QĐ 5290\/QĐ-UBND/ },
  { id: "3680", name: /QĐ 3680\/QĐ-UBND/ },
]

describe("Footer", () => {
  it("T14 the contact column names the department and links the phone and email", () => {
    // Given / When
    renderFooter()

    // Then — SPECS Q13 (phone 0123456789, email fmc@unipass.vn), Q19 (no address)
    expect(screen.getByRole("heading", { name: "Thông tin liên hệ" })).toBeTruthy()
    expect(screen.getByText("Sở Giao thông Vận tải Hà Nội", { selector: "li" })).toBeTruthy()
    expect(screen.getByRole("link", { name: "0123456789" }).getAttribute("href")).toBe("tel:0123456789")
    expect(screen.getByRole("link", { name: "fmc@unipass.vn" }).getAttribute("href")).toBe("mailto:fmc@unipass.vn")
  })

  it("T15 the links column opens the policy page and the department site in a new tab", () => {
    // Given / When
    renderFooter()

    // Then — SPECS Q14
    expect(screen.getByRole("link", { name: "Chính sách và quy định" }).getAttribute("href")).toBe("/policy")
    const department = screen.getByRole("link", { name: "Sở Giao thông Vận tải Hà Nội" })
    expect(department.getAttribute("href")).toBe("https://soxaydung.hanoi.gov.vn")
    expect(department.getAttribute("target")).toBe("_blank")
  })

  it.each(LEGAL_DOCUMENTS)("T15 the document $id opens the rules tab of /policy", ({ name }) => {
    // Given / When
    renderFooter()

    // Then — SPECS Q15 B
    expect(screen.getByRole("link", { name }).getAttribute("href")).toBe("/policy#rules")
  })

  it("T15 shows no social media link", () => {
    // Given / When
    renderFooter()

    // Then — SPECS Q16
    expect(screen.queryByRole("link", { name: /facebook|twitter|youtube|instagram/i })).toBeNull()
  })

  it("T17 shows the copyright line", () => {
    // Given / When
    renderFooter()

    // Then — SPECS Q17
    expect(screen.getByText(/^© 2026 - Sở Giao thông Vận tải Hà Nội/)).toBeTruthy()
  })
})
