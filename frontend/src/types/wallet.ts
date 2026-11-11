/** How a top-up reaches the wallet now (`TopUpChannel.java`). */
export type TopUpChannel = "GATEWAY_SANDBOX" | "GATEWAY_LIVE" | "DIRECT_DEMO" | "NONE"

/** Statement chip (`LedgerCategory.java`): a way to read the statement, never a ledger type. */
export type LedgerCategory = "TOPUP" | "SPEND" | "REFUND"

export type WalletBalanceDto = {
  transitAccountId: string
  /** Ledger balance. A bus hold is already deducted from this number. */
  balanceVnd: number
  /** Sum of holds on rides the passenger has not tapped out of. Already excluded from balanceVnd. */
  openHoldVnd: number | null
  /** Amount the top-up posted. Empty when the call only reads the balance. */
  postedAmountVnd: number | null
  overdraftLimitVnd: number
  updatedAt: string
  ledgerEntryId: number | null
  /** Name printed on the top-up receipt. Empty when the call only reads the balance. */
  payerName?: string | null
  /** Address the receipt mail used. Empty when no mail was attempted. */
  receiptEmail?: string | null
  /** True when the mail server accepted the receipt. Empty on a balance read or a repeated top-up. */
  receiptEmailed?: boolean | null
  /** How a top-up reaches the wallet now. Only set when the call reads the balance. */
  topUpChannel?: TopUpChannel | null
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

/** LINE is one ledger row. TRIP is the hold and the release of one ride. */
export type LedgerCardKind = "LINE" | "TRIP"

/** Which sentence the screen shows. The text lives in the dictionaries, not in a fare formula. */
export type LedgerSummaryCode = "HOLD_OPEN" | "HOLD_KEPT" | "RELEASE" | "CHARGE" | "TICKET" | "TRIP"

/** `LedgerEntryResponse.java` (UNI-72 Q7). */
export type LedgerEntryDto = {
  ledgerEntryId: number
  businessDate: string
  postedAt: string
  entryType: LedgerEntryType
  direction: LedgerDirection
  amountVnd: number
  balanceAfterVnd: number
  cardKind: LedgerCardKind | null
  summaryCode: LedgerSummaryCode | null
  routeName: string | null
  boardingStopName: string | null
  alightingStopName: string | null
  heldVnd: number | null
  releasedVnd: number | null
  paidVnd: number | null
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

/** `PaymentStatus.java`: a gateway top-up stays PENDING until the gateway confirms it (UNI-79 Q11). */
export type PaymentStatus = "PENDING" | "AUTHORIZED" | "SUCCEEDED" | "FAILED" | "CANCELLED" | "REFUNDED"

/** `TopUpRequestResponse.java`: one top-up that goes through the payment gateway. */
export type TopUpRequestDto = {
  paymentId: string
  transitAccountId: string
  amountVnd: number
  status: PaymentStatus
  /** The signed gateway page to send the browser to. Only set when the request is created. */
  paymentUrl?: string | null
  /** Token for `ZaloPay.payOrder` when the page is open inside the ZaloPay app. */
  zpTransToken?: string | null
  /** ZaloPay app id passed with the token. */
  appId?: number | null
  /** Sent back on the result page so the server can ask ZaloPay about this order. */
  appTransId?: string | null
  /** When the request stops being payable. */
  expiresAt: string
  createdAt: string
  /** True when the gateway is a sandbox, so the screen must say the money is simulated. */
  sandbox: boolean
}

/** `TopUpReturnResponse.java`: what the public return check shows. No payment id and no wallet id. */
export type TopUpReturnDto = {
  status: PaymentStatus
  amountVnd: number
  /** ZaloPay order code the rider can quote to support. */
  appTransId: string
  /** When the request stops being payable. */
  expiresAt: string
  /** When the wallet was credited; empty until the payment succeeds. */
  paidAt?: string | null
  /** True when the gateway is a sandbox, so the screen must say the money is simulated. */
  sandbox: boolean
}
