import { apiRequest } from "../lib/api/apiClient"
import type { PageResponse } from "../types/page"
import type {
  LedgerEntryDto,
  LedgerEntryType,
  TopUpRequestDto,
  WalletBalanceDto,
  WalletPinStatusDto,
} from "../types/wallet"

/** Balance of one transit account the caller owns. Source: WalletController GET /wallets/{id}/balance. */
export function getWalletBalance(transitAccountId: string): Promise<WalletBalanceDto> {
  return apiRequest<WalletBalanceDto>(`/wallets/${transitAccountId}/balance`)
}

/**
 * Asks to top up through the payment gateway: returns a PENDING request and the signed gateway address; the wallet is
 * credited only when the gateway confirms (UNI-79 Q11). `idempotencyKey` is reused on a retry of the same attempt.
 * Source: TopUpPaymentController POST /wallets/{id}/top-up-requests.
 */
export function createTopUpRequest(
  transitAccountId: string,
  amountVnd: number,
  pin: string,
  idempotencyKey: string,
): Promise<TopUpRequestDto> {
  return apiRequest<TopUpRequestDto>(`/wallets/${transitAccountId}/top-up-requests`, {
    method: "POST",
    body: { amountVnd, pin },
    headers: { "Idempotency-Key": idempotencyKey },
  })
}

/** Status of one top-up request of the caller's wallet. Source: GET /wallets/{id}/top-up-requests/{paymentId}. */
export function getTopUpRequest(transitAccountId: string, paymentId: string): Promise<TopUpRequestDto> {
  return apiRequest<TopUpRequestDto>(`/wallets/${transitAccountId}/top-up-requests/${paymentId}`)
}

/**
 * The browser came back from the gateway: sends the query string VNPay added so the server can check the signature and
 * ask the gateway for the result. Source: VnPayCallbackController GET /payments/vnpay/return.
 */
export function confirmGatewayReturn(queryString: string): Promise<TopUpRequestDto> {
  return apiRequest<TopUpRequestDto>(`/payments/vnpay/return?${queryString}`)
}

/**
 * Direct top-up with no gateway: refused by the server unless PAYMENT_DIRECT_TOPUP_ENABLED is on (dev only, UNI-79 Q22).
 * Adds a positive VND amount to the caller's own wallet, with the wallet PIN (6 digits), MoMo-style. `idempotencyKey`
 * is the caller's to generate and reuse on a retry of the same attempt, same contract as `placeTicketOrder` (UNI-72
 * Q8). `pin` is required on every call (UNI-75 Q8, Q9).
 */
export function topUpWallet(
  transitAccountId: string,
  amountVnd: number,
  pin: string,
  idempotencyKey: string,
): Promise<WalletBalanceDto> {
  return apiRequest<WalletBalanceDto>(`/wallets/${transitAccountId}/top-up`, {
    method: "POST",
    body: { amountVnd, pin },
    headers: { "Idempotency-Key": idempotencyKey },
  })
}

/** Whether the caller has set a wallet PIN yet, and any current lockout. Source: WalletPinController GET /wallets/{id}/pin. */
export function getWalletPinStatus(transitAccountId: string): Promise<WalletPinStatusDto> {
  return apiRequest<WalletPinStatusDto>(`/wallets/${transitAccountId}/pin`)
}

/**
 * Sets the PIN the first time, or changes it (then `currentPin` is required). Source: WalletPinController
 * POST /wallets/{id}/pin (UNI-75 Q8).
 */
export function setWalletPin(transitAccountId: string, newPin: string, currentPin?: string): Promise<WalletPinStatusDto> {
  return apiRequest<WalletPinStatusDto>(`/wallets/${transitAccountId}/pin`, {
    method: "POST",
    body: { newPin, currentPin },
  })
}

export interface LedgerQuery {
  page?: number
  size?: number
  /** ISO-8601 instant, inclusive. */
  from?: string
  /** ISO-8601 instant, inclusive. */
  to?: string
  /** Omit to fold each hold and its release into one card. */
  entryType?: LedgerEntryType
}

/** The caller's own statement, newest first, paged. Source: WalletController GET /wallets/{id}/ledger (UNI-72 Q7). */
export function getWalletLedger(transitAccountId: string, query: LedgerQuery = {}): Promise<PageResponse<LedgerEntryDto>> {
  const params = new URLSearchParams()
  params.set("page", String(query.page ?? 0))
  params.set("size", String(query.size ?? 20))
  if (query.from) params.set("from", query.from)
  if (query.to) params.set("to", query.to)
  if (query.entryType) params.set("entryType", query.entryType)
  return apiRequest<PageResponse<LedgerEntryDto>>(`/wallets/${transitAccountId}/ledger?${params.toString()}`)
}
