import { apiRequest, ApiError } from "../lib/api/apiClient"
import type { TransitAccount } from "../types/wallet"

/** Narrows `data` of `GET /transit-accounts/mine` (`TransitAccountResponse.java`). */
function toTransitAccount(data: unknown): TransitAccount {
  const account = data as Partial<TransitAccount> | null
  if (
    account === null ||
    typeof account !== "object" ||
    typeof account.transitAccountId !== "string" ||
    typeof account.accountType !== "string" ||
    typeof account.status !== "string"
  ) {
    throw new ApiError(0, "")
  }
  return {
    transitAccountId: account.transitAccountId,
    accountType: account.accountType,
    status: account.status,
  }
}

/** My own transit account; the server opens one on first use if I have none yet (UNI-38 Q1, Q6). */
export async function fetchMyTransitAccount(): Promise<TransitAccount> {
  return toTransitAccount(await apiRequest<unknown>("/transit-accounts/mine"))
}
