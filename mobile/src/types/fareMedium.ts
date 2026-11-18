export type FareMediumStatus = "ACTIVE" | "BLOCKED" | "LOST" | "EXPIRED"
export type MediumType = "APP_QR" | "NFC_CARD" | "CCCD_CHIP"

export type FareMediumDto = {
  fareMediumId: string
  transitAccountId: string
  mediumType: MediumType
  status: FareMediumStatus
  tokenLast4: string
  issuedAt: string
  blockedAt: string | null
}

export type QrCodeDto = {
  fareMediumId: string
  qrCode: string
  issuedAt: string
  expiresAt: string
}
