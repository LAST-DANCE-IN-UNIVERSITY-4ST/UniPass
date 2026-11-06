export type IdentityReviewStatus = "PENDING" | "APPROVED" | "REJECTED"

export type PassengerVerificationLevel =
  | "NONE"
  | "EMAIL_OTP"
  | "PHONE_OTP"
  | "EKYC_ID"
  | "COUNTER_VERIFIED"

export type PassengerIdentityStatusDto = {
  verificationLevel: PassengerVerificationLevel
  verifiedEnoughForEntitlement: boolean
  passengerIdentityId?: number | null
  identityType?: string | null
  idNumberLast4?: string | null
  reviewStatus?: IdentityReviewStatus | null
  rejectReason?: string | null
}

export type IdentityReviewDto = {
  passengerIdentityId: number
  passengerId: string
  passengerFullName: string
  verificationLevel: PassengerVerificationLevel
  identityType: string
  idNumberLast4: string
  reviewStatus: IdentityReviewStatus
  rejectReason?: string | null
  hasPhoto: boolean
  verifiedAt?: string | null
  verifiedMethod?: string | null
  createdAt?: string | null
}
