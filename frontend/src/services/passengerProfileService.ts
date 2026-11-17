import { apiRequest } from "../lib/api/apiClient"
import type { PassengerProfileDto, UpdateProfileBody } from "../types/passengerProfile"

export function getMyProfile(): Promise<PassengerProfileDto> {
  return apiRequest<PassengerProfileDto>("/passengers/me/profile")
}

/** Adds, changes or removes profile details; the server answers with the profile after the change. */
export function updateMyProfile(body: UpdateProfileBody): Promise<PassengerProfileDto> {
  return apiRequest<PassengerProfileDto>("/passengers/me/profile", { method: "PATCH", body })
}

export function updateDateOfBirth(dateOfBirth: string): Promise<void> {
  return updateMyProfile({ dateOfBirth }).then(() => undefined)
}
