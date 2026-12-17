import { apiFormRequest, apiRequest, apiBasePath } from "../lib/api/apiClient"
import { preparePhotoForUpload } from "../lib/images/preparePhotoForUpload"
import type {
  CccdOcrDto,
  IdentityReviewDto,
  PassengerIdentityApplicationDto,
  PassengerIdentityStatusDto,
} from "../types/identity"

export function getMyIdentityStatus() {
  return apiRequest<PassengerIdentityStatusDto>("/passengers/me/identity")
}

export function listMyIdentities() {
  return apiRequest<PassengerIdentityApplicationDto[]>("/passengers/me/identity/history")
}

/** Absolute URL for the caller's own CCCD photo (cookie session). */
export function myIdentityPhotoDownloadUrl(
  passengerIdentityId: number,
  side: "front" | "back" = "front",
) {
  return `${apiBasePath()}/passengers/me/identity/${passengerIdentityId}/photo/download?side=${side}`
}

/** Both sides are shrunk at the same time before they are sent (UNI-86 Q6). */
export async function submitIdentityVerification(input: {
  idNumber: string
  photoFront: File
  photoBack: File
  /** Version of the privacy policy the passenger agreed to (UNI-97 Q81). */
  policyVersion: string
}) {
  const [photoFront, photoBack] = await Promise.all([
    preparePhotoForUpload(input.photoFront),
    preparePhotoForUpload(input.photoBack),
  ])
  const form = new FormData()
  form.append("idNumber", input.idNumber)
  form.append("policyAccepted", "true")
  form.append("policyVersion", input.policyVersion)
  form.append("photoFront", photoFront)
  form.append("photoBack", photoBack)
  return apiFormRequest<PassengerIdentityStatusDto>("/passengers/me/identity", form)
}

/** OCR CCCD front+back; fills form fields. Requires FPT_AI_API_KEY on server. */
export async function ocrCccdPhotos(input: { photoFront: File; photoBack: File }) {
  const [photoFront, photoBack] = await Promise.all([
    preparePhotoForUpload(input.photoFront),
    preparePhotoForUpload(input.photoBack),
  ])
  const form = new FormData()
  form.append("photoFront", photoFront)
  form.append("photoBack", photoBack)
  return apiFormRequest<CccdOcrDto>("/passengers/me/identity/ocr", form)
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
    body: { rejectReason },
  })
}

/** Staff review download. side: front | back */
export function identityPhotoDownloadUrl(passengerIdentityId: number, side: "front" | "back" = "front") {
  return `${apiBasePath()}/identities/${passengerIdentityId}/photo/download?side=${side}`
}
