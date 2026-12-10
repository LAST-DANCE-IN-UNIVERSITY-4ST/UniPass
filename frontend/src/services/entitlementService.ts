import { apiBasePath, apiFormRequest, apiRequest, ensureCsrfToken } from "../lib/api/apiClient"
import { preparePhotoForUpload } from "../lib/images/preparePhotoForUpload"
import type {
  EntitlementApplicationDto,
  EntitlementOcrDto,
  EntitlementTypeDto,
} from "../types/entitlement"

export function listEntitlementTypes(): Promise<EntitlementTypeDto[]> {
  return apiRequest<EntitlementTypeDto[]>("/entitlement-types")
}

export function listMyEntitlements(): Promise<EntitlementApplicationDto[]> {
  return apiRequest<EntitlementApplicationDto[]>("/passengers/me/entitlements")
}

/** Person aged 60 or older: open the staff file that only needs the citizen ID plus a face photo. */
export function openSeniorFaceReview(): Promise<EntitlementApplicationDto> {
  return apiRequest<EntitlementApplicationDto>("/passengers/me/entitlements/senior-face", { method: "POST" })
}

export type SubmitEntitlementInput = {
  entitlementCode: string
  fullName: string
  dateOfBirth: string
  phoneNumber: string
  issuerName?: string
  issuerReference?: string
  documentExpiry?: string
  photoEvidence: File
  photoExtra?: File
  /** Version of the privacy policy the passenger agreed to (UNI-97 Q81). */
  policyVersion: string
  /** Rejected application whose passed face photos are copied (UNI-97 SPECS 4.18 Q129). */
  reuseFromEntitlementId?: string
}

/** The proof photos are shrunk at the same time before they are sent (UNI-86 Q6). */
export async function submitEntitlementApplication(input: SubmitEntitlementInput): Promise<EntitlementApplicationDto> {
  const [photoEvidence, photoExtra] = await Promise.all([
    preparePhotoForUpload(input.photoEvidence),
    input.photoExtra ? preparePhotoForUpload(input.photoExtra) : Promise.resolve(undefined),
  ])
  const form = new FormData()
  form.append("entitlementCode", input.entitlementCode)
  form.append("policyAccepted", "true")
  form.append("policyVersion", input.policyVersion)
  form.append("fullName", input.fullName)
  form.append("dateOfBirth", input.dateOfBirth)
  form.append("phoneNumber", input.phoneNumber)
  if (input.issuerName) form.append("issuerName", input.issuerName)
  if (input.issuerReference) form.append("issuerReference", input.issuerReference)
  if (input.documentExpiry) form.append("documentExpiry", input.documentExpiry)
  form.append("photoEvidence", photoEvidence)
  if (photoExtra) form.append("photoExtra", photoExtra)
  if (input.reuseFromEntitlementId) form.append("reuseFromEntitlementId", input.reuseFromEntitlementId)
  return apiFormRequest<EntitlementApplicationDto>("/passengers/me/entitlements", form)
}

/** OCR proof image(s); fills type-specific form fields. Requires GEMINI_API_KEY on server. */
export async function ocrEntitlementEvidence(input: {
  entitlementCode: string
  photoEvidence: File
  photoExtra?: File
}): Promise<EntitlementOcrDto> {
  const [photoEvidence, photoExtra] = await Promise.all([
    preparePhotoForUpload(input.photoEvidence),
    input.photoExtra ? preparePhotoForUpload(input.photoExtra) : Promise.resolve(undefined),
  ])
  const form = new FormData()
  form.append("entitlementCode", input.entitlementCode)
  form.append("photoEvidence", photoEvidence)
  if (photoExtra) form.append("photoExtra", photoExtra)
  return apiFormRequest<EntitlementOcrDto>("/passengers/me/entitlements/ocr", form)
}

export function listReviewEntitlements(approvalStatus?: string): Promise<EntitlementApplicationDto[]> {
  const q = approvalStatus ? `?approvalStatus=${encodeURIComponent(approvalStatus)}` : ""
  return apiRequest<EntitlementApplicationDto[]>(`/entitlements${q}`)
}

export function getReviewEntitlement(id: string): Promise<EntitlementApplicationDto> {
  return apiRequest<EntitlementApplicationDto>(`/entitlements/${id}`)
}

/** Approves an application; for FREE_ELDERLY the reviewer may send the date of birth (yyyy-MM-dd) confirmed from the card. */
export function approveEntitlement(id: string, confirmedDateOfBirth?: string): Promise<EntitlementApplicationDto> {
  return apiRequest<EntitlementApplicationDto>(`/entitlements/${id}/approve`, {
    method: "POST",
    body: confirmedDateOfBirth ? { confirmedDateOfBirth } : undefined,
  })
}

/** A part of an application that staff judge on its own (UNI-97 SPECS 4.18 Q125). */
export type ReviewPart = "IDENTITY" | "PROOF" | "FACE"

/** Staff turn an application down part by part, each part with its own note; parts not listed passed. */
export function rejectEntitlement(id: string, parts: { part: ReviewPart; reason: string }[]): Promise<EntitlementApplicationDto> {
  return apiRequest<EntitlementApplicationDto>(`/entitlements/${id}/reject`, {
    method: "POST",
    body: { parts },
  })
}

/**
 * Files again after a part-by-part rejection when the proof passed: the server copies the passed proof and face photos from the
 * rejected application (UNI-97 SPECS 4.18 Q129).
 */
export function resubmitKeepingProof(input: {
  entitlementCode: string
  reuseFromEntitlementId: string
  policyVersion: string
}): Promise<EntitlementApplicationDto> {
  const form = new FormData()
  form.append("entitlementCode", input.entitlementCode)
  form.append("policyAccepted", "true")
  form.append("policyVersion", input.policyVersion)
  form.append("reuseFromEntitlementId", input.reuseFromEntitlementId)
  return apiFormRequest<EntitlementApplicationDto>("/passengers/me/entitlements", form)
}

/** Absolute URL for staff evidence download (cookie session). */
export async function entitlementEvidenceDownloadUrl(
  passengerEntitlementId: string,
  evidenceId: number,
): Promise<string> {
  await ensureCsrfToken()
  return `${apiBasePath()}/entitlements/${passengerEntitlementId}/evidence/${evidenceId}/download`
}

/** Absolute URL for the caller's own evidence download (cookie session). */
export function myEntitlementEvidenceDownloadUrl(
  passengerEntitlementId: string,
  evidenceId: number,
): string {
  return `${apiBasePath()}/passengers/me/entitlements/${passengerEntitlementId}/evidence/${evidenceId}/download`
}
