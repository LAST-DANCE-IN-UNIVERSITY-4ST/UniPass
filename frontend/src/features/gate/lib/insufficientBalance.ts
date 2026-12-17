/** Payload on HTTP 422 INSUFFICIENT_BALANCE from RideWalletService. */
export type InsufficientBalanceData = {
  balanceVnd: number
  requiredAmountVnd: number
  shortfallVnd: number
}

export function parseInsufficientBalanceData(data: unknown): InsufficientBalanceData | null {
  if (typeof data !== "object" || data === null) return null
  const row = data as Record<string, unknown>
  const balanceVnd = row.balanceVnd
  const requiredAmountVnd = row.requiredAmountVnd
  const shortfallVnd = row.shortfallVnd
  if (
    typeof balanceVnd !== "number" ||
    typeof requiredAmountVnd !== "number" ||
    typeof shortfallVnd !== "number" ||
    !Number.isFinite(balanceVnd) ||
    !Number.isFinite(requiredAmountVnd) ||
    !Number.isFinite(shortfallVnd)
  ) {
    return null
  }
  return { balanceVnd, requiredAmountVnd, shortfallVnd }
}
