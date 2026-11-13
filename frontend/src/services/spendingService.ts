import { apiRequest } from "../lib/api/apiClient"
import type { SpendingQuery, SpendingSummary } from "../types/spending"

/** Spending statistics of my wallet for a period. Source: GET /wallets/{transitAccountId}/spending-summary (UNI-89 C4). */
export function getSpendingSummary(transitAccountId: string, query: SpendingQuery): Promise<SpendingSummary> {
  const params = new URLSearchParams({ from: query.from, to: query.to })
  if (query.mode) params.set("mode", query.mode)
  if (query.routeId != null) params.set("routeId", String(query.routeId))
  return apiRequest<SpendingSummary>(`/wallets/${transitAccountId}/spending-summary?${params.toString()}`)
}
