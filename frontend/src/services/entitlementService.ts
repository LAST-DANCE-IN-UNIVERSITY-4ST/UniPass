import { apiBasePath, apiFormRequest, apiRequest, ensureCsrfToken } from "../lib/api/apiClient"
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
  /** 1–5 primary proof images. */
  photoEvidence: File[]
  /** Optional extras (FREE_POOR), up to 5. */
  photoExtra?: File[]
}

export function submitEntitlementApplication(input: SubmitEntitlementInput): Promise<EntitlementApplicationDto> {
  const form = new FormData()
  form.append("entitlementCode", input.entitlementCode)
  form.append("fullName", input.fullName)
  form.append("dateOfBirth", input.dateOfBirth)
  form.append("phoneNumber", input.phoneNumber)
  if (input.issuerName) form.append("issuerName", input.issuerName)
  if (input.issuerReference) form.append("issuerReference", input.issuerReference)
  if (input.documentExpiry) form.append("documentExpiry", input.documentExpiry)
  for (const file of input.photoEvidence) {
    form.append("photoEvidence", file)
  }
  if (input.photoExtra) {
    for (const file of input.photoExtra) {
      form.append("photoExtra", file)
    }
  }
  return apiFormRequest<EntitlementApplicationDto>("/passengers/me/entitlements", form)
}

/** OCR one proof image; caller loops files and skips failures. Requires GEMINI_API_KEY on server. */
export function ocrEntitlementEvidence(input: {
  entitlementCode: string
  photoEvidence: File
}): Promise<EntitlementOcrDto> {
  const form = new FormData()
  form.append("entitlementCode", input.entitlementCode)
  form.append("photoEvidence", input.photoEvidence)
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
