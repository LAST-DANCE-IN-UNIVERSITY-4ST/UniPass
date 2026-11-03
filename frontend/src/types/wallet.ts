/** DTOs of the UNI-28/UNI-38 wallet and card API. Field names match the Spring Boot classes. */

export type TransitAccountType = "STORED_VALUE" | "OPEN_LOOP_CARD"
export type TransitAccountStatus = "ACTIVE" | "SUSPENDED" | "CLOSED"

/** `TransitAccountResponse.java`. */
export interface TransitAccount {
  transitAccountId: string
  accountType: TransitAccountType
  status: TransitAccountStatus
}

export type MediumType = "APP_QR" | "NFC_CARD" | "CCCD_CHIP" | "BANK_CARD_EMV" | "PAPER_QR_TICKET" | "STAMP_QR"
export type FareMediumStatus = "ACTIVE" | "BLOCKED" | "LOST" | "EXPIRED"

/** `FareMediumResponse.java`. */
export interface FareMedium {
  fareMediumId: string
  transitAccountId: string
  mediumType: MediumType
  status: FareMediumStatus
  tokenLast4: string
  issuedAt: string
  blockedAt?: string
}

/** `QrCodeResponse.java`: fetch again every 30 seconds (docs/api/thu.md). */
export interface QrCode {
  fareMediumId: string
  qrCode: string
  issuedAt: string
  expiresAt: string
}
