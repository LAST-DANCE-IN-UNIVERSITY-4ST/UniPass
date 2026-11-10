import { render, screen } from "@testing-library/react"
import { describe, expect, it } from "vitest"
import { RecommendationCard } from "../../../src/features/recommendations/components/RecommendationCard"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"

describe("RecommendationCard", () => {
  it("shows the journey title and the in-development note", () => {
    render(
      <I18nProvider>
        <RecommendationCard />
      </I18nProvider>,
    )

    expect(screen.getAllByText("Gợi ý đường đi").length).toBeGreaterThan(0)
    screen.getByText("Đang phát triển")
    screen.getByText(/Chức năng đang được xây dựng/)
  })
})
