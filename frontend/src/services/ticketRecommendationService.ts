import { apiRequest } from "../lib/api/apiClient"
import type { TicketRecommendation } from "../types/ticket"

/** Narrows `data` of `GET /ticket-recommendations/mine`; `null` means no active recommendation (UNI-38 Q2). */
function toTicketRecommendation(data: unknown): TicketRecommendation | null {
  if (data === null || data === undefined) return null
  const recommendation = data as Partial<TicketRecommendation>
  if (
    typeof recommendation !== "object" ||
    typeof recommendation.recommendedProductCode !== "string" ||
    typeof recommendation.estimatedSavingVnd !== "number" ||
    typeof recommendation.validUntil !== "string"
  ) {
    return null
  }
  return recommendation as TicketRecommendation
}

/** My current ticket-saving suggestion, or null when there is none (read only; the amount is never computed here). */
export async function fetchMyActiveRecommendation(): Promise<TicketRecommendation | null> {
  return toTicketRecommendation(await apiRequest<unknown>("/ticket-recommendations/mine"))
}
