export type WalletBalanceDto = {
  transitAccountId: string
  balanceVnd: number
  overdraftLimitVnd: number
  updatedAt: string
  ledgerEntryId: number | null
}

/** `TransitAccountResponse.java` (UNI-38). */
export type TransitAccountType = "STORED_VALUE" | "OPEN_LOOP_CARD"
export type TransitAccountStatus = "ACTIVE" | "SUSPENDED" | "CLOSED"

export interface TransitAccount {
  transitAccountId: string
  accountType: TransitAccountType
  status: TransitAccountStatus
}
