import { apiFormRequest } from "../lib/api/apiClient"

/** Sends 1 to 3 face photos (JPEG, 5 MB each) as evidence of the rider's own pending concession application. React Native reads `{ uri, name, type }` as a file. */
export function uploadFacePhotos(passengerEntitlementId: string, files: File[]): Promise<number> {
  const form = new FormData()
  for (const file of files) form.append("photos", file)
  return apiFormRequest<number>(`/passengers/me/entitlements/${passengerEntitlementId}/face-photos`, form)
}
