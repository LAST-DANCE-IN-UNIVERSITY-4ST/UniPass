export type WalletBalanceDto = {
  transitAccountId: string
  balanceVnd: number
  overdraftLimitVnd: number
  updatedAt: string
  ledgerEntryId: number | null
}
