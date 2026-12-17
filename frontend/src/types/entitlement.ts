export type EntitlementTypeDto = {
  entitlementTypeId: number
  entitlementCode: string
  entitlementName: string
  entitlementClass: string
  requiresEvidence: boolean
}

export type EntitlementEvidenceDto = {
  evidenceId: number
  documentType: string
  sha256: string
  uploadedAt: string
  /** ACCEPTED or REJECTED by staff; null until reviewed (UNI-97 SPECS 4.18 Q128). */
  reviewStatus?: "ACCEPTED" | "REJECTED" | null
  /** Staff note for this part when it was rejected. */
  rejectReason?: string | null
}

export type EntitlementApplicationDto = {
  passengerEntitlementId: string
  passengerId: string
  passengerFullName?: string | null
  entitlementCode: string
  entitlementClass: string
  approvalStatus: string
  validFrom: string
  validTo?: string | null
  sourceChannel: string
  issuerName?: string | null
  issuerReference?: string | null
  /** Expiry printed on proof (not UniPass ValidTo). */
  documentExpiry?: string | null
  reviewedBy?: string | null
  reviewedAt?: string | null
  rejectReason?: string | null
  /** Result of comparing the proof with the citizen ID, one line per check (UNI-90). */
  matchNote?: string | null
  /** Date of birth on file (yyyy-MM-dd); only sent for FREE_ELDERLY in the review list so staff can confirm or correct it. */
  passengerDateOfBirth?: string | null
  /** Newest citizen ID review status; only sent for a PENDING application in the staff list. */
  passengerIdentityReviewStatus?: string | null
  evidenceFiles?: EntitlementEvidenceDto[] | null
}

/** OCR payload — fields depend on entitlementCode. */
export type EntitlementOcrDto = {
  entitlementCode?: string | null
  documentType?: string | null
  fullName?: string | null
  dateOfBirth?: string | null
  issuerReference?: string | null
  issuerName?: string | null
  facultyOrMajor?: string | null
  courseOrExpiry?: string | null
  householdAddress?: string | null
  certificateNumber?: string | null
  issuingAuthority?: string | null
  effectiveYear?: string | null
  disabilityLevel?: string | null
  meritCategory?: string | null
  companyOrZoneName?: string | null
  employeeCode?: string | null
  confirmationValidTo?: string | null
}
