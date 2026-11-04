import { render, screen, waitFor } from "@testing-library/react"
import { describe, it } from "vitest"
import { RecommendationCard } from "../../../src/features/recommendations/components/RecommendationCard"
import { installFakeApi, ok } from "../../support/fakeApi"

describe("RecommendationCard", () => {
  it("T14 shows the server-computed saving and the recommended product", async () => {
    installFakeApi({
      "GET /api/v1/ticket-recommendations/mine": ok({
        recommendationId: "r-1",
        recommendedProductCode: "MULTI_MONTH",
        recommendedRiderClass: "STANDARD",
        estimatedSavingVnd: 439000,
        baselineCostVnd: 939000,
        validUntil: "2026-11-09T00:00:00Z",
        generatedAt: "2026-11-02T00:00:00Z",
      }),
    })
    render(<RecommendationCard />)

    await waitFor(() => screen.getByText("439.000đ"))
    screen.getByText("Vé tháng liên thông")
  })

  it("T15 shows the empty state when there is no active recommendation", async () => {
    installFakeApi({ "GET /api/v1/ticket-recommendations/mine": ok() })
    render(<RecommendationCard />)

    await waitFor(() => screen.getByText("Chưa có gợi ý nào cho bạn"))
  })
})
