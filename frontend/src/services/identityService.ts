import { apiFormRequest, apiRequest, apiBasePath } from "../lib/api/apiClient"
import type { IdentityReviewDto, PassengerIdentityStatusDto } from "../types/identity"

export function getMyIdentityStatus() {
  return apiRequest<PassengerIdentityStatusDto>("/passengers/me/identity")
}

export function submitIdentityVerification(input: { idNumber: string; file: File }) {
  const form = new FormData()
  form.append("idNumber", input.idNumber)
  form.append("photo", input.file)
  return apiFormRequest<PassengerIdentityStatusDto>("/passengers/me/identity", form)
}

export function listIdentityReviews(reviewStatus?: string) {
  const q = reviewStatus ? `?reviewStatus=${encodeURIComponent(reviewStatus)}` : ""
  return apiRequest<IdentityReviewDto[]>(`/identities${q}`)
}

export function approveIdentity(passengerIdentityId: number) {
  return apiRequest<IdentityReviewDto>(`/identities/${passengerIdentityId}/approve`, { method: "POST" })
}

export function rejectIdentity(passengerIdentityId: number, rejectReason: string) {
  return apiRequest<IdentityReviewDto>(`/identities/${passengerIdentityId}/reject`, {
    method: "POST",
    body: JSON.stringify({ rejectReason }),
  })
}

export function identityPhotoDownloadUrl(passengerIdentityId: number) {
  return `${apiBasePath()}/identities/${passengerIdentityId}/photo/download`
}
