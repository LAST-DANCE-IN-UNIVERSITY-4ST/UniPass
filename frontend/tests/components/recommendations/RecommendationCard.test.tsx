import { render, screen, waitFor } from "@testing-library/react"
import { describe, it } from "vitest"
import { RecommendationCard } from "../../../src/features/recommendations/components/RecommendationCard"
import { I18nProvider } from "../../../src/lib/i18n/i18nContext"
import { installFakeApi, ok, setCsrfCookie } from "../../support/fakeApi"

const suggestion = {
  suggested: true,
  recommendedProductCode: "MULTI_MONTH",
  recommendedRiderClass: "STANDARD",
  estimatedSavingVnd: 439000,
  baselineCostVnd: 939000,
  cheapestScaledVnd: 500000,
  ridesCount: 60,
  validUntil: "2026-11-09T00:00:00Z",
  generatedAt: "2026-11-02T00:00:00Z",
}

describe("RecommendationCard", () => {
  it("T14 shows the server-computed saving and the recommended product", async () => {
    setCsrfCookie()
    installFakeApi({ "POST /api/v1/ticket-recommendations/mine": ok(suggestion) })
    render(
      <I18nProvider>
        <RecommendationCard />
      </I18nProvider>,
    )

    await waitFor(() => screen.getByText("439.000đ"))
    screen.getByText("Vé tháng liên thông")
  })

  it("T15 shows the empty state when the last 30 days have no completed ride", async () => {
    setCsrfCookie()
    installFakeApi({
      "POST /api/v1/ticket-recommendations/mine": ok({
        ...suggestion,
        suggested: false,
        estimatedSavingVnd: 0,
        baselineCostVnd: 0,
        ridesCount: 0,
      }),
    })
    render(
      <I18nProvider>
        <RecommendationCard />
      </I18nProvider>,
    )

    await waitFor(() => screen.getByText("Chưa có chuyến đã xuống xe trong 30 ngày gần nhất, nên chưa có gợi ý."))
  })

  it("T16 shows the comparison when completed rides are still cheaper than a pass", async () => {
    setCsrfCookie()
    installFakeApi({
      "POST /api/v1/ticket-recommendations/mine": ok({
        ...suggestion,
        suggested: false,
        estimatedSavingVnd: 0,
        baselineCostVnd: 14100,
        cheapestScaledVnd: 500000,
        ridesCount: 2,
      }),
    })
    render(
      <I18nProvider>
        <RecommendationCard />
      </I18nProvider>,
    )

    await waitFor(() => screen.getByText("14.100đ"))
    screen.getByText("500.000đ")
    screen.getByText("Trả theo lượt trong 30 ngày gần nhất vẫn rẻ hơn gói vé, nên chưa gợi ý đổi.")
  })
})
