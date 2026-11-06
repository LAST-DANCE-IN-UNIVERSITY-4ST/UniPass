export type WalletBalanceDto = {
  transitAccountId: string
  balanceVnd: number
  overdraftLimitVnd: number
  updatedAt: string
  ledgerEntryId: number | null
}

/** `LedgerEntryType` in `LedgerEntry.java`; the statement line's own source table never reaches the client. */
export type LedgerEntryType =
  | "TOPUP"
  | "TICKET_PURCHASE"
  | "FARE_HOLD"
  | "FARE_RELEASE"
  | "FARE_CHARGE"
  | "SUPPLEMENT_CHARGE"
  | "REFUND"
  | "ADJUSTMENT"
  | "REVERSAL"

export type LedgerDirection = "CR" | "DR"

/** `LedgerEntryResponse.java` (UNI-72 Q7). */
export type LedgerEntryDto = {
  ledgerEntryId: number
  businessDate: string
  postedAt: string
  entryType: LedgerEntryType
  direction: LedgerDirection
  amountVnd: number
  balanceAfterVnd: number
}

/** `TransitAccountResponse.java` (UNI-38). */
export type TransitAccountType = "STORED_VALUE" | "OPEN_LOOP_CARD"
export type TransitAccountStatus = "ACTIVE" | "SUSPENDED" | "CLOSED"

export interface TransitAccount {
  transitAccountId: string
  accountType: TransitAccountType
  status: TransitAccountStatus
}

/** `WalletPinStatusResponse.java` (UNI-75 Q8, Q9). */
export interface WalletPinStatusDto {
  pinSet: boolean
  lockedUntil: string | null
}
