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

/** One row from GET /passengers/me/identity/history */
export type PassengerIdentityApplicationDto = {
  passengerIdentityId: number
  identityType: string
  idNumberLast4: string
  reviewStatus: IdentityReviewStatus
  rejectReason?: string | null
  hasPhotoFront: boolean
  hasPhotoBack: boolean
  verifiedAt?: string | null
  verifiedMethod?: string | null
  createdAt?: string | null
}

export type CccdOcrDto = {
  idNumber?: string | null
  fullName?: string | null
  dateOfBirth?: string | null
  sex?: string | null
  nationality?: string | null
  placeOfOrigin?: string | null
  placeOfResidence?: string | null
  issueDate?: string | null
  placeOfIssue?: string | null
  expiryDate?: string | null
  features?: string | null
  documentTypeFront?: string | null
  documentTypeBack?: string | null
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
  hasPhotoFront: boolean
  hasPhotoBack: boolean
  verifiedAt?: string | null
  verifiedMethod?: string | null
  createdAt?: string | null
}
