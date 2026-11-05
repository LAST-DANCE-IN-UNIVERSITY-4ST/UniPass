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
  reviewedBy?: string | null
  reviewedAt?: string | null
  rejectReason?: string | null
  evidenceFiles?: EntitlementEvidenceDto[] | null
}
