import { apiRequest } from "../lib/api/apiClient"

export function updateDateOfBirth(dateOfBirth: string): Promise<void> {
  return apiRequest<void>("/passengers/me/profile", {
    method: "PATCH",
    body: { dateOfBirth },
  })
}
