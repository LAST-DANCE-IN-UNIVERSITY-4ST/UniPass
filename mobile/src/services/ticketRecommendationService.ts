import { apiRequest } from "../lib/api/apiClient"
import type { TicketSuggestion } from "../types/ticket"

/** Narrows `data` of `POST /ticket-recommendations/mine`. Amounts stay the integers the API returned. */
function toTicketSuggestion(data: unknown): TicketSuggestion | null {
  if (data === null || data === undefined || typeof data !== "object") return null
  const suggestion = data as Partial<TicketSuggestion>
  if (
    typeof suggestion.suggested !== "boolean" ||
    typeof suggestion.recommendedProductCode !== "string" ||
    typeof suggestion.baselineCostVnd !== "number" ||
    typeof suggestion.cheapestScaledVnd !== "number" ||
    typeof suggestion.estimatedSavingVnd !== "number" ||
    typeof suggestion.ridesCount !== "number"
  ) {
    return null
  }
  return suggestion as TicketSuggestion
}

/** Opens Gợi ý vé: the server compares the last 30 days and returns either a cheaper pass or the comparison. */
export async function refreshMySuggestion(): Promise<TicketSuggestion | null> {
  return toTicketSuggestion(await apiRequest<unknown>("/ticket-recommendations/mine", { method: "POST" }))
}
