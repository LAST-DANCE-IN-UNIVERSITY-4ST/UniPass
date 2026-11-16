import { apiFormRequest } from "../lib/api/apiClient"

/** Sends 1 to 3 face photos (JPEG or PNG, 5 MB each) as evidence of the rider's own pending concession application. Returns how many were stored. */
export function uploadFacePhotos(passengerEntitlementId: string, files: File[]): Promise<number> {
  const form = new FormData()
  for (const file of files) form.append("photos", file)
  return apiFormRequest<number>(`/passengers/me/entitlements/${passengerEntitlementId}/face-photos`, form)
}
