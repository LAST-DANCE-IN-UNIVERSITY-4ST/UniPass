import { apiBasePath, apiFormRequest, apiRequest, ensureCsrfToken } from "../lib/api/apiClient"
import { compressImageForUpload } from "../lib/images/compressImage"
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
}

/** The proof photos are shrunk at the same time before they are sent (UNI-86 Q6). */
export async function submitEntitlementApplication(input: SubmitEntitlementInput): Promise<EntitlementApplicationDto> {
  const [photoEvidence, photoExtra] = await Promise.all([
    compressImageForUpload(input.photoEvidence),
    input.photoExtra ? compressImageForUpload(input.photoExtra) : Promise.resolve(undefined),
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
  return apiFormRequest<EntitlementApplicationDto>("/passengers/me/entitlements", form)
}

/** OCR proof image(s); fills type-specific form fields. Requires GEMINI_API_KEY on server. */
export async function ocrEntitlementEvidence(input: {
  entitlementCode: string
  photoEvidence: File
  photoExtra?: File
}): Promise<EntitlementOcrDto> {
  const [photoEvidence, photoExtra] = await Promise.all([
    compressImageForUpload(input.photoEvidence),
    input.photoExtra ? compressImageForUpload(input.photoExtra) : Promise.resolve(undefined),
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

export function approveEntitlement(id: string): Promise<EntitlementApplicationDto> {
  return apiRequest<EntitlementApplicationDto>(`/entitlements/${id}/approve`, { method: "POST" })
}

export function rejectEntitlement(id: string, rejectReason: string): Promise<EntitlementApplicationDto> {
  return apiRequest<EntitlementApplicationDto>(`/entitlements/${id}/reject`, {
    method: "POST",
    body: { rejectReason },
  })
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
