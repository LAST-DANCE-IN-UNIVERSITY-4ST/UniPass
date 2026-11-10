import { apiBasePath, apiFormRequest, apiRequest, ensureCsrfToken } from "../lib/api/apiClient"
import type { EntitlementApplicationDto, EntitlementTypeDto } from "../types/entitlement"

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
  photoFront: File
  photoBack: File
}

export function submitEntitlementApplication(input: SubmitEntitlementInput): Promise<EntitlementApplicationDto> {
  const form = new FormData()
  form.append("entitlementCode", input.entitlementCode)
  form.append("fullName", input.fullName)
  form.append("dateOfBirth", input.dateOfBirth)
  form.append("phoneNumber", input.phoneNumber)
  if (input.issuerName) form.append("issuerName", input.issuerName)
  if (input.issuerReference) form.append("issuerReference", input.issuerReference)
  form.append("photoFront", input.photoFront)
  form.append("photoBack", input.photoBack)
  return apiFormRequest<EntitlementApplicationDto>("/passengers/me/entitlements", form)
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

/** Absolute URL for evidence download (cookie session). */
export async function entitlementEvidenceDownloadUrl(
  passengerEntitlementId: string,
  evidenceId: number
): Promise<string> {
  await ensureCsrfToken()
  return `${apiBasePath()}/entitlements/${passengerEntitlementId}/evidence/${evidenceId}/download`
}
