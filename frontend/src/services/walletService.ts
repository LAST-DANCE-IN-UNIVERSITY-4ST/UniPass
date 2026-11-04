import { apiRequest } from "../lib/api/apiClient"
import type { WalletBalanceDto } from "../types/wallet"

/** Balance of one transit account the caller owns. Source: WalletController GET /wallets/{id}/balance. */
export function getWalletBalance(transitAccountId: string): Promise<WalletBalanceDto> {
  return apiRequest<WalletBalanceDto>(`/wallets/${transitAccountId}/balance`)
}
