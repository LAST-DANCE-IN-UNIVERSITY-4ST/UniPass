import { apiRequest } from "../lib/api/apiClient"
import type { PageResponse } from "../types/page"
import type { LedgerEntryDto, WalletBalanceDto } from "../types/wallet"

/** Balance of one transit account the caller owns. Source: WalletController GET /wallets/{id}/balance. */
export function getWalletBalance(transitAccountId: string): Promise<WalletBalanceDto> {
  return apiRequest<WalletBalanceDto>(`/wallets/${transitAccountId}/balance`)
}

/**
 * Adds a positive VND amount to the caller's own wallet. `idempotencyKey` is the caller's to generate and reuse on a
 * retry of the same attempt, same contract as `placeTicketOrder` (UNI-72 Q8 — the server now actually enforces it).
 */
export function topUpWallet(transitAccountId: string, amountVnd: number, idempotencyKey: string): Promise<WalletBalanceDto> {
  return apiRequest<WalletBalanceDto>(`/wallets/${transitAccountId}/top-up`, {
    method: "POST",
    body: { amountVnd },
    headers: { "Idempotency-Key": idempotencyKey },
  })
}

export interface LedgerQuery {
  page?: number
  size?: number
  /** ISO-8601 instant, inclusive. */
  from?: string
  /** ISO-8601 instant, inclusive. */
  to?: string
}

/** The caller's own statement, newest first, paged. Source: WalletController GET /wallets/{id}/ledger (UNI-72 Q7). */
export function getWalletLedger(transitAccountId: string, query: LedgerQuery = {}): Promise<PageResponse<LedgerEntryDto>> {
  const params = new URLSearchParams()
  params.set("page", String(query.page ?? 0))
  params.set("size", String(query.size ?? 20))
  if (query.from) params.set("from", query.from)
  if (query.to) params.set("to", query.to)
  return apiRequest<PageResponse<LedgerEntryDto>>(`/wallets/${transitAccountId}/ledger?${params.toString()}`)
}
